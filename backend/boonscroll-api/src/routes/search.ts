import { FastifyInstance } from 'fastify';
import { ElasticsearchService } from '../services/elasticsearch';
import { RedisService } from '../services/redis';
import { SearchRequest } from '../types';
import { config } from '../config';
import { logger } from '../utils/logger';
import axios from 'axios';

/**
 * Call the n8n fallback webhook to generate AI-powered Q&A
 * when a topic is not found in Elasticsearch.
 * Returns formatted questions or empty array on failure.
 */
async function fetchFallbackQuestions(query: string): Promise<{
  questions: any[];
  overview: string;
  sourceType: string;
}> {
  try {
    logger.info({ query }, 'Triggering Groq AI fallback via n8n');
    const response = await axios.post(
      config.n8nFallbackWebhookUrl,
      { topic: query, count: 20 },
      {
        timeout: 120_000, // 120s — Groq AI generation
        headers: { 'Content-Type': 'application/json' },
      },
    );

    const data = response.data;
    const raw: any[] = Array.isArray(data)
      ? data
      : data.questions ?? [];

    const questions = raw.map((q: any, idx: number) => ({
      id: `fallback_${Date.now()}_${idx}`,
      question: q.question || '',
      answer: q.answer || '',
      topic: query,
      subtopic: q.subtopic || '',
      category: 'general',
      difficulty: q.difficulty || 'medium',
      tags: q.tags || [],
      sourceType: 'web',
      imageUrl: '',
    }));

    logger.info({ query, count: questions.length }, 'Fallback returned questions');
    return {
      questions,
      overview: data.overview || '',
      sourceType: 'web',
    };
  } catch (error: any) {
    logger.error({ error: error.message, query }, 'Fallback webhook failed');
    return { questions: [], overview: '', sourceType: 'web' };
  }
}

