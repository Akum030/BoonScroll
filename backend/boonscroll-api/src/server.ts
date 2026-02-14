import Fastify, { FastifyInstance } from 'fastify';
import cors from '@fastify/cors';
import helmet from '@fastify/helmet';
import rateLimit from '@fastify/rate-limit';
import swagger from '@fastify/swagger';
import swaggerUi from '@fastify/swagger-ui';
import { config } from './config';
import { logger } from './utils/logger';
import { questionsRoutes } from './routes/questions';
import { topicsRoutes } from './routes/topics';
import { searchRoutes } from './routes/search';
import { healthRoutes } from './routes/health';
import { ElasticsearchService } from './services/elasticsearch';
import { RedisService } from './services/redis';

const buildServer = async (): Promise<FastifyInstance> => {
  const app = Fastify({
    logger: true,
    trustProxy: true,
    // Enable request ID for tracing
    requestIdHeader: 'x-request-id',
    requestIdLogLabel: 'reqId',
  });

  // Security headers
  await app.register(helmet, {
    contentSecurityPolicy: false,
  });

  // CORS for mobile app
  await app.register(cors, {
    origin: true,
    methods: ['GET', 'POST', 'PUT', 'DELETE'],
    credentials: true,
  });

  // Rate limiting - 1000 requests per minute per IP (scales for millions)
  await app.register(rateLimit, {
    max: config.rateLimitMax,
    timeWindow: config.rateLimitWindow,
    cache: 10000, // Cache 10k IPs in memory
    redis: RedisService.getInstance().getClient(),
    keyGenerator: (request) => {
      return request.headers['x-forwarded-for']?.toString() || request.ip;
    },
  });

  // API Documentation
  await app.register(swagger, {
    openapi: {
      info: {
        title: 'BoonScroll API',
        description: 'High-performance UPSC Q&A API for millions of users',
        version: '1.0.0',
      },
      servers: [
        { url: `http://localhost:${config.port}`, description: 'Development' },
        { url: 'https://api.boonscroll.in', description: 'Production' },
      ],
    },
  });

  await app.register(swaggerUi, {
    routePrefix: '/docs',
  });

  // Initialize services
  await ElasticsearchService.getInstance().initialize();
  await RedisService.getInstance().initialize();

  // Register routes
  await app.register(healthRoutes, { prefix: '/api/v1' });
  await app.register(questionsRoutes, { prefix: '/api/v1' });
  await app.register(topicsRoutes, { prefix: '/api/v1' });
  await app.register(searchRoutes, { prefix: '/api/v1' });

  // Legacy endpoint for backward compatibility with current n8n webhook
  app.post('/webhook/lets_upsc', async (request, reply) => {
    const { topic, count } = request.body as { topic: string; count: number };
    
    // Redirect to new search endpoint
    const questions = await ElasticsearchService.getInstance().searchQuestions({
      topic,
      size: count || 20,
      fuzzyMatch: true,
    });

    return reply.send({
      questions: questions.hits,
      topic,
      totalQuestions: questions.total,
      source: 'BoonScroll Elasticsearch',
      generatedAt: new Date().toISOString(),
    });
  });

  // Global error handler
  app.setErrorHandler((error, request, reply) => {
    logger.error({ error, reqId: request.id }, 'Request error');
    
    return reply.status(error.statusCode || 500).send({
      error: 'Internal Server Error',
      message: config.nodeEnv === 'development' ? error.message : 'Something went wrong',
      requestId: request.id,
    });
  });

  return app;
};

const start = async () => {
  try {
    const app = await buildServer();
    
    await app.listen({
      port: config.port,
      host: config.host,
    });

    logger.info(`🚀 BoonScroll API running on http://${config.host}:${config.port}`);
    logger.info(`📚 API Docs available at http://${config.host}:${config.port}/docs`);
    
    // Graceful shutdown
    const shutdown = async (signal: string) => {
      logger.info(`${signal} received, shutting down gracefully...`);
      await app.close();
      await ElasticsearchService.getInstance().close();
      await RedisService.getInstance().close();
      process.exit(0);
    };

    process.on('SIGTERM', () => shutdown('SIGTERM'));
    process.on('SIGINT', () => shutdown('SIGINT'));
    
  } catch (error) {
    logger.error(error, 'Failed to start server');
    process.exit(1);
  }
};

start();
