import { google, docs_v1 } from 'googleapis';
import OpenAI from 'openai';
import { config } from '../config';
import { logger } from '../utils/logger';
import { ElasticsearchService } from '../services/elasticsearch';
import { Question, DocumentPage } from '../types';

/**
 * Document Processor
 * Handles:
 * 1. Fetching content from Google Docs securely
 * 2. Processing content through OpenAI for Q&A generation
 * 3. Indexing generated questions to Elasticsearch
 */
export class DocumentProcessor {
  private docsClient: docs_v1.Docs | null = null;
  private openai: OpenAI | null = null;

  constructor() {
    // Initialize Google Docs client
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

    // Initialize OpenAI
    if (config.openaiApiKey) {
      this.openai = new OpenAI({
        apiKey: config.openaiApiKey,
      });
    }
  }

  /**
   * Fetch document content from Google Docs
   */
  async fetchDocumentContent(): Promise<DocumentPage[]> {
    if (!this.docsClient || !config.googleDocId) {
      logger.warn('Google Docs not configured, using sample content');
      return this.getSampleContent();
    }

    try {
      const response = await this.docsClient.documents.get({
        documentId: config.googleDocId,
      });

      const document = response.data;
      const pages: DocumentPage[] = [];
      let currentPage: DocumentPage = { pageNumber: 1, content: '', topic: '' };
      let pageContent = '';
      let currentTopic = '';

      // Parse document structure
      for (const element of document.body?.content || []) {
        if (element.paragraph) {
          const text = element.paragraph.elements
            ?.map(e => e.textRun?.content || '')
            .join('') || '';

          // Detect topic headers (bold or heading style)
          const style = element.paragraph.paragraphStyle?.namedStyleType;
          if (style?.includes('HEADING') || this.isBoldParagraph(element.paragraph)) {
            if (pageContent.trim()) {
              currentPage.content = pageContent.trim();
              currentPage.topic = currentTopic || this.extractTopic(pageContent);
              pages.push({ ...currentPage });
              
              // Start new page every ~1500 characters (roughly 1 page)
              if (pageContent.length > 1500) {
                currentPage = {
                  pageNumber: pages.length + 1,
                  content: '',
                  topic: '',
                };
                pageContent = '';
              }
            }
            currentTopic = text.trim();
          }

          pageContent += text;

          // Page break detection
          if (element.paragraph.elements?.some(e => e.pageBreak)) {
            currentPage.content = pageContent.trim();
            currentPage.topic = currentTopic || this.extractTopic(pageContent);
            if (currentPage.content) {
              pages.push({ ...currentPage });
            }
            currentPage = {
              pageNumber: pages.length + 1,
              content: '',
              topic: '',
            };
            pageContent = '';
          }
        }
      }

      // Add last page
      if (pageContent.trim()) {
        currentPage.content = pageContent.trim();
        currentPage.topic = currentTopic || this.extractTopic(pageContent);
        pages.push(currentPage);
      }

      logger.info(`Fetched ${pages.length} pages from document`);
      return pages;

    } catch (error) {
      logger.error({ error }, 'Failed to fetch document from Google Docs');
      return this.getSampleContent();
    }
  }

  private isBoldParagraph(paragraph: docs_v1.Schema$Paragraph): boolean {
    return paragraph.elements?.some(e => 
      e.textRun?.textStyle?.bold === true
    ) || false;
  }

  private extractTopic(content: string): string {
    // Extract first meaningful line as topic
    const lines = content.split('\n').filter(l => l.trim().length > 3);
    return lines[0]?.trim().substring(0, 100) || 'General';
  }

