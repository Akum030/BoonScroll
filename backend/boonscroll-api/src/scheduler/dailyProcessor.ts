import cron from 'node-cron';
import { config } from '../config';
import { logger } from '../utils/logger';
import { DocumentProcessor } from './documentProcessor';
import { ElasticsearchService } from '../services/elasticsearch';
import { RedisService } from '../services/redis';

/**
 * Daily Content Processor
 * Runs at 3 AM IST every day to:
 * 1. Fetch the UPSC document from Google Docs
 * 2. Detect new topics not yet in Elasticsearch
 * 3. For each new topic → call n8n webhook (OpenRouter AI) → generate 50 Q&As
 * 4. Index the Q&As into Elasticsearch with sourceType='owner-notes'
 */
async function runDailyProcessor(): Promise<void> {
  const redis = RedisService.getInstance();

  // Acquire lock to prevent duplicate runs
  const lockAcquired = await redis.acquireLock('daily-processor', 3600);
  if (!lockAcquired) {
    logger.info('Daily processor already running, skipping...');
    return;
  }

  try {
    logger.info('Starting daily content processing via n8n...');

    const processor = new DocumentProcessor();
    const result = await processor.processNewTopics();

    logger.info(
      {
        topicsProcessed: result.topicsProcessed,
        questionsGenerated: result.questionsGenerated,
        newTopics: result.newTopics,
      },
      'Daily processing completed',
    );

    // Clear cached topics so the feed reflects new content
    if (result.topicsProcessed > 0) {
      await redis.deleteCachedTopics();
    }
  } catch (error) {
    logger.error({ error }, 'Daily processing failed');
    throw error;
  } finally {
    await redis.releaseLock('daily-processor');
  }
}

// Initialize services and start scheduler
async function start() {
  try {
    await ElasticsearchService.getInstance().initialize();
    await RedisService.getInstance().initialize();

    // Schedule daily run at 3 AM IST
    cron.schedule(
      config.schedulerCronTime,
      async () => {
        logger.info('Scheduled task triggered');
        await runDailyProcessor();
      },
      { timezone: 'Asia/Kolkata' },
    );

    logger.info(`Daily processor scheduled for ${config.schedulerCronTime} IST`);

    // Run immediately if --run-now flag is passed
    if (process.argv.includes('--run-now')) {
      logger.info('Running processor immediately (--run-now flag detected)');
      await runDailyProcessor();
    }
  } catch (error) {
    logger.error({ error }, 'Failed to start scheduler');
    process.exit(1);
  }
}

start();

export { runDailyProcessor };