export async function searchRoutes(app: FastifyInstance) {
  const es = ElasticsearchService.getInstance();
  const redis = RedisService.getInstance();

  /**
   * GET /api/v1/search
   * Fuzzy search across all questions
   * Supports partial matching, typo tolerance, and synonym expansion
   */
  app.get<{
    Querystring: {
      q: string;
      size?: string;
      page?: string;
      category?: string;
      difficulty?: string;
      userId?: string;
    };
  }>('/search', {
    schema: {
      description: 'Search questions with fuzzy matching',
      tags: ['Search'],
      querystring: {
        type: 'object',
        properties: {
          q: { type: 'string', description: 'Search query' },
          size: { type: 'string', default: '20' },
          page: { type: 'string', default: '0' },
          category: { type: 'string' },
          difficulty: { type: 'string' },
          userId: { type: 'string' },
        },
        required: ['q'],
      },
    },
  }, async (request, reply) => {
    const { q, size, page, category, difficulty, userId } = request.query;
    const pageNum = parseInt(page || '0');
    const pageSize = Math.min(parseInt(size || '20'), 50);

    // Track search for analytics
    redis.incrementTopicPopularity(q);

    let excludeIds: string[] = [];
    if (userId) {
      excludeIds = await redis.getViewedQuestions(userId);
    }

    const result = await es.searchQuestions({
      query: q,
      size: pageSize,
      from: pageNum * pageSize,
      fuzzyMatch: true,
      category,
      difficulty,
      excludeIds,
    });

    // If no results found in ES, trigger web fallback via n8n
    if (result.total === 0 && pageNum === 0) {
      logger.info({ query: q }, 'No ES results — triggering web fallback');
      const fallback = await fetchFallbackQuestions(q);

      if (fallback.questions.length > 0) {
        return reply.send({
          questions: fallback.questions.map(fq => ({
            id: fq.id,
            question: fq.question,
            answer: fq.answer,
            topic: fq.topic,
            imageUrl: '',
            sourceType: 'web',
          })),
          query: q,
          totalResults: fallback.questions.length,
          took: 0,
          hasMore: false,
          nextPage: undefined,
          sourceType: 'web',
          overview: fallback.overview,
        });
      }
    }

    return reply.send({
      questions: result.hits.map(q => ({
        id: q.id,
        question: q.question,
        answer: q.answer,
        topic: q.topic,
        imageUrl: '',
      })),
      query: q,
      totalResults: result.total,
      took: result.took,
      hasMore: result.hits.length === pageSize,
      nextPage: result.hits.length === pageSize ? pageNum + 1 : undefined,
    });
  });

  /**
   * POST /api/v1/search
   * Search endpoint (alternative to GET)
   */
  app.post<{
    Body: SearchRequest;
  }>('/search', {
    schema: {
      description: 'Search questions (POST)',
      tags: ['Search'],
      body: {
        type: 'object',
        properties: {
          query: { type: 'string' },
          size: { type: 'number', default: 20 },
          fuzzy: { type: 'boolean', default: true },
          category: { type: 'string' },
          difficulty: { type: 'string' },
        },
        required: ['query'],
      },
    },
  }, async (request, reply) => {
    const { query, size = 20, fuzzy = true, category, difficulty } = request.body;

    const result = await es.searchQuestions({
      query,
      size: Math.min(size, 50),
      fuzzyMatch: fuzzy,
      category,
      difficulty,
    });

    return reply.send({
      questions: result.hits,
      query,
      totalResults: result.total,
      took: result.took,
    });
  });

  /**
   * GET /api/v1/search/suggest
   * Autocomplete suggestions for search
   */
  app.get<{
    Querystring: { prefix: string; size?: string };
  }>('/search/suggest', {
    schema: {
      description: 'Get search autocomplete suggestions',
      tags: ['Search'],
      querystring: {
        type: 'object',
        properties: {
          prefix: { type: 'string', minLength: 2 },
          size: { type: 'string', default: '5' },
        },
        required: ['prefix'],
      },
    },
  }, async (request, reply) => {
    const { prefix, size } = request.query;

    const suggestions = await es.getSuggestions(prefix, parseInt(size || '5'));

    return reply.send({
      suggestions,
      prefix,
    });
  });

  /**
   * GET /api/v1/search/topic/:topic
   * Search within a specific topic (infinite scroll)
   */
  app.get<{
    Params: { topic: string };
    Querystring: { page?: string; size?: string; userId?: string };
  }>('/search/topic/:topic', {
    schema: {
      description: 'Get questions for a topic with infinite scroll',
      tags: ['Search'],
      params: {
        type: 'object',
        properties: {
          topic: { type: 'string' },
        },
        required: ['topic'],
      },
    },
  }, async (request, reply) => {
    const { topic } = request.params;
    const page = parseInt(request.query.page || '0');
    const size = Math.min(parseInt(request.query.size || '10'), 50);
    const userId = request.query.userId;

    // Track popularity
    redis.incrementTopicPopularity(topic);

    // Try cache first
    const cacheKey = `search:${topic}:${page}:${size}`;
    const cached = await redis.getCachedQuestions(cacheKey);
    
    if (cached) {
      return reply.send({
        questions: cached,
        topic,
        totalQuestions: cached.length,
        hasMore: cached.length === size,
        nextPage: cached.length === size ? page + 1 : undefined,
      });
    }

    let excludeIds: string[] = [];
    if (userId) {
      excludeIds = await redis.getViewedQuestions(userId);
    }

    const result = await es.searchQuestions({
      topic,
      size,
      from: page * size,
      fuzzyMatch: true,
      excludeIds,
    });

    // Cache
    if (result.hits.length > 0) {
      await redis.cacheQuestions(cacheKey, result.hits);
    }

    return reply.send({
      questions: result.hits.map(q => ({
        id: q.id,
        question: q.question,
        answer: q.answer,
        imageUrl: '',
      })),
      topic,
      totalQuestions: result.total,
      hasMore: result.hits.length === size && (page + 1) * size < result.total,
      nextPage: result.hits.length === size ? page + 1 : undefined,
    });
  });
}
