import dotenv from 'dotenv';
import { z } from 'zod';

dotenv.config();

const configSchema = z.object({
  // Server
  port: z.coerce.number().default(3000),
  host: z.string().default('0.0.0.0'),
  nodeEnv: z.enum(['development', 'production', 'test']).default('development'),

  // Elasticsearch
  elasticsearchUrl: z.string().default('http://localhost:9200'),
  elasticsearchUsername: z.string().optional(),
  elasticsearchPassword: z.string().optional(),
  elasticsearchIndexQuestions: z.string().default('boonscroll_questions'),
  elasticsearchIndexContent: z.string().default('boonscroll_content'),

  // Redis
  redisUrl: z.string().default('redis://localhost:6379'),
  redisPassword: z.string().optional(),

  // OpenAI (for scheduled batch processing)
  openaiApiKey: z.string().optional(),
  openaiModel: z.string().default('gpt-4-turbo-preview'),

  // Google Docs
  googleServiceAccountEmail: z.string().optional(),
  googlePrivateKey: z.string().optional(),
  googleDocId: z.string().optional(),

  // n8n Workflow
  n8nWebhookUrl: z.string().default('http://localhost:5678/webhook/boonscroll-ingest'),
  n8nFallbackWebhookUrl: z.string().default('http://localhost:5678/webhook/boonscroll-fallback'),

  // Scheduler
  schedulerCronTime: z.string().default('0 3 * * *'),
  schedulerPagesPerDay: z.coerce.number().default(5),
  schedulerQuestionsPerPage: z.coerce.number().default(50),

  // Rate Limiting
  rateLimitMax: z.coerce.number().default(1000),
  rateLimitWindow: z.coerce.number().default(60000),

  // Cache
  cacheTtlQuestions: z.coerce.number().default(3600),
  cacheTtlTopics: z.coerce.number().default(86400),
});

export const config = configSchema.parse({
  port: process.env.PORT,
  host: process.env.HOST,
  nodeEnv: process.env.NODE_ENV,
  elasticsearchUrl: process.env.ELASTICSEARCH_URL,
  elasticsearchUsername: process.env.ELASTICSEARCH_USERNAME,
  elasticsearchPassword: process.env.ELASTICSEARCH_PASSWORD,
  elasticsearchIndexQuestions: process.env.ELASTICSEARCH_INDEX_QUESTIONS,
  elasticsearchIndexContent: process.env.ELASTICSEARCH_INDEX_CONTENT,
  redisUrl: process.env.REDIS_URL,
  redisPassword: process.env.REDIS_PASSWORD,
  openaiApiKey: process.env.OPENAI_API_KEY,
  openaiModel: process.env.OPENAI_MODEL,
  n8nWebhookUrl: process.env.N8N_WEBHOOK_URL,
  n8nFallbackWebhookUrl: process.env.N8N_FALLBACK_WEBHOOK_URL,
  googleServiceAccountEmail: process.env.GOOGLE_SERVICE_ACCOUNT_EMAIL,
  googlePrivateKey: process.env.GOOGLE_PRIVATE_KEY,
  googleDocId: process.env.GOOGLE_DOC_ID,
  schedulerCronTime: process.env.SCHEDULER_CRON_TIME,
  schedulerPagesPerDay: process.env.SCHEDULER_PAGES_PER_DAY,
  schedulerQuestionsPerPage: process.env.SCHEDULER_QUESTIONS_PER_PAGE,
  rateLimitMax: process.env.RATE_LIMIT_MAX,
  rateLimitWindow: process.env.RATE_LIMIT_WINDOW,
  cacheTtlQuestions: process.env.CACHE_TTL_QUESTIONS,
  cacheTtlTopics: process.env.CACHE_TTL_TOPICS,
});

export type Config = z.infer<typeof configSchema>;
