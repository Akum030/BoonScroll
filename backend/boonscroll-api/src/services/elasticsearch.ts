import { Client } from '@elastic/elasticsearch';
import { config } from '../config';
import { logger } from '../utils/logger';
import { Question, SearchParams, SearchResult, Topic, TopicRecord, DocumentTopic } from '../types';
import { v4 as uuidv4 } from 'uuid';

/**
 * Elasticsearch Service - Handles all search operations
 * Optimized for millions of concurrent users with:
 * - Connection pooling
 * - Request batching
 * - Fuzzy search for typo tolerance
 * - Multi-field search
 */
export class ElasticsearchService {
  private static instance: ElasticsearchService;
  private client: Client;
  private readonly questionsIndex: string;
  private readonly contentIndex: string;
  private readonly topicsIndex: string;

  private constructor() {
    this.questionsIndex = config.elasticsearchIndexQuestions;
    this.contentIndex = config.elasticsearchIndexContent;
    this.topicsIndex = 'boonscroll_topics';
    
    this.client = new Client({
      node: config.elasticsearchUrl,
      auth: config.elasticsearchUsername && config.elasticsearchPassword ? {
        username: config.elasticsearchUsername,
        password: config.elasticsearchPassword,
      } : undefined,
      maxRetries: 3,
      requestTimeout: 30000,
      sniffOnStart: false,  // Disabled for single-node / local dev
      sniffInterval: false as any,
    });
  }

  static getInstance(): ElasticsearchService {
    if (!ElasticsearchService.instance) {
      ElasticsearchService.instance = new ElasticsearchService();
    }
    return ElasticsearchService.instance;
  }

  async initialize(): Promise<void> {
    try {
      // Check connection
      await this.client.ping();
      logger.info('Connected to Elasticsearch');

      // Create indices if they don't exist
      await this.createIndices();
      
    } catch (error) {
      logger.error({ error }, 'Failed to connect to Elasticsearch');
      throw error;
    }
  }

  private async createIndices(): Promise<void> {
    // Questions index - optimized for search
    const questionsExists = await this.client.indices.exists({ index: this.questionsIndex });
    
    if (!questionsExists) {
      await this.client.indices.create({
        index: this.questionsIndex,
        body: {
          settings: {
            number_of_shards: 5,    // For horizontal scaling
            number_of_replicas: 1,  // For high availability
            analysis: {
              analyzer: {
                upsc_analyzer: {
                  type: 'custom',
                  tokenizer: 'standard',
                  filter: ['lowercase', 'asciifolding', 'upsc_synonyms', 'edge_ngram_filter'],
                },
                search_analyzer: {
                  type: 'custom',
                  tokenizer: 'standard',
                  filter: ['lowercase', 'asciifolding', 'upsc_synonyms'],
                },
              },
              filter: {
                upsc_synonyms: {
                  type: 'synonym',
                  synonyms: [
                    'constitution, fundamental law, charter',
                    'parliament, lok sabha, rajya sabha, legislature',
                    'president, rashtrapati',
                    'pm, prime minister',
                    'sc, supreme court',
                    'hc, high court',
                    'art, article',
                    'amend, amendment',
                    'fr, fundamental rights',
                    'dpsp, directive principles',
                    'upsc, civil services',
                    'ias, indian administrative service',
                    'ips, indian police service',
                  ],
                },
                edge_ngram_filter: {
                  type: 'edge_ngram',
                  min_gram: 2,
                  max_gram: 20,
                },
              },
            },
            index: {
              refresh_interval: '1s',
              max_result_window: 50000,
            },
          },
          mappings: {
            properties: {
              id: { type: 'keyword' },
              question: {
                type: 'text',
                analyzer: 'upsc_analyzer',
                search_analyzer: 'search_analyzer',
                fields: {
                  exact: { type: 'keyword' },
                  suggest: {
                    type: 'completion',
                    analyzer: 'simple',
                    preserve_separators: true,
                    preserve_position_increments: true,
                    max_input_length: 50,
                  },
                },
              },
              answer: {
                type: 'text',
                analyzer: 'upsc_analyzer',
                search_analyzer: 'search_analyzer',
              },
              topic: {
                type: 'text',
                fields: {
                  keyword: { type: 'keyword' },
                },
              },
              subtopic: {
                type: 'text',
                fields: {
                  keyword: { type: 'keyword' },
                },
              },
              category: { type: 'keyword' },
              difficulty: { type: 'keyword' },
              tags: { type: 'keyword' },
              sourcePageNumber: { type: 'integer' },
              sourceType: { type: 'keyword' },  // 'owner-notes' | 'web' | 'ai-generated'
              generatedAt: { type: 'date' },
              viewCount: { type: 'integer' },
              relevanceScore: { type: 'float' },
              topicOrder: { type: 'integer' },
              questionOrder: { type: 'integer' },
              imageUrl: { type: 'keyword' },
            },
          },
        },
      });
      logger.info(`Created index: ${this.questionsIndex}`);
    }

    // Content index - for original document pages
    const contentExists = await this.client.indices.exists({ index: this.contentIndex });
    
    if (!contentExists) {
      await this.client.indices.create({
        index: this.contentIndex,
        body: {
          settings: {
            number_of_shards: 3,
            number_of_replicas: 1,
          },
          mappings: {
            properties: {
              id: { type: 'keyword' },
              pageNumber: { type: 'integer' },
              content: { type: 'text' },
              topic: { type: 'keyword' },
              processedAt: { type: 'date' },
              questionsGenerated: { type: 'integer' },
            },
          },
        },
      });
      logger.info(`Created index: ${this.contentIndex}`);
    }

    // Topics index - tracks processed topics and their order
    const topicsExists = await this.client.indices.exists({ index: this.topicsIndex });
    if (!topicsExists) {
      await this.client.indices.create({
        index: this.topicsIndex,
        body: {
          settings: { number_of_shards: 1, number_of_replicas: 0 },
          mappings: {
            properties: {
              name: { type: 'keyword' },
              summary: { type: 'text' },
              processedAt: { type: 'date' },
              questionCount: { type: 'integer' },
              topicOrder: { type: 'integer' },
            },
          },
        },
      });
      logger.info(`Created index: ${this.topicsIndex}`);
    }
  }

