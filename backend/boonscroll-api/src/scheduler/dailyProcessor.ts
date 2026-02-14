import cron from 'node-cron';
import { config } from '../config';
import { logger } from '../utils/logger';
import { DocumentProcessor } from './documentProcessor';
import { ElasticsearchService } from '../services/elasticsearch';
import { RedisService } from '../services/redis';

/**
 * Daily Content Processor
 * Runs at 4 AM every day to:
 * 1. Fetch random pages from the UPSC document
 * 2. Process content through AI to generate Q&A
 * 3. Index generated questions to Elasticsearch
 * 
 * This replaces the real-time n8n AI agent calls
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
    logger.info('Starting daily content processing...');

    const processor = new DocumentProcessor();
    
    // Get already processed pages
    const es = ElasticsearchService.getInstance();
    const processedPages = await es.getProcessedPages();
    
    logger.info(`Already processed ${processedPages.length} pages`);

    // Process new pages
    const result = await processor.processRandomPages(
      config.schedulerPagesPerDay,
      processedPages
    );

    logger.info({
      pagesProcessed: result.pagesProcessed,
      questionsGenerated: result.questionsGenerated,
      topics: result.topics,
    }, 'Daily processing completed');

    // Clear topics cache to reflect new content
    await redis.cacheTopics([]);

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
    // Initialize services
    await ElasticsearchService.getInstance().initialize();
    await RedisService.getInstance().initialize();

    // Schedule daily run at 4 AM
    cron.schedule(config.schedulerCronTime, async () => {
      logger.info('Scheduled task triggered');
      await runDailyProcessor();
    }, {
      timezone: 'Asia/Kolkata', // IST
    });

    logger.info(`Daily processor scheduled for ${config.schedulerCronTime} IST`);

    // Run immediately if this is a manual execution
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