  /**
   * Sample content based on the screenshot (Polity notes)
   * This is used when Google Docs is not configured
   */
  private getSampleContent(): DocumentPage[] {
    return [
      {
        pageNumber: 1,
        topic: 'Polity',
        content: `Polity Short Points:
1. Right to vote: Constitutional (+Legal) Right (A326) but not FP.
2. Symbol of the Constituent Assembly: Elephant (strength, wisdom, stability), no opposition.
3. Non-democratic with constitution: Saudi Arabia, Oman, Qatar.
4. Lotteries are in Union list but Betting/Gambling in state list.
5. Rule of law considers everyone as equal under the law, regardless of their background, status, or power. Whereas rule by law is applied selectively to target and punish those deemed undesirable or opposed to the ruling power. The purpose of rule by law is to maintain control, suppress dissent, and advance the interests of those in power, whereas the purpose of rule of law is to protect individual rights, ensure fairness, and promote justice.
6. The 'Territory of India' is a wider expression than the 'Union of India' because the latter includes only states while the former includes not only the states but also union territories and territories that may be acquired by the Government of India at any future time.
7. Right against discrimination, cultural/education rights: Indian citizens only.
8. Opposition Party: 10% seats. +biggest +leader = Leader of Opposition (LoP)`,
      },
      {
        pageNumber: 2,
        topic: 'Indian Constitution - Fundamental Rights',
        content: `Fundamental Rights (Part III):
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
        pageNumber: 3,
        topic: 'Indian Parliament',
        content: `Parliament of India:
1. Lok Sabha: 545 members (543 elected + 2 nominated Anglo-Indians - removed by 104th Amendment 2019)
2. Rajya Sabha: 250 members (238 elected + 12 nominated)
3. Quorum: 1/10th of total members
4. Money Bill: Can only be introduced in Lok Sabha (Article 109)
5. Joint Session: Called by President, presided by Speaker (Article 108)
6. Zero Hour: Not mentioned in Constitution, starts at 12 noon
7. Question Hour: First hour of sitting, Starred (oral), Unstarred (written), Short Notice
8. No-Confidence Motion: Only against Council of Ministers, not individual minister
9. Adjournment Motion: To discuss urgent matters of public importance
10. Privilege Motion: Against breach of privileges`,
      },
      {
        pageNumber: 4,
        topic: 'Indian History - Ancient India',
        content: `Ancient India Key Points:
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
        pageNumber: 5,
        topic: 'Geography - Indian Rivers',
        content: `Major Rivers of India:
1. Ganga: Origin Gangotri glacier, Length 2525 km, Tributaries: Yamuna, Ghaghara, Gandak, Kosi
2. Brahmaputra: Origin Tibet (Tsangpo), enters India at Arunachal Pradesh
3. Indus: Origin Tibet near Mansarovar, main tributaries Jhelum, Chenab, Ravi, Beas, Sutlej
4. Godavari: Longest peninsular river (1465 km), Origin Trimbakeshwar
5. Krishna: Origin Western Ghats near Mahabaleshwar
6. Kaveri: Origin Brahmagiri hills, Talakaveri, disputed between Karnataka & Tamil Nadu
7. Narmada: Westward flowing, Origin Amarkantak, forms rift valley
8. Tapi: Westward flowing, parallel to Narmada, Origin Satpura ranges
9. Mahanadi: Forms Hirakud Dam, Origin Chhattisgarh
10. Damodar: Sorrow of Bengal, highly industrialized valley`,
      },
    ];
  }

  /**
   * Process pages through AI to generate Q&A
   */
  async processContentWithAI(page: DocumentPage): Promise<Omit<Question, 'id'>[]> {
    if (!this.openai) {
      logger.warn('OpenAI not configured, generating basic questions');
      return this.generateBasicQuestions(page);
    }

    try {
      const prompt = `You are an expert UPSC (Union Public Service Commission) exam question generator. 
Based on the following study notes/content, generate ${config.schedulerQuestionsPerPage} high-quality MCQ-style questions and answers.

Content Topic: ${page.topic}
Content:
${page.content}

Rules:
1. Questions should be exam-oriented and test factual knowledge
2. Answers should be concise but complete (2-3 sentences max)
3. Include questions of varying difficulty (easy, medium, hard)
4. Cover all important points mentioned in the content
5. Questions should be clear and unambiguous
6. For short forms/abbreviations, include expansion questions

Output Format (JSON array):
[
  {
    "question": "What is...",
    "answer": "The answer is...",
    "difficulty": "easy|medium|hard",
    "tags": ["tag1", "tag2"]
  }
]

Generate exactly ${config.schedulerQuestionsPerPage} questions.`;

      const response = await this.openai.chat.completions.create({
        model: config.openaiModel,
        messages: [
          {
            role: 'system',
            content: 'You are a UPSC exam preparation expert. Generate accurate, exam-relevant questions.',
          },
          {
            role: 'user',
            content: prompt,
          },
        ],
        temperature: 0.7,
        max_tokens: 4000,
        response_format: { type: 'json_object' },
      });

      const content = response.choices[0]?.message?.content;
      if (!content) {
        throw new Error('No response from OpenAI');
      }

      const parsed = JSON.parse(content);
      const questions = Array.isArray(parsed) ? parsed : parsed.questions || [];

      return questions.map((q: any) => ({
        question: q.question,
        answer: q.answer,
        topic: page.topic,
        subtopic: this.extractSubtopic(q.question, page.content),
        category: this.categorize(page.topic),
        difficulty: q.difficulty || 'medium',
        tags: q.tags || [],
        sourcePageNumber: page.pageNumber,
      }));

    } catch (error) {
      logger.error({ error, pageNumber: page.pageNumber }, 'AI processing failed');
      return this.generateBasicQuestions(page);
    }
  }

