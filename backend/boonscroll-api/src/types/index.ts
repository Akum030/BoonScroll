// Question types
export interface Question {
  id: string;
  question: string;
  answer: string;
  topic: string;
  subtopic?: string;
  category?: string;
  difficulty?: 'easy' | 'medium' | 'hard';
  tags?: string[];
  sourcePageNumber?: number;
  sourceType?: 'owner-notes' | 'web' | 'ai-generated'; // Track content origin
  generatedAt?: string;
  viewCount?: number;
  relevanceScore?: number;
  topicOrder?: number;    // Deterministic ordering across topics
  questionOrder?: number; // Deterministic ordering within a topic
  imageUrl?: string;
}

// Topic types
export interface Topic {
  name: string;
  questionCount: number;
  subtopics?: Subtopic[];
}

export interface Subtopic {
  name: string;
  questionCount: number;
}

// Topic record tracked in Elasticsearch for processed topics
export interface TopicRecord {
  name: string;
  summary: string;
  processedAt: string;
  questionCount: number;
  topicOrder: number;
}

// Document topic extracted from Google Docs
export interface DocumentTopic {
  name: string;
  summary: string;
}

// Search types
export interface SearchParams {
  topic?: string;
  query?: string;
  size?: number;
  from?: number;
  fuzzyMatch?: boolean;
  category?: string;
  difficulty?: string;
  excludeIds?: string[];
}

export interface SearchResult {
  hits: Question[];
  total: number;
  took: number;
}

// API Request types
export interface GetQuestionsRequest {
  topic: string;
  count?: number;
  userId?: string;
  page?: number;
}

export interface SearchRequest {
  query: string;
  size?: number;
  fuzzy?: boolean;
  category?: string;
  difficulty?: string;
}

// API Response types
export interface QuestionsResponse {
  questions: Question[];
  topic: string;
  totalQuestions: number;
  source: string;
  generatedAt: string;
  hasMore: boolean;
  nextPage?: number;
}

// Feed response for shared feed
export interface FeedTopicsResponse {
  topics: { name: string; questionCount: number; topicOrder: number }[];
  totalTopics: number;
  totalQuestions: number;
}

export interface TopicsResponse {
  topics: Topic[];
  popularTopics: string[];
  totalQuestions: number;
}

export interface HealthResponse {
  status: 'healthy' | 'degraded' | 'unhealthy';
  version: string;
  uptime: number;
  services: {
    elasticsearch: 'up' | 'down';
    redis: 'up' | 'down';
  };
}

// Document processing types (for scheduler)
export interface DocumentPage {
  pageNumber: number;
  content: string;
  topic: string;
}

export interface ProcessedPage {
  pageNumber: number;
  topic: string;
  questionsGenerated: number;
  processedAt: string;
}