  /**
   * Search questions with fuzzy matching and relevance scoring
   * Optimized for real-time search with millions of users
   */
  async searchQuestions(params: SearchParams): Promise<SearchResult> {
    const {
      topic,
      query,
      size = 20,
      from = 0,
      fuzzyMatch = true,
      category,
      difficulty,
      excludeIds = [],
    } = params;

    const must: any[] = [];
    const should: any[] = [];
    const filter: any[] = [];

    // Topic search - primary
    if (topic) {
      if (fuzzyMatch) {
        should.push({
          multi_match: {
            query: topic,
            fields: ['topic^3', 'subtopic^2', 'question', 'answer', 'tags^2'],
            type: 'best_fields',
            fuzziness: 'AUTO',
            prefix_length: 2,
            operator: 'or',
          },
        });
        // Exact topic match boost
        should.push({
          match_phrase: {
            topic: {
              query: topic,
              boost: 5,
            },
          },
        });
      } else {
        must.push({
          match: {
            'topic.keyword': topic,
          },
        });
      }
    }

    // Free text search
    if (query) {
      must.push({
        multi_match: {
          query,
          fields: ['question^3', 'answer^2', 'topic^2', 'subtopic', 'tags'],
          type: 'best_fields',
          fuzziness: 'AUTO',
        },
      });
    }

    // Filters
    if (category) {
      filter.push({ term: { category } });
    }
    if (difficulty) {
      filter.push({ term: { difficulty } });
    }
    if (excludeIds.length > 0) {
      filter.push({ bool: { must_not: { terms: { id: excludeIds } } } });
    }

    const searchBody = {
      query: {
        bool: {
          must: must.length > 0 ? must : undefined,
          should: should.length > 0 ? should : undefined,
          filter: filter.length > 0 ? filter : undefined,
          minimum_should_match: should.length > 0 && must.length === 0 ? 1 : undefined,
        },
      },
      size,
      from,
      sort: [
        { _score: 'desc' },
        { relevanceScore: 'desc' },
        { viewCount: 'desc' },
      ] as any,
      _source: ['id', 'question', 'answer', 'topic', 'subtopic', 'category', 'difficulty', 'tags'],
    };

    try {
      const response = await this.client.search({
        index: this.questionsIndex,
        body: searchBody,
      });

      const hits = response.hits.hits.map((hit: any) => ({
        ...hit._source,
        score: hit._score,
      }));

      return {
        hits,
        total: typeof response.hits.total === 'number' 
          ? response.hits.total 
          : response.hits.total?.value || 0,
        took: response.took,
      };
    } catch (error) {
      logger.error({ error, params }, 'Elasticsearch search failed');
      throw error;
    }
  }

