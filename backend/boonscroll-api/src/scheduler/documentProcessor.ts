  import { google, docs_v1 } from 'googleapis';
import axios from 'axios';
import { config } from '../config';
import { logger } from '../utils/logger';
import { ElasticsearchService } from '../services/elasticsearch';
import { Question, DocumentTopic, TopicRecord } from '../types';

/**
 * Document Processor — n8n-based Q&A generation
 *
 * Flow:
 * 1. Fetch the UPSC document from Google Docs
 * 2. Parse it into individual topics (heading + summary)
 * 3. For each NEW topic (not yet in Elasticsearch) →
 *      call the n8n webhook which runs an AI Agent node
 *      to produce 50 detailed Q&A pairs
 * 4. Index the returned Q&As into Elasticsearch
 */
export class DocumentProcessor {
  private docsClient: docs_v1.Docs | null = null;

  constructor() {
    if (config.googleServiceAccountEmail && config.googlePrivateKey) {
      const auth = new google.auth.GoogleAuth({
        credentials: {
          client_email: config.googleServiceAccountEmail,
          private_key: config.googlePrivateKey.replace(/\\n/g, '\n'),
        },
        scopes: ['https://www.googleapis.com/auth/documents.readonly'],
      });
      this.docsClient = google.docs({ version: 'v1', auth });
    }
  }

  // ─── Google Docs parsing ────────────────────────────────────

  /**
   * Fetch the Google Doc and split it into per-topic chunks.
   * Each heading becomes a topic; the text underneath is its summary.
   */
  async fetchTopicsFromDocument(): Promise<DocumentTopic[]> {
    if (!this.docsClient || !config.googleDocId) {
      logger.warn('Google Docs not configured — using built-in sample topics');
      return this.getSampleTopics();
    }

    try {
      const response = await this.docsClient.documents.get({
        documentId: config.googleDocId,
      });

      const document = response.data;
      const topics: DocumentTopic[] = [];
      let currentHeading = '';
      let currentContent = '';

      for (const element of document.body?.content || []) {
        if (!element.paragraph) continue;

        const text = element.paragraph.elements
          ?.map(e => e.textRun?.content || '')
          .join('') || '';

        const style = element.paragraph.paragraphStyle?.namedStyleType;
        const isBold = element.paragraph.elements?.some(
          e => e.textRun?.textStyle?.bold === true
        );

        // A new heading signals a new topic
        if (
          (style?.includes('HEADING') || isBold) &&
          text.trim().length > 2
        ) {
          // Store the previous topic
          if (currentHeading && currentContent.trim()) {
            topics.push({
              name: currentHeading,
              summary: currentContent.trim(),
            });
          }
          currentHeading = text.trim().replace(/:$/, '');
          currentContent = '';
        } else {
          currentContent += text;
        }
      }

      // Push last topic
      if (currentHeading && currentContent.trim()) {
        topics.push({
          name: currentHeading,
          summary: currentContent.trim(),
        });
      }

      logger.info(`Parsed ${topics.length} topics from Google Document`);
      return topics;
    } catch (error) {
      logger.error({ error }, 'Failed to fetch document from Google Docs');
      return this.getSampleTopics();
    }
  }

  // ─── n8n integration ────────────────────────────────────────

  /**
   * Call the n8n webhook to generate Q&A pairs via an AI Agent node.
   * n8n workflow: Webhook → AI Agent (OpenAI) → Respond to Webhook
   */
  async generateQuestionsViaN8n(
    topicName: string,
    summary: string,
  ): Promise<Omit<Question, 'id'>[]> {
    const webhookUrl = config.n8nWebhookUrl;

    logger.info({ topic: topicName, webhookUrl }, 'Calling n8n webhook');

    try {
      const response = await axios.post(
        webhookUrl,
        {
          topic: topicName,
          summary,
          count: config.schedulerQuestionsPerPage,
        },
        {
          timeout: 180_000, // 3 min – AI generation can be slow
          headers: { 'Content-Type': 'application/json' },
        },
      );

      const data = response.data;
      // n8n may return { questions: [...] } or a raw array
      const raw: any[] = Array.isArray(data)
        ? data
        : data.questions ?? data.output?.questions ?? [];

      if (raw.length === 0) {
        logger.warn({ topic: topicName }, 'n8n returned zero questions');
      }

      return raw.map((q: any, idx: number) => ({
        question: q.question,
        answer: q.answer,
        topic: topicName,
        subtopic: q.subtopic || '',
        category: this.categorize(topicName),
        difficulty: q.difficulty || 'medium',
        tags: q.tags || this.extractTags(q.question + ' ' + q.answer),
        sourcePageNumber: 0,
        sourceType: 'owner-notes' as const,
        questionOrder: idx,
        imageUrl: '',
      }));
    } catch (error: any) {
      logger.error(
        { error: error.message, topic: topicName },
        'n8n webhook call failed',
      );
      throw error;
    }
  }

