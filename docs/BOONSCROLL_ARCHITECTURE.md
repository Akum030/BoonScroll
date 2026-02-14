# BoonScroll Architecture

## Overview

BoonScroll is a high-performance UPSC exam preparation app designed to handle **millions of concurrent users** with sub-100ms response times. The app uses a pre-computed question bank stored in Elasticsearch, eliminating real-time AI processing for each user request.

## System Architecture

```
┌─────────────────────────────────────────────────────────────────────────────┐
│                              BoonScroll System                               │
├─────────────────────────────────────────────────────────────────────────────┤
│                                                                              │
│  ┌──────────────┐     ┌──────────────┐     ┌──────────────┐                │
│  │   Android    │────▶│   Fastify    │────▶│ Elasticsearch│                │
│  │     App      │◀────│     API      │◀────│   Cluster    │                │
│  └──────────────┘     └──────────────┘     └──────────────┘                │
│         │                    │                    ▲                         │
│         │                    │                    │                         │
│         ▼                    ▼                    │                         │
│  ┌──────────────┐     ┌──────────────┐     ┌─────┴────────┐                │
│  │  Firebase    │     │    Redis     │     │    Daily     │                │
│  │    Auth      │     │    Cache     │     │  Scheduler   │                │
│  └──────────────┘     └──────────────┘     └──────────────┘                │
│                                                   │                         │
│                                                   ▼                         │
│                                            ┌──────────────┐                │
│                                            │   OpenAI /   │                │
│                                            │   n8n Flow   │                │
│                                            └──────────────┘                │
│                                                   │                         │
│                                                   ▼                         │
│                                            ┌──────────────┐                │
│                                            │ Google Docs  │                │
│                                            │  (Secure)    │                │
│                                            └──────────────┘                │
│                                                                              │
└─────────────────────────────────────────────────────────────────────────────┘
```

## Key Components

### 1. Android App (BoonScroll)
- **Framework**: Kotlin + Jetpack Compose
- **Architecture**: MVVM with Hilt DI
- **Features**:
  - Infinite scroll experience
  - Fuzzy search with autocomplete
  - Offline caching
  - Firebase Authentication

### 2. Fastify API Server
- **Location**: `backend/boonscroll-api/`
- **Port**: 3000
- **Key Endpoints**:
  - `GET /api/v1/questions/:topic` - Paginated questions
  - `GET /api/v1/search?q=` - Fuzzy search
  - `GET /api/v1/topics` - All topics
  - `POST /webhook/lets_upsc` - Legacy compatibility

### 3. Elasticsearch
- **Indices**:
  - `boonscroll_questions` - All Q&A pairs
  - `boonscroll_content` - Processed page tracking
- **Features**:
  - UPSC-specific synonyms (FR → Fundamental Rights)
  - Edge n-gram for partial matching
  - Relevance scoring

### 4. Redis Cache
- **Use Cases**:
  - Question caching (90% hit rate expected)
  - Rate limiting (1000 req/min/IP)
  - User session tracking
  - Topic popularity analytics

### 5. Daily Scheduler
- **Schedule**: 4:00 AM IST daily
- **Process**:
  1. Fetch random unprocessed pages from Google Docs
  2. Process through OpenAI/n8n for Q&A generation
  3. Index to Elasticsearch
  4. Update content tracking

## Data Flow

### User Search Flow (Real-time)
```
User Search → API → Redis Cache Check
                        │
               ┌────────┴────────┐
               │ Cache Hit?      │
               │                 │
           Yes │             No  │
               ▼                 ▼
        Return Cached    Elasticsearch Query
                                │
                                ▼
                         Cache Result
                                │
                                ▼
                          Return Data
```

### Content Generation Flow (Daily)
```
4:00 AM Cron → Acquire Lock → Fetch Google Doc
                                    │
                                    ▼
                            Select Random Pages
                                    │
                                    ▼
                            Process with AI
                                    │
                                    ▼
                            Index to Elasticsearch
                                    │
                                    ▼
                            Clear Topic Cache
```

## Scaling Strategy

### Current Capacity
- ~10,000 concurrent users
- ~100ms average response time

### To Handle 1M+ Users:
1. **Elasticsearch**: 5 shards, 1 replica (horizontal scaling ready)
2. **Redis**: Cluster mode with 10k IP cache
3. **API**: Stateless, horizontal scaling with load balancer
4. **CDN**: Cache static assets and common queries

## Security

### Document Protection
- Original UPSC notes stored in Google Docs (Service Account access only)
- Document content processed and converted to Q&A
- Raw document never exposed via API
- Content truncated in Elasticsearch (reference only)

### API Security
- Rate limiting (1000 req/min)
- CORS enabled for mobile app
- Helmet security headers
- Input validation with Zod

## Folder Structure

```
uc_flash/
├── app/                          # Android App
│   └── src/main/
│       ├── java/com/upscmaster/app/
│       │   ├── data/
│       │   │   ├── api/         # API interfaces
│       │   │   ├── model/       # Data models
│       │   │   ├── repository/  # Data repositories
│       │   │   └── local/       # Local storage
│       │   ├── di/              # Dependency injection
│       │   ├── ui/
│       │   │   ├── components/  # Reusable UI
│       │   │   ├── screens/     # App screens
│       │   │   ├── viewmodel/   # ViewModels
│       │   │   └── theme/       # App theme
│       │   └── util/            # Utilities
│       └── res/                 # Android resources
│
├── backend/
│   └── boonscroll-api/          # Node.js API
│       ├── src/
│       │   ├── config/          # Configuration
│       │   ├── routes/          # API routes
│       │   ├── services/        # Business logic
│       │   ├── scheduler/       # Daily processor
│       │   ├── types/           # TypeScript types
│       │   └── utils/           # Utilities
│       ├── package.json
│       └── tsconfig.json
│
└── docs/                        # Documentation
```

## Environment Setup

### Backend
```bash
cd backend/boonscroll-api
npm install
cp .env.example .env
# Edit .env with your credentials
npm run dev
```

### Android
1. Open project in Android Studio
2. Sync Gradle
3. Update `NetworkModule.kt` with your API URL
4. Build and run

## API Rate Limits

| Endpoint | Limit | Window |
|----------|-------|--------|
| All endpoints | 1000 requests | 60 seconds |
| Search | 100 requests | 60 seconds |
| Suggestions | 500 requests | 60 seconds |

## Monitoring

- **Health Check**: `GET /api/v1/health`
- **Stats**: `GET /api/v1/stats`
- **Logs**: Pino JSON logging

## Future Enhancements

1. **Push Notifications** - Daily quiz reminders
2. **Offline Mode** - Download topics for offline use
3. **Progress Tracking** - Track studied topics
4. **Leaderboard** - Gamification
5. **AI Chatbot** - Ask doubts (cached responses)