  /**
   * Get infinite scroll questions for a topic
   * Returns paginated results for seamless scrolling
   */
  async getTopicQuestions(
    topic: string, 
    page: number = 0, 
    pageSize: number = 10,
    excludeIds: string[] = []
  ): Promise<SearchResult> {
    return this.searchQuestions({
      topic,
      size: pageSize,
      from: page * pageSize,
      fuzzyMatch: true,
      excludeIds,
    });
  }

  /**
   * Get all available topics with question counts
   */
  async getTopics(): Promise<Topic[]> {
    const response = await this.client.search({
      index: this.questionsIndex,
      body: {
        size: 0,
        aggs: {
          topics: {
            terms: {
              field: 'topic.keyword',
              size: 100,
              order: { _count: 'desc' },
            },
            aggs: {
              subtopics: {
                terms: {
                  field: 'subtopic.keyword',
                  size: 20,
                },
              },
            },
          },
        },
      },
    });

    const buckets = (response.aggregations?.topics as any)?.buckets || [];
    
    return buckets.map((bucket: any) => ({
      name: bucket.key,
      questionCount: bucket.doc_count,
      subtopics: bucket.subtopics?.buckets?.map((sub: any) => ({
        name: sub.key,
        questionCount: sub.doc_count,
      })) || [],
    }));
  }

  /**
   * Autocomplete suggestions for search.
   * Uses completion suggester first, then falls back to wildcard/match_phrase_prefix
   * so typing "con" still matches questions containing "constitution".
   */
  async getSuggestions(prefix: string, size: number = 5): Promise<string[]> {
    // 1. Try completion suggester (matches from start of question)
    const response = await this.client.search({
      index: this.questionsIndex,
      body: {
        suggest: {
          topic_suggest: {
            prefix,
            completion: {
              field: 'question.suggest',
              size,
              skip_duplicates: true,
              fuzzy: {
                fuzziness: 'AUTO',
              },
            },
          },
        },
      },
    });

    const completionSuggestions = response.suggest?.topic_suggest?.[0]?.options || [];
    const results = (Array.isArray(completionSuggestions) ? completionSuggestions : [completionSuggestions])
      .map((s: any) => s.text);

    if (results.length >= size) return results;

    // 2. Fallback: match_phrase_prefix for mid-text matches (e.g. "con" → "constitution")
    const fallback = await this.client.search({
      index: this.questionsIndex,
      body: {
        size: size - results.length,
        _source: ['question'],
        query: {
          match_phrase_prefix: {
            question: {
              query: prefix,
              max_expansions: 50,
            },
          },
        },
      },
    });

    const fallbackHits = (fallback.hits?.hits || []) as Array<{ _source: { question: string } }>;
    const fallbackTexts = fallbackHits.map((h) => h._source.question);

    // Deduplicate and merge
    const merged = [...results];
    for (const text of fallbackTexts) {
      if (!merged.includes(text)) merged.push(text);
      if (merged.length >= size) break;
    }

    return merged;
  }

  /**
   * Index generated questions (used by daily scheduler)
   */
  async indexQuestions(questions: Omit<Question, 'id'>[]): Promise<void> {
    if (questions.length === 0) return;

    const operations = questions.flatMap((q) => [
      { index: { _index: this.questionsIndex } },
      {
        ...q,
        id: uuidv4(),
        generatedAt: new Date().toISOString(),
        viewCount: 0,
        relevanceScore: 1.0,
      },
    ]);

    const response = await this.client.bulk({
      refresh: true,
      body: operations,
    });

    if (response.errors) {
      const errors = response.items.filter((item: any) => item.index?.error);
      logger.error({ errors }, 'Some questions failed to index');
    }

    logger.info(`Indexed ${questions.length} questions`);
  }

  /**
   * Index document content (for tracking processed pages)
   */
  async indexContent(pageNumber: number, content: string, topic: string, questionsGenerated: number): Promise<void> {
    await this.client.index({
      index: this.contentIndex,
      id: `page_${pageNumber}`,
      body: {
        id: `page_${pageNumber}`,
        pageNumber,
        content: content.substring(0, 10000), // Store truncated for reference
        topic,
        processedAt: new Date().toISOString(),
        questionsGenerated,
      },
      refresh: true,
    });
  }

  /**
   * Get processed page numbers (to avoid re-processing)
   */
  async getProcessedPages(): Promise<number[]> {
    const response = await this.client.search({
      index: this.contentIndex,
      body: {
        size: 1000,
        _source: ['pageNumber'],
      },
    });

    return response.hits.hits.map((hit: any) => hit._source.pageNumber);
  }