  // ─── Orchestrator ───────────────────────────────────────────

  /**
   * Main entry point — process all NEW topics:
   * 1. Parse document → list of topics
   * 2. Compare with already-processed topics in ES
   * 3. For each new topic → call n8n → index Q&As
   */
  async processNewTopics(): Promise<{
    topicsProcessed: number;
    questionsGenerated: number;
    newTopics: string[];
  }> {
    const es = ElasticsearchService.getInstance();

    // 1. Get topics from the document
    const docTopics = await this.fetchTopicsFromDocument();
    if (docTopics.length === 0) {
      logger.info('No topics found in document');
      return { topicsProcessed: 0, questionsGenerated: 0, newTopics: [] };
    }

    // 2. Determine which topics are new
    const processedNames = await es.getProcessedTopicNames();
    const processedSet = new Set(processedNames.map(n => n.toLowerCase()));
    const newTopics = docTopics.filter(
      t => !processedSet.has(t.name.toLowerCase()),
    );

    if (newTopics.length === 0) {
      logger.info('All topics are already processed — nothing new to do');
      return { topicsProcessed: 0, questionsGenerated: 0, newTopics: [] };
    }

    logger.info(
      { newCount: newTopics.length, total: docTopics.length },
      'Found new topics to process',
    );

    let nextOrder = await es.getNextTopicOrder();
    let totalQuestions = 0;
    const processedTopicNames: string[] = [];

    for (const topic of newTopics) {
      try {
        logger.info({ topic: topic.name }, 'Processing topic through n8n');

        // 3. Call n8n to generate Q&As
        const questions = await this.generateQuestionsViaN8n(
          topic.name,
          topic.summary,
        );

        if (questions.length > 0) {
          // 4. Index questions into ES with deterministic ordering
          await es.indexQuestionsWithOrder(questions, nextOrder);

          // 5. Record this topic as processed
          const topicRecord: TopicRecord = {
            name: topic.name,
            summary: topic.summary.substring(0, 5000),
            processedAt: new Date().toISOString(),
            questionCount: questions.length,
            topicOrder: nextOrder,
          };
          await es.indexTopic(topicRecord);

          totalQuestions += questions.length;
          processedTopicNames.push(topic.name);
          nextOrder++;
        }

        // Throttle between topics to avoid n8n overload
        await this.sleep(2000);
      } catch (error) {
        logger.error({ error, topic: topic.name }, 'Failed to process topic');
        // Continue with next topic — don't stop the whole batch
      }
    }

    return {
      topicsProcessed: processedTopicNames.length,
      questionsGenerated: totalQuestions,
      newTopics: processedTopicNames,
    };
  }

  // ─── Helpers ────────────────────────────────────────────────

  private categorize(topic: string): string {
    const t = topic.toLowerCase();
    if (t.includes('polity') || t.includes('constitution')) return 'polity';
    if (t.includes('history') || t.includes('ancient') || t.includes('medieval') || t.includes('modern')) return 'history';
    if (t.includes('geography') || t.includes('river') || t.includes('mountain')) return 'geography';
    if (t.includes('economy') || t.includes('economic')) return 'economy';
    if (t.includes('science') || t.includes('technology')) return 'science';
    if (t.includes('environment') || t.includes('ecology')) return 'environment';
    if (t.includes('international') || t.includes('foreign')) return 'international';
    return 'general';
  }

  private extractTags(content: string): string[] {
    const tags: string[] = [];
    const patterns = [
      /Article \d+[A-Z]?/gi,
      /Amendment/gi,
      /Constitution/gi,
      /Parliament/gi,
      /Supreme Court/gi,
    ];
    for (const pattern of patterns) {
      const matches = content.match(pattern);
      if (matches) tags.push(...matches.map(m => m.toLowerCase()));
    }
    return [...new Set(tags)].slice(0, 5);
  }

  private sleep(ms: number): Promise<void> {
    return new Promise(resolve => setTimeout(resolve, ms));
  }

