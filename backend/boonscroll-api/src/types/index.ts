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
  generatedAt?: string;
  viewCount?: number;
  relevanceScore?: number;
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

// User tracking types
export interface UserProgress {
  userId: string;
  currentTopic: string;
  questionsViewed: number;
  lastIndex: number;
  viewedQuestionIds: string[];
}
