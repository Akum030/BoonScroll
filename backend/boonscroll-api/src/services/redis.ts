import Redis from 'ioredis';
import { config } from '../config';
import { logger } from '../utils/logger';

/**
 * Redis Service - Caching layer for high-performance
 * Handles:
 * - Question caching (reduces Elasticsearch hits by 90%)
 * - User session caching
 * - Rate limiting storage
 * - Topic popularity tracking
 */
export class RedisService {
  private static instance: RedisService;
  private client: Redis;
  private subscriber: Redis;

  private constructor() {
    const redisOptions = {
      host: new URL(config.redisUrl).hostname,
      port: parseInt(new URL(config.redisUrl).port || '6379'),
      password: config.redisPassword,
      maxRetriesPerRequest: 3,
      retryDelayOnFailover: 100,
      enableReadyCheck: true,
      lazyConnect: true,
    };

    this.client = new Redis(redisOptions);
    this.subscriber = new Redis(redisOptions);
  }

  static getInstance(): RedisService {
    if (!RedisService.instance) {
      RedisService.instance = new RedisService();
    }
    return RedisService.instance;
  }

  async initialize(): Promise<void> {
    try {
      await this.client.connect();
      await this.client.ping();
      logger.info('Connected to Redis');
    } catch (error) {
      logger.error({ error }, 'Failed to connect to Redis');
      throw error;
    }
  }

  getClient(): Redis {
    return this.client;
  }

  // ==================== Caching Operations ====================

  /**
   * Cache questions for a topic
   * TTL: 1 hour (questions don't change frequently)
   */
  async cacheQuestions(key: string, questions: any[], ttl: number = config.cacheTtlQuestions): Promise<void> {
    try {
      await this.client.setex(
        `questions:${key}`,
        ttl,
        JSON.stringify(questions)
      );
    } catch (error) {
      logger.warn({ error, key }, 'Failed to cache questions');
    }
  }

  async getCachedQuestions(key: string): Promise<any[] | null> {
    try {
      const cached = await this.client.get(`questions:${key}`);
      return cached ? JSON.parse(cached) : null;
    } catch (error) {
      logger.warn({ error, key }, 'Failed to get cached questions');
      return null;
    }
  }

  /**
   * Cache topics list
   * TTL: 24 hours (topics are relatively static)
   */
  async cacheTopics(topics: any[]): Promise<void> {
    try {
      await this.client.setex(
        'topics:all',
        config.cacheTtlTopics,
        JSON.stringify(topics)
      );
    } catch (error) {
      logger.warn({ error }, 'Failed to cache topics');
    }
  }

  async getCachedTopics(): Promise<any[] | null> {
    try {
      const cached = await this.client.get('topics:all');
      if (!cached) return null;
      const parsed = JSON.parse(cached);
      // Return null for empty arrays (cleared cache)
      return Array.isArray(parsed) && parsed.length > 0 ? parsed : null;
    } catch (error) {
      logger.warn({ error }, 'Failed to get cached topics');
      return null;
    }
  }

  /**
   * Delete cached topics (used after daily processing)
   */
  async deleteCachedTopics(): Promise<void> {
    try {
      await this.client.del('topics:all');
    } catch (error) {
      logger.warn({ error }, 'Failed to delete cached topics');
    }
  }

  // ==================== User Session Operations ====================

  /**
   * Track user's viewed questions to avoid repetition
   */
  async trackViewedQuestion(userId: string, questionId: string): Promise<void> {
    const key = `user:${userId}:viewed`;
    await this.client.sadd(key, questionId);
    await this.client.expire(key, 86400 * 7); // Keep for 7 days
  }

  async getViewedQuestions(userId: string): Promise<string[]> {
    const key = `user:${userId}:viewed`;
    return this.client.smembers(key);
  }

  /**
   * Track user's topic progress for infinite scroll
   */
  async saveTopicProgress(userId: string, topic: string, lastIndex: number): Promise<void> {
    const key = `user:${userId}:progress`;
    await this.client.hset(key, topic, lastIndex.toString());
    await this.client.expire(key, 86400); // 24 hours
  }

  async getTopicProgress(userId: string, topic: string): Promise<number> {
    const key = `user:${userId}:progress`;
    const progress = await this.client.hget(key, topic);
    return progress ? parseInt(progress) : 0;
  }

  // ==================== Analytics Operations ====================

  /**
   * Track topic popularity (for trending topics)
   */
  async incrementTopicPopularity(topic: string): Promise<void> {
    const today = new Date().toISOString().split('T')[0];
    const key = `popular:${today}`;
    await this.client.zincrby(key, 1, topic);
    await this.client.expire(key, 86400 * 7); // Keep 7 days
  }

  async getPopularTopics(limit: number = 10): Promise<string[]> {
    const today = new Date().toISOString().split('T')[0];
    const key = `popular:${today}`;
    const topics = await this.client.zrevrange(key, 0, limit - 1);
    return topics;
  }

  /**
   * Track daily active users
   */
  async trackDailyUser(userId: string): Promise<void> {
    const today = new Date().toISOString().split('T')[0];
    const key = `dau:${today}`;
    await this.client.pfadd(key, userId);
    await this.client.expire(key, 86400 * 30); // Keep 30 days
  }

  async getDailyActiveUsers(): Promise<number> {
    const today = new Date().toISOString().split('T')[0];
    const key = `dau:${today}`;
    return this.client.pfcount(key);
  }

  // ==================== Distributed Lock (for scheduler) ====================

  /**
   * Acquire lock for scheduled tasks (prevents duplicate runs)
   */
  async acquireLock(lockName: string, ttl: number = 3600): Promise<boolean> {
    const key = `lock:${lockName}`;
    const result = await this.client.set(key, '1', 'EX', ttl, 'NX');
    return result === 'OK';
  }

  async releaseLock(lockName: string): Promise<void> {
    const key = `lock:${lockName}`;
    await this.client.del(key);
  }

  async close(): Promise<void> {
    await this.client.quit();
    await this.subscriber.quit();
    logger.info('Redis connection closed');
  }
}
