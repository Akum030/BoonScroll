import { FastifyInstance } from 'fastify';
import { ElasticsearchService } from '../services/elasticsearch';
import { RedisService } from '../services/redis';
import { HealthResponse } from '../types';

const startTime = Date.now();

export async function healthRoutes(app: FastifyInstance) {
  /**
   * GET /api/v1/health
   * Health check endpoint for load balancers
   */
  app.get('/health', {
    schema: {
      description: 'Health check endpoint',
      tags: ['Health'],
      response: {
        200: {
          type: 'object',
          properties: {
            status: { type: 'string' },
            version: { type: 'string' },
            uptime: { type: 'number' },
            services: {
              type: 'object',
              properties: {
                elasticsearch: { type: 'string' },
                redis: { type: 'string' },
              },
            },
          },
        },
      },
    },
  }, async (request, reply) => {
    const esHealth = await checkElasticsearch();
    const redisHealth = await checkRedis();

    const allHealthy = esHealth && redisHealth;

    const response: HealthResponse = {
      status: allHealthy ? 'healthy' : 'degraded',
      version: '1.0.0',
      uptime: Math.floor((Date.now() - startTime) / 1000),
      services: {
        elasticsearch: esHealth ? 'up' : 'down',
        redis: redisHealth ? 'up' : 'down',
      },
    };

    return reply.status(allHealthy ? 200 : 503).send(response);
  });

  /**
   * GET /api/v1/health/ready
   * Readiness check for Kubernetes
   */
  app.get('/health/ready', async (request, reply) => {
    const esHealth = await checkElasticsearch();
    const redisHealth = await checkRedis();

    if (esHealth && redisHealth) {
      return reply.send({ ready: true });
    }
    return reply.status(503).send({ ready: false });
  });

  /**
   * GET /api/v1/health/live
   * Liveness check for Kubernetes
   */
  app.get('/health/live', async (request, reply) => {
    return reply.send({ alive: true });
  });

  /**
   * GET /api/v1/stats
   * Get API statistics
   */
  app.get('/stats', async (request, reply) => {
    const redis = RedisService.getInstance();
    const dau = await redis.getDailyActiveUsers();
    const popularTopics = await redis.getPopularTopics(5);

    return reply.send({
      dailyActiveUsers: dau,
      popularTopics,
      uptime: Math.floor((Date.now() - startTime) / 1000),
    });
  });
}

async function checkElasticsearch(): Promise<boolean> {
  try {
    return await ElasticsearchService.getInstance().ping();
  } catch {
    return false;
  }
}

async function checkRedis(): Promise<boolean> {
  try {
    const redis = RedisService.getInstance();
    await redis.getClient().ping();
    return true;
  } catch {
    return false;
  }
}