  /**
   * Increment view count for a question
   */
  async incrementViewCount(questionId: string): Promise<void> {
    try {
      await this.client.update({
        index: this.questionsIndex,
        id: questionId,
        body: {
          script: {
            source: 'ctx._source.viewCount += 1',
          },
        },
      });
    } catch (error) {
      // Non-critical, log but don't throw
      logger.warn({ error, questionId }, 'Failed to increment view count');
    }
  }

  // ==================== Topic Management ====================

  /**
   * Get all processed topic names
   */
  async getProcessedTopicNames(): Promise<string[]> {
    try {
      const exists = await this.client.indices.exists({ index: this.topicsIndex });
      if (!exists) return [];
      const response = await this.client.search({
        index: this.topicsIndex,
        body: { size: 500, _source: ['name'] },
      });
      return response.hits.hits.map((hit: any) => hit._source.name);
    } catch {
      return [];
    }
  }

  /**
   * Check if a specific topic has been processed
   */
  async isTopicProcessed(topicName: string): Promise<boolean> {
    const names = await this.getProcessedTopicNames();
    return names.some(n => n.toLowerCase() === topicName.toLowerCase());
  }

  /**
   * Get the next topicOrder value
   */
  async getNextTopicOrder(): Promise<number> {
    try {
      const response = await this.client.search({
        index: this.topicsIndex,
        body: {
          size: 1,
          sort: [{ topicOrder: 'desc' }],
          _source: ['topicOrder'],
        },
      });
      const max = response.hits.hits[0]?._source as any;
      return (max?.topicOrder ?? -1) + 1;
    } catch {
      return 0;
    }
  }

  /**
   * Index a processed topic record
   */
  async indexTopic(topic: TopicRecord): Promise<void> {
    await this.client.index({
      index: this.topicsIndex,
      id: `topic_${topic.name.toLowerCase().replace(/\s+/g, '_')}`,
      body: topic,
      refresh: true,
    });
    logger.info({ topic: topic.name }, 'Topic record indexed');
  }

  /**
   * Get all topics in deterministic order (by topicOrder)
   */
  async getOrderedTopics(): Promise<TopicRecord[]> {
    try {
      const response = await this.client.search({
        index: this.topicsIndex,
        body: {
          size: 500,
          sort: [{ topicOrder: 'asc' }],
        },
      });
      return response.hits.hits.map((hit: any) => hit._source as TopicRecord);
    } catch {
      return [];
    }
  }

  /**
   * Get questions for a topic in deterministic order (by questionOrder)
   * Used for the shared feed — all students see the same order
   */
  async getTopicQuestionsOrdered(
    topicName: string,
    page: number = 0,
    pageSize: number = 20
  ): Promise<SearchResult> {
    try {
      const response = await this.client.search({
        index: this.questionsIndex,
        body: {
          query: {
            match: { 'topic.keyword': topicName },
          },
          size: pageSize,
          from: page * pageSize,
          sort: [{ questionOrder: 'asc' }],
          _source: ['id', 'question', 'answer', 'topic', 'subtopic', 'category', 'difficulty', 'tags', 'topicOrder', 'questionOrder', 'imageUrl'],
        },
      });

      const hits = response.hits.hits.map((hit: any) => ({
        ...hit._source,
      }));
      const total = typeof response.hits.total === 'number'
        ? response.hits.total
        : response.hits.total?.value || 0;

      return { hits, total, took: response.took };
    } catch (error) {
      logger.error({ error, topicName }, 'Failed to get ordered topic questions');
      return { hits: [], total: 0, took: 0 };
    }
  }

  /**
   * Index questions with topic order and question order
   */
  async indexQuestionsWithOrder(
    questions: Omit<Question, 'id'>[],
    topicOrder: number
  ): Promise<void> {
    if (questions.length === 0) return;

    const operations = questions.flatMap((q, index) => [
      { index: { _index: this.questionsIndex } },
      {
        ...q,
        id: uuidv4(),
        generatedAt: new Date().toISOString(),
        viewCount: 0,
        relevanceScore: 1.0,
        topicOrder,
        questionOrder: index,
      },
    ]);

    const response = await this.client.bulk({
      refresh: true,
      body: operations,
    });

    if (response.errors) {
      const errors = response.items.filter((item: any) => item.index?.error);
      logger.error({ errors: errors.slice(0, 3) }, 'Some questions failed to index');
    }

    logger.info(`Indexed ${questions.length} ordered questions (topicOrder=${topicOrder})`);
  }

  async ping(): Promise<boolean> {
    try {
      await this.client.ping();
      return true;
    } catch {
      return false;
    }
  }

  async close(): Promise<void> {
    await this.client.close();
    logger.info('Elasticsearch connection closed');
  }
}
