import { FastifyInstance } from 'fastify';
import { ElasticsearchService } from '../services/elasticsearch';
import { RedisService } from '../services/redis';
import { SearchRequest } from '../types';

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
