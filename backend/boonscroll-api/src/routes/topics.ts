import { FastifyInstance } from 'fastify';
import { ElasticsearchService } from '../services/elasticsearch';
import { RedisService } from '../services/redis';
import { TopicsResponse } from '../types';

export async function topicsRoutes(app: FastifyInstance) {
  const es = ElasticsearchService.getInstance();
  const redis = RedisService.getInstance();

  /**
   * GET /api/v1/topics
   * Get all available topics with question counts
   */
  app.get('/topics', {
    schema: {
      description: 'Get all available topics',
      tags: ['Topics'],
      response: {
        200: {
          type: 'object',
          properties: {
            topics: { type: 'array' },
            popularTopics: { type: 'array' },
            totalQuestions: { type: 'number' },
          },
        },
      },
    },
  }, async (request, reply) => {
    // Try cache first
    const cached = await redis.getCachedTopics();
    if (cached) {
      const popularTopics = await redis.getPopularTopics(10);
      return reply.send({
        topics: cached,
        popularTopics,
        totalQuestions: cached.reduce((sum: number, t: any) => sum + t.questionCount, 0),
      });
    }

    const topics = await es.getTopics();
    const popularTopics = await redis.getPopularTopics(10);

    // Cache topics
    await redis.cacheTopics(topics);

    const response: TopicsResponse = {
      topics,
      popularTopics,
      totalQuestions: topics.reduce((sum, t) => sum + t.questionCount, 0),
    };

    return reply.send(response);
  });

  /**
   * GET /api/v1/topics/popular
   * Get trending/popular topics
   * NOTE: Must be registered BEFORE the /topics/:name parametric route
   */
  app.get('/topics/popular', {
    schema: {
      description: 'Get trending topics',
      tags: ['Topics'],
      querystring: {
        type: 'object',
        properties: {
          limit: { type: 'string', default: '10' },
        },
      },
    },
  }, async (request, reply) => {
    const limit = parseInt((request.query as any).limit || '10');
    const popularTopics = await redis.getPopularTopics(limit);

    return reply.send({
      topics: popularTopics,
      period: 'today',
    });
  });

  /**
   * GET /api/v1/topics/suggested
   * Get suggested topics based on user history
   * NOTE: Must be registered BEFORE the /topics/:name parametric route
   */
  app.get<{
    Querystring: { userId?: string; currentTopic?: string };
  }>('/topics/suggested', {
    schema: {
      description: 'Get topic suggestions',
      tags: ['Topics'],
    },
  }, async (request, reply) => {
    const { currentTopic } = request.query;
    const topics = await es.getTopics();
    let suggestions = topics
      .filter(t => t.name !== currentTopic)
      .sort((a, b) => b.questionCount - a.questionCount)
      .slice(0, 10)
      .map(t => t.name);
    const popular = await redis.getPopularTopics(5);
    suggestions = [...new Set([...popular, ...suggestions])]
      .filter(s => s !== currentTopic)
      .slice(0, 10);
    return reply.send({ suggestions, currentTopic });
  });

  /**
   * GET /api/v1/topics/:name
   * Get details for a specific topic
   */
  app.get<{
    Params: { name: string };
  }>('/topics/:name', {
    schema: {
      description: 'Get topic details',
      tags: ['Topics'],
      params: {
        type: 'object',
        properties: {
          name: { type: 'string' },
        },
        required: ['name'],
      },
    },
  }, async (request, reply) => {
    const { name } = request.params;

    // Search to get topic stats
    const result = await es.searchQuestions({
      topic: name,
      size: 1,
      fuzzyMatch: false,
    });

    if (result.total === 0) {
      // Try fuzzy search
      const fuzzyResult = await es.searchQuestions({
        topic: name,
        size: 1,
        fuzzyMatch: true,
      });

      if (fuzzyResult.total === 0) {
        return reply.status(404).send({
          error: 'Topic not found',
          suggestion: 'Try searching with a different term',
        });
      }

      return reply.send({
        name: fuzzyResult.hits[0]?.topic || name,
        questionCount: fuzzyResult.total,
        matched: 'fuzzy',
      });
    }

    return reply.send({
      name,
      questionCount: result.total,
      matched: 'exact',
    });
  });

}
