import { FastifyInstance } from 'fastify';
import { ElasticsearchService } from '../services/elasticsearch';
import { RedisService } from '../services/redis';
import { QuestionsResponse, GetQuestionsRequest } from '../types';
import { logger } from '../utils/logger';

export async function questionsRoutes(app: FastifyInstance) {
  const es = ElasticsearchService.getInstance();
  const redis = RedisService.getInstance();

  // ─── Shared Feed endpoints ───────────────────────────────────

  /**
   * GET /api/v1/feed/topics
   * Returns the ordered list of all indexed topics (deterministic).
   * All students see the same topic order.
   */
  app.get('/feed/topics', {
    schema: {
      description: 'Get ordered list of topics for the shared feed',
      tags: ['Feed'],
    },
  }, async (_request, reply) => {
    // Cache topics for 1 hour
    const cached = await redis.getCachedTopics();
    if (cached && cached.length > 0) {
      return reply.send({
        topics: cached.map((t: any) => ({
          name: t.name,
          questionCount: t.questionCount || 0,
          topicOrder: t.topicOrder ?? 0,
        })),
        totalTopics: cached.length,
        totalQuestions: cached.reduce((s: number, t: any) => s + (t.questionCount || 0), 0),
      });
    }

    const topics = await es.getOrderedTopics();
    if (topics.length > 0) {
      await redis.cacheTopics(topics);
    }

    return reply.send({
      topics: topics.map(t => ({
        name: t.name,
        questionCount: t.questionCount,
        topicOrder: t.topicOrder,
      })),
      totalTopics: topics.length,
      totalQuestions: topics.reduce((s, t) => s + t.questionCount, 0),
    });
  });

  /**
   * GET /api/v1/feed/:topic
   * Returns questions for a specific topic in deterministic (questionOrder) order.
   * Pagination: page=0 → Q 1-20, page=1 → Q 21-40, page=2 → Q 41-50
   * All students receive the exact same data for the same page.
   */
  app.get<{
    Params: { topic: string };
    Querystring: { page?: string; size?: string };
  }>('/feed/:topic', {
    schema: {
      description: 'Get ordered questions for a topic (shared feed)',
      tags: ['Feed'],
      params: {
        type: 'object',
        properties: { topic: { type: 'string' } },
        required: ['topic'],
      },
      querystring: {
        type: 'object',
        properties: {
          page: { type: 'string', default: '0' },
          size: { type: 'string', default: '20' },
        },
      },
    },
  }, async (request, reply) => {
    const { topic } = request.params;
    const page = parseInt(request.query.page || '0');
    const size = Math.min(parseInt(request.query.size || '20'), 50);

    redis.incrementTopicPopularity(topic);

    // Cache key is deterministic (same for all students)
    const cacheKey = `feed:${topic}:${page}:${size}`;
    const cached = await redis.getCachedQuestions(cacheKey);
    if (cached) {
      logger.debug({ topic, page }, 'Feed cache hit');
      return reply.send({
        questions: cached,
        topic,
        totalQuestions: cached.length,
        source: 'BoonScroll',
        generatedAt: new Date().toISOString(),
        hasMore: cached.length === size,
        nextPage: cached.length === size ? page + 1 : undefined,
      });
    }

    const result = await es.getTopicQuestionsOrdered(topic, page, size);

    if (result.hits.length > 0) {
      await redis.cacheQuestions(cacheKey, result.hits);
    }

    return reply.send({
      questions: result.hits.map(q => ({
        id: q.id,
        question: q.question,
        answer: q.answer,
        topic: q.topic,
        imageUrl: q.imageUrl || '',
      })),
      topic,
      totalQuestions: result.total,
      source: 'BoonScroll',
      generatedAt: new Date().toISOString(),
      hasMore: result.hits.length === size,
      nextPage: result.hits.length === size ? page + 1 : undefined,
    });
  });

  // ─── Legacy / compatibility endpoints ────────────────────────

  /**
   * GET /api/v1/questions/:topic
   * Kept for backward compatibility — proxies to the ordered feed.
   */
  app.get<{
    Params: { topic: string };
    Querystring: { page?: string; size?: string };
  }>('/questions/:topic', {
    schema: { description: 'Get questions for a topic (pagination)', tags: ['Questions'] },
  }, async (request, reply) => {
    const { topic } = request.params;
    const page = parseInt(request.query.page || '0');
    const size = Math.min(parseInt(request.query.size || '20'), 50);

    redis.incrementTopicPopularity(topic);

    const result = await es.getTopicQuestionsOrdered(topic, page, size);

    return reply.send({
      questions: result.hits.map(q => ({
        id: q.id,
        question: q.question,
        answer: q.answer,
        topic: q.topic,
        imageUrl: q.imageUrl || '',
      })),
      topic,
      totalQuestions: result.total,
      source: 'BoonScroll',
      generatedAt: new Date().toISOString(),
      hasMore: result.hits.length === size,
      nextPage: result.hits.length === size ? page + 1 : undefined,
    });
  });

  /**
   * POST /api/v1/questions/:id/view
   */
  app.post<{
    Params: { id: string };
  }>('/questions/:id/view', async (request, reply) => {
    const { id } = request.params;
    es.incrementViewCount(id).catch(() => {});
    return reply.send({ success: true });
  });
}