  // ─── Sample topics (used when Google Docs is not configured) ──

  private getSampleTopics(): DocumentTopic[] {
    return [
      {
        name: 'Polity',
        summary: `Polity Short Points:
1. Right to vote: Constitutional (+Legal) Right (A326) but not FP.
2. Symbol of Constituent Assembly: Elephant (strength, wisdom, stability).
3. Non-democratic with constitution: Saudi Arabia, Oman, Qatar.
4. Lotteries are in Union list but Betting/Gambling in state list.
5. Rule of law considers everyone as equal under the law, regardless of background, status, or power. Rule by law is applied selectively.
6. The 'Territory of India' is a wider expression than the 'Union of India'.
7. Right against discrimination, cultural/education rights: Indian citizens only.
8. Opposition Party: 10% seats. +biggest +leader = Leader of Opposition (LoP).`,
      },
      {
        name: 'Indian Constitution - Fundamental Rights',
        summary: `Fundamental Rights (Part III):
1. Article 14: Equality before law and equal protection of laws
2. Article 15: Prohibition of discrimination on grounds of religion, race, caste, sex, place of birth
3. Article 16: Equality of opportunity in public employment
4. Article 17: Abolition of Untouchability
5. Article 18: Abolition of Titles
6. Article 19: Six freedoms (speech, assembly, association, movement, residence, profession)
7. Article 20: Protection against conviction for offences
8. Article 21: Protection of life and personal liberty
9. Article 21A: Right to Education (6-14 years) - added by 86th Amendment
10. Article 22: Protection against arrest and detention`,
      },
      {
        name: 'Indian Parliament',
        summary: `Parliament of India:
1. Lok Sabha: 545 members (543 elected + 2 nominated Anglo-Indians - removed by 104th Amendment 2019)
2. Rajya Sabha: 250 members (238 elected + 12 nominated)
3. Quorum: 1/10th of total members
4. Money Bill: Can only be introduced in Lok Sabha (Article 109)
5. Joint Session: Called by President, presided by Speaker (Article 108)
6. Zero Hour: Not mentioned in Constitution, starts at 12 noon
7. Question Hour: First hour of sitting
8. No-Confidence Motion: Only against Council of Ministers
9. Adjournment Motion: To discuss urgent matters of public importance
10. Privilege Motion: Against breach of privileges`,
      },
      {
        name: 'Ancient India',
        summary: `Ancient India Key Points:
1. Indus Valley Civilization: 2600-1900 BCE, Harappa & Mohenjo-daro, Great Bath, Granaries
2. Vedic Period: Rigveda oldest, Upanishads philosophical texts
3. Maurya Empire: Chandragupta Maurya founded 322 BCE, Ashoka's Dhamma
4. Gupta Empire: Golden Age (320-550 CE), Aryabhata, Kalidasa
5. Harsha's Empire: Last great empire before Islamic invasions
6. Key Stupas: Sanchi, Bharhut, Amaravati
7. Cave Architecture: Ajanta (Buddhist), Ellora (Buddhist, Hindu, Jain)
8. Rock Edicts: Ashokan pillars, Brahmi and Kharosthi scripts
9. Iron Age in India: Around 1200 BCE, Painted Grey Ware culture
10. Alexander's Invasion: 326 BCE, Battle of Hydaspes against Porus`,
      },
      {
        name: 'Geography - Indian Rivers',
        summary: `Major Rivers of India:
1. Ganga: Origin Gangotri glacier, Length 2525 km, Tributaries: Yamuna, Ghaghara, Gandak, Kosi
2. Brahmaputra: Origin Tibet (Tsangpo), enters India at Arunachal Pradesh
3. Indus: Origin Tibet near Mansarovar, main tributaries Jhelum, Chenab, Ravi, Beas, Sutlej
4. Godavari: Longest peninsular river (1465 km), Origin Trimbakeshwar
5. Krishna: Origin Western Ghats near Mahabaleshwar
6. Kaveri: Origin Brahmagiri hills, disputed between Karnataka & Tamil Nadu
7. Narmada: Westward flowing, Origin Amarkantak, forms rift valley
8. Tapi: Westward flowing, parallel to Narmada, Origin Satpura ranges
9. Mahanadi: Forms Hirakud Dam, Origin Chhattisgarh
10. Damodar: Sorrow of Bengal, highly industrialized valley`,
      },
    ];
  }
}