  /**
   * Generate basic questions without AI (fallback)
   */
  private generateBasicQuestions(page: DocumentPage): Omit<Question, 'id'>[] {
    const lines = page.content.split('\n').filter(l => {
      const trimmed = l.trim();
      return trimmed.length > 10 && /^\d+\./.test(trimmed);
    });

    return lines.map((line, index) => {
      const cleanLine = line.replace(/^\d+\.\s*/, '').trim();
      const parts = cleanLine.split(':');
      
      let question: string;
      let answer: string;

      if (parts.length >= 2) {
        question = `What is ${parts[0].trim()}?`;
        answer = parts.slice(1).join(':').trim();
      } else {
        question = `Explain: ${cleanLine.substring(0, 50)}...`;
        answer = cleanLine;
      }

      return {
        question,
        answer,
        topic: page.topic,
        subtopic: parts[0]?.trim(),
        category: this.categorize(page.topic),
        difficulty: index % 3 === 0 ? 'easy' : index % 3 === 1 ? 'medium' : 'hard',
        tags: this.extractTags(cleanLine),
        sourcePageNumber: page.pageNumber,
      };
    });
  }

  private extractSubtopic(question: string, content: string): string {
    // Simple extraction based on keywords
    const keywords = ['Article', 'River', 'Constitution', 'Parliament', 'Amendment'];
    for (const keyword of keywords) {
      if (question.includes(keyword) || content.includes(keyword)) {
        return keyword;
      }
    }
    return '';
  }

  private categorize(topic: string): string {
    const topicLower = topic.toLowerCase();
    if (topicLower.includes('polity') || topicLower.includes('constitution')) return 'polity';
    if (topicLower.includes('history')) return 'history';
    if (topicLower.includes('geography') || topicLower.includes('river')) return 'geography';
    if (topicLower.includes('economy')) return 'economy';
    if (topicLower.includes('science')) return 'science';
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
      if (matches) {
        tags.push(...matches.map(m => m.toLowerCase()));
      }
    }

    return [...new Set(tags)].slice(0, 5);
  }

  /**
   * Process random pages and index questions
   */
  async processRandomPages(
    count: number,
    excludePages: number[] = []
  ): Promise<{
    pagesProcessed: number;
    questionsGenerated: number;
    topics: string[];
  }> {
    const es = ElasticsearchService.getInstance();
    
    // Fetch all pages
    const allPages = await this.fetchDocumentContent();
    
    // Filter out already processed pages
    const availablePages = allPages.filter(p => !excludePages.includes(p.pageNumber));
    
    if (availablePages.length === 0) {
      logger.info('All pages have been processed');
      return { pagesProcessed: 0, questionsGenerated: 0, topics: [] };
    }

    // Select random pages
    const pagesToProcess = this.shuffleArray(availablePages).slice(0, count);
    
    let totalQuestions = 0;
    const topics: string[] = [];

    for (const page of pagesToProcess) {
      logger.info({ pageNumber: page.pageNumber, topic: page.topic }, 'Processing page');
      
      // Generate questions
      const questions = await this.processContentWithAI(page);
      
      if (questions.length > 0) {
        // Index to Elasticsearch
        await es.indexQuestions(questions);
        
        // Track processed page
        await es.indexContent(
          page.pageNumber,
          page.content,
          page.topic,
          questions.length
        );
        
        totalQuestions += questions.length;
        topics.push(page.topic);
      }

      // Rate limiting - wait between pages
      await this.sleep(1000);
    }

    return {
      pagesProcessed: pagesToProcess.length,
      questionsGenerated: totalQuestions,
      topics: [...new Set(topics)],
    };
  }

  private shuffleArray<T>(array: T[]): T[] {
    const shuffled = [...array];
    for (let i = shuffled.length - 1; i > 0; i--) {
      const j = Math.floor(Math.random() * (i + 1));
      [shuffled[i], shuffled[j]] = [shuffled[j], shuffled[i]];
    }
    return shuffled;
  }

  private sleep(ms: number): Promise<void> {
    return new Promise(resolve => setTimeout(resolve, ms));
  }
}
