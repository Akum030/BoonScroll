# BoonScroll — Full Project Overview for Team

> Document written for: **New team member / collaborator handover**
> Last updated: February 2026
> Project author: Imart

---

## Table of Contents

1. [What is this project?](#1-what-is-this-project)
2. [Name History: Zenith → BoonScroll](#2-name-history-zenith--boonscroll)
3. [The FinScroll Hackathon Spinoff](#3-the-finscroll-hackathon-spinoff)
4. [OLD FLOW — How Zenith Used to Work (n8n Agent Node)](#4-old-flow--how-zenith-used-to-work-n8n-agent-node)
   - 4.1 [Old Architecture Diagram](#41-old-architecture-diagram)
   - 4.2 [Old n8n Agent Node — System Prompt](#42-old-n8n-agent-node--system-prompt)
   - 4.3 [Old n8n User Message Prompt](#43-old-n8n-user-message-prompt)
   - 4.4 [Old Request & Response Format](#44-old-request--response-format)
   - 4.5 [What Made the Old Flow Limited](#45-what-made-the-old-flow-limited)
5. [NEW FLOW — How BoonScroll Works Now](#5-new-flow--how-boonscroll-works-now)
   - 5.1 [New Architecture Diagram](#51-new-architecture-diagram)
   - 5.2 [Two n8n Workflows (Current)](#52-two-n8n-workflows-current)
   - 5.3 [Content Generation Flow (Daily @ 4 AM)](#53-content-generation-flow-daily--4-am)
   - 5.4 [User Request Flow (Real-time)](#54-user-request-flow-real-time)
   - 5.5 [Web Fallback Flow (Unknown Topics)](#55-web-fallback-flow-unknown-topics)
6. [Tech Stack](#6-tech-stack)
7. [Project Folder Structure](#7-project-folder-structure)
8. [Android App Details](#8-android-app-details)
9. [Backend API Details](#9-backend-api-details)
10. [n8n Workflow Details (Current)](#10-n8n-workflow-details-current)
11. [Firebase Authentication](#11-firebase-authentication)
12. [Key Configuration Files](#12-key-configuration-files)
13. [How to Run the Project](#13-how-to-run-the-project)
14. [Old Flow vs New Flow — Quick Comparison Table](#14-old-flow-vs-new-flow--quick-comparison-table)

---

## 1. What is this project?

**BoonScroll** is a UPSC exam preparation Android app that gamifies studying. Instead of reading boring PDFs, students scroll through beautifully designed Q&A cards — just like browsing Instagram or TikTok (infinite scroll). The app gives you:

- A list of UPSC topics (Polity, History, Geography, Economy, Science & Tech, etc.)
- You click a topic → get 20–50 swipeable Q&A cards
- You can also search using fuzzy search (even with typos!)
- New questions are automatically generated every night at 4 AM

**Target audience:** UPSC civil services exam aspirants in India.

---

## 2. Name History: Zenith → BoonScroll

The app started with the name **Zenith** and was later rebranded to **BoonScroll**. You can still see the old name in:

- APK file names: `Zenith-v1.0.0-release.apk.idsig`, `Zenith-v5.0-FINAL.apk.idsig`, etc.
- Android package name: `com.upscmaster.app` (kept as-is even after rebrand)
- Some internal Kotlin files still reference `UPSCMaster` as class/variable names

The Android package `com.upscmaster.app` and class `UPSCMasterApp` remain from the old name. The display name of the app is "BoonScroll".

---

## 3. The FinScroll Hackathon Spinoff

During development, there was also a **FinScroll** version created for a **hackathon submission**. FinScroll was a separate fork of the same concept applied to **financial literacy** instead of UPSC — users scroll through financial Q&A cards (stock market basics, SIP, budgeting, insurance, etc.).

- FinScroll package: `com.finscroll.app`
- FinScroll backend: n8n endpoint (no dedicated Fastify API)
- This was a hackathon-only version and **is not the main project**
- The FinScroll prompt file `FINSCROLL_HACKATHON_PROMPT.md` in the repo is the full build specification for that version

The main project is always the **UPSC app (Zenith → BoonScroll)**.

---

## 4. OLD FLOW — How Zenith Used to Work (n8n Agent Node)

This section documents what the project looked like **before the current architecture was built**.

### 4.1 Old Architecture Diagram

```
┌──────────────────┐         ┌──────────────────────────────┐
│   Android App    │─ HTTP ─▶│   n8n Webhook                │
│   (Zenith)       │◀────────│   (Agent Node)               │
└──────────────────┘         │                              │
                              │  1. Receive topic + count    │
                              │  2. Check UPSC notes (Sheet) │
                              │  3. AI generates Q&As        │
                              │  4. Fetch images (Unsplash)  │
                              │  5. Return JSON response     │
                              └──────────────────────────────┘
```

**Key point about the old flow:**
- The Android app called the n8n webhook **directly** every time a user wanted questions
- There was **no dedicated backend API** (no Fastify, no Elasticsearch, no Redis)
- Every user request triggered a **real-time AI call** to generate questions on the spot
- This meant responses were slower (several seconds, not milliseconds)

### 4.2 Old n8n Agent Node — System Prompt

This is the **exact system prompt** that was used in the n8n Agent Node:

```
You are a Code node in an n8n workflow that processes UPSC flashcard requests.
Your job is to receive a topic request, check if it exists in curated UPSC notes,
and return either 3 or 20 high-quality questions with answers and images based on the request type.

## INPUT FORMAT
You will receive webhook data:
{
  "topic": "Indian Constitution", // The topic user wants to study
  "count": 3 // or 20 - number of questions requested
}

**Request Types:**
- `count: 3` → Random mode (quick learning, auto-rotating topics)
- `count: 20` → Search mode (deep dive into specific topic)

## YOUR PROCESSING LOGIC

### Step 1: Check UPSC Notes Database
- Access the curated UPSC notes dataset (your colleague's Google Sheet or database)
- Search for the topic in the dataset
- If found: Extract relevant content for question generation
- If not found: Flag that AI generation is needed

### Step 2: Generate Questions (Based on Count)
**If count = 5 (Random Mode):**
- Generate 5 most fundamental/important questions on the topic
- Focus on core concepts that provide topic overview
- Ensure variety (What/Why/How questions)
- Keep answers crisp for quick learning

**If count = 20 (Search Mode):**
- Generate 20 comprehensive questions covering topic depth
- Include fundamental to advanced concepts
- Cover multiple dimensions of the topic
- Ensure progressive difficulty

**Content Source Priority:**
1. **If topic exists in notes:** Extract from curated content
2. **If notes unavailable:** Use AI model to generate UPSC-relevant questions
3. **Focus:** Commonly asked UPSC exam patterns and educational value

### Step 3: Generate Images for Each Question
**Image Requirements:**
- Relevant to the question context
- Professional, educational quality
- Consistent aspect ratio (16:9 recommended)
- High resolution (minimum 800x450px)

**Image Generation Options:**
- Use AI image generation (DALL-E, Stable Diffusion, etc.)
- Use stock photo APIs (Unsplash, Pexels)
- Use placeholder service with topic-relevant images
- Ensure images are educational and appropriate

### Step 4: Format Questions Properly
**Question Quality Standards:**
- Clear and unambiguous wording
- Exam-style format (What, Why, How, Explain, etc.)
- Appropriate difficulty level for UPSC
- Cover breadth of the topic

**Answer Quality Standards:**
- 2-3 lines maximum (60-100 words)
- Cover key points comprehensively
- Use bullet points if needed for clarity
- Factually accurate and exam-relevant
- Clear, concise language

## OUTPUT FORMAT

Return JSON in this exact structure:

**For 3 Questions (Random Mode):**
{
  "questions": [
    {
      "id": "q1",
      "question": "What are the fundamental rights guaranteed by the Indian Constitution?",
      "answer": "The Constitution guarantees six fundamental rights: Right to Equality, Right to Freedom, Right against Exploitation, Right to Freedom of Religion, Cultural and Educational Rights, and Right to Constitutional Remedies. These rights are justiciable and essential for individual dignity.",
      "imageUrl": "https://images.unsplash.com/photo-1589829545856-d10d557cf95f"
    },
    ...
  ],
  "source": "notes",   // or "ai-generated"
  "topic": "Indian Constitution",
  "totalQuestions": 3,
  "generatedAt": "2024-01-15T10:30:00Z"
}
```

### 4.3 Old n8n User Message Prompt

This was the **user message** (prompt) passed to the AI model inside the agent node:

```
Generate {{$json.count}} high-quality UPSC exam questions on the topic: {{$json.topic}}

Provide detailed answers (2-3 lines each) and relevant educational image URLs for each question.
Return the response in the exact JSON format specified in the system prompt.
```

Here `{{$json.count}}` and `{{$json.topic}}` are **n8n template expressions** — they pull values from the incoming webhook payload dynamically.

### 4.4 Old Request & Response Format

**Request sent to n8n webhook:**
```json
{
  "topic": "Indian Constitution",
  "count": 3
}
```

**Response from n8n:**
```json
{
  "questions": [
    {
      "id": "q1",
      "question": "What are the fundamental rights guaranteed by the Indian Constitution?",
      "answer": "The Constitution guarantees six fundamental rights...",
      "imageUrl": "https://images.unsplash.com/photo-1589829545856-d10d557cf95f"
    },
    {
      "id": "q2",
      "question": "Explain the significance of Directive Principles of State Policy.",
      "answer": "Directive Principles are guidelines for the State...",
      "imageUrl": "https://images.unsplash.com/photo-1524661135-423995f22d0b"
    },
    {
      "id": "q3",
      "question": "What is the basic structure doctrine of the Indian Constitution?",
      "answer": "The Basic Structure Doctrine, established in Kesavananda Bharati case (1973)...",
      "imageUrl": "https://images.unsplash.com/photo-1450101499163-c8848c66ca85"
    }
  ],
  "source": "notes",
  "topic": "Indian Constitution",
  "totalQuestions": 3,
  "generatedAt": "2024-01-15T10:30:00Z"
}
```

**Two modes:**
| count | Mode | Description |
|-------|------|-------------|
| `3` | Random Mode | Quick learning — 3 core questions, auto-rotating topics |
| `20` | Search Mode | Deep dive — 20 questions covering a topic extensively |

### 4.5 What Made the Old Flow Limited

| Problem | Why it was a problem |
|---------|---------------------|
| Real-time AI per request | Every user triggered an AI call → slow (3–5 seconds) |
| No caching | Same topic requested 100 times = 100 AI calls |
| No database | Questions were generated fresh, never stored |
| No search | No fuzzy search, no typo tolerance |
| Doesn't scale | 1000 concurrent users = 1000 simultaneous AI calls → expensive & slow |
| No image storage | imageUrl from Unsplash could break / expire |
| Single n8n point | One webhook doing everything — no separation of concerns |

---

## 5. NEW FLOW — How BoonScroll Works Now

The new architecture is a production-grade system designed to handle millions of users with sub-100ms responses.

### 5.1 New Architecture Diagram

```
┌─────────────────────────────────────────────────────────────────────────────┐
│                              BoonScroll System                               │
│                                                                              │
│  📱 Android App (BoonScroll)                                                │
│      │                                                                       │
│      │  HTTP Retrofit calls                                                  │
│      ▼                                                                       │
│  🌐 Fastify API (Node.js/TypeScript — Port 3000)                            │
│      │                                                                       │
│      ├── GET /api/v1/feed/topics        ← Topic list                        │
│      ├── GET /api/v1/feed/:topic        ← Paginated Q&A cards               │
│      ├── GET /api/v1/search?q=          ← Fuzzy search                      │
│      └── POST /api/v1/questions/:id/view ← Analytics                       │
│           │                                                                  │
│           ▼                                                                  │
│  💾 Redis Cache  ──────────────  📊 Elasticsearch                           │
│   (90% hit rate)                  (Question database)                       │
│   Sub-10ms                        Sub-100ms fuzzy search                    │
│                                          │                                  │
│                         0 results found? │                                  │
│                                          ▼                                  │
│  ─────────────── CONTENT LAYER ──────────────────────────────────           │
│                                                                              │
│  📅 Daily Scheduler (4 AM IST)          🔄 n8n Web Fallback                 │
│      │                                   (On-demand, real-time)             │
│      ▼                                         │                            │
│  🤖 n8n QnA Ingestor Workflow           🤖 n8n Fallback Workflow            │
│   (boonscroll-qna-ingestor)             (boonscroll-web-fallback)           │
│      │                                         │                            │
│      ▼                                         ▼                            │
│  🧠 OpenRouter / Gemini 2.0 Flash      🧠 OpenRouter / Gemini 2.0 Flash    │
│      │                                         │                            │
│      ▼                                         ▼                            │
│  📄 Google Docs (UPSC Notes)           sourceType: "web"                   │
│   sourceType: "owner-notes"                                                 │
│      │                                                                       │
│      ▼                                                                       │
│  📊 Indexed to Elasticsearch                                                │
│                                                                              │
│  🔐 Firebase Authentication (Google Sign-In + Guest mode)                  │
│                                                                              │
└─────────────────────────────────────────────────────────────────────────────┘
```

### 5.2 Two n8n Workflows (Current)

The new system uses **two separate n8n workflows**, each with a specific job:

| Workflow | File | Webhook URL | When triggered | AI Model | Output |
|----------|------|-------------|----------------|----------|--------|
| **QnA Ingestor** | `boonscroll-qna-ingestor.json` | `/webhook/boonscroll-ingest` | Daily @ 4 AM by scheduler | Gemini 2.0 Flash | 50 Q&As per topic → stored in Elasticsearch |
| **Web Fallback** | `boonscroll-web-fallback.json` | `/webhook/boonscroll-fallback` | Real-time (search for unknown topic) | Gemini 2.0 Flash | 10 Q&As on-demand → returned directly |

**n8n production instance:** `https://n8n.backend.lehana.in`

### 5.3 Content Generation Flow (Daily @ 4 AM)

This is the **offline/background pipeline** that fills the question database:

```
Step 1: Scheduler triggers at 4:00 AM IST (node-cron)
    │
Step 2: Acquire distributed lock (prevent duplicate runs)
    │
Step 3: Fetch topics from Google Docs
    │  (Service Account access — raw document never exposed)
    │
Step 4: For each NEW topic (not yet processed):
    │
    ├── Send POST to n8n webhook:
    │   URL: https://n8n.backend.lehana.in/webhook/boonscroll-ingest
    │   Body: { "topic": "Indian Polity", "summary": "...", "count": 50 }
    │
    ├── n8n calls OpenRouter → Gemini 2.0 Flash
    │   Generates 50 UPSC Q&A pairs
    │   Each Q&A has: question, answer, difficulty, subtopic, tags
    │
    └── Response indexed into Elasticsearch (boonscroll_questions index)
        sourceType: "owner-notes"
        Redis cache cleared for that topic

Step 5: Log results
    topicsProcessed: 3
    questionsGenerated: 150   (3 × 50)
```

### 5.4 User Request Flow (Real-time)

This is what happens when a **user opens the app and scrolls through cards**:

```
User opens app
    │
    ▼
Android App calls GET /api/v1/feed/topics
    │
    ▼
Fastify API → Redis: is topic list cached?
    │
    ├── YES → return cached list (< 10ms)
    └── NO  → query Elasticsearch → cache result → return
    │
User taps "Indian Polity"
    │
    ▼
Android App calls GET /api/v1/feed/Polity?page=0&size=20
    │
    ▼
Fastify API → Redis: are these questions cached?
    │
    ├── YES → return 20 questions (< 10ms)
    └── NO  → Elasticsearch query → cache result → return (< 100ms)
    │
User scrolls → app pre-fetches page=1, page=2...
    │
    ▼
Infinite scroll experience!
```

### 5.5 Web Fallback Flow (Unknown Topics)

When a user searches for a topic **not in the database**, BoonScroll doesn't just show "not found". Instead:

```
User searches: "quantum computing" (not in database)
    │
    ▼
GET /api/v1/search?q=quantum+computing
    │
    ▼
Elasticsearch: 0 results
    │
    ▼
Fastify API calls n8n Fallback Webhook:
POST https://n8n.backend.lehana.in/webhook/boonscroll-fallback
Body: { "query": "quantum computing" }
    │
    ▼
n8n calls OpenRouter → Gemini 2.0 Flash
Generates 10 Q&As + a topic overview paragraph
    │
    ▼
Response returned with sourceType: "web"
    │
    ▼
Android App shows questions with "AI Generated" badge
    (different visual treatment — user knows it's live generated)
```

---

## 6. Tech Stack

### Android App

| Component | Technology |
|-----------|------------|
| Language | Kotlin |
| UI Framework | Jetpack Compose |
| Architecture | MVVM |
| Dependency Injection | Hilt (Dagger) |
| HTTP Client | Retrofit + OkHttp |
| JSON Parsing | Gson |
| Image Loading | Coil |
| Authentication | Firebase Auth (Google Sign-In) |
| Minimum SDK | 26 (Android 8.0) |

### Backend

| Component | Technology |
|-----------|------------|
| API Framework | Fastify (Node.js / TypeScript) |
| Search Engine | Elasticsearch 8.11 |
| Cache | Redis 7 |
| AI Orchestration | n8n (self-hosted) |
| AI Model | OpenRouter → Google Gemini 2.0 Flash |
| Content Source | Google Docs (Service Account) |
| Scheduler | node-cron |
| Infrastructure | Docker Compose |

---

## 7. Project Folder Structure

```
BoonScroll/
│
├── app/                          ← Android app source
│   └── src/main/java/com/upscmaster/app/
│       ├── MainActivity.kt
│       ├── UPSCMasterApp.kt
│       ├── data/
│       │   ├── api/BoonScrollApiService.kt   ← Retrofit API interface
│       │   ├── model/                        ← Data models (Question, etc.)
│       │   └── repository/QuestionRepository.kt
│       ├── di/
│       │   └── NetworkModule.kt              ← API base URL config (CHANGE THIS!)
│       └── ui/
│           ├── auth/                         ← Login / Google Sign-In screens
│           └── components/                   ← Reusable Compose components
│
├── backend/
│   └── boonscroll-api/           ← Node.js backend
│       ├── src/
│       │   ├── server.ts                     ← Fastify server entry point
│       │   ├── routes/                       ← API route handlers
│       │   ├── services/                     ← Elasticsearch + Redis services
│       │   ├── scheduler/dailyProcessor.ts   ← 4 AM cron job
│       │   └── config/                       ← App configuration
│       ├── n8n-workflows/
│       │   ├── boonscroll-qna-ingestor.json  ← Daily Q&A generation workflow
│       │   └── boonscroll-web-fallback.json  ← On-demand fallback workflow
│       ├── docker-compose.yml                ← Elasticsearch + Redis + n8n
│       ├── package.json
│       └── .env                              ← Environment variables (not committed)
│
├── docs/
│   ├── BOONSCROLL_ARCHITECTURE.md
│   ├── COMPLETE_FLOW.md
│   ├── N8N_SETUP_GUIDE.md
│   ├── ANDROID_APP_SETUP.md
│   └── QUICK_START.md
│
├── start-dev.ps1                 ← Start everything with one command
├── test-e2e.ps1                  ← End-to-end test script
└── deploy-to-device.ps1          ← Deploy APK to phone
```

---

## 8. Android App Details

### Package & Class Names

- **Package ID:** `com.upscmaster.app` (legacy from "Zenith" era)
- **Main Activity:** `com.upscmaster.app.MainActivity`
- **Display Name:** "BoonScroll"

### Key Screens

1. **Splash Screen** — BoonScroll logo, checks auth state
2. **Login Screen** — Google Sign-In button + Guest mode option
3. **Topic List Screen** — All UPSC topics listed (Polity, History, etc.)
4. **Question Feed Screen** — Infinite scroll through Q&A cards for a topic
5. **Search Screen** — Fuzzy search across all questions with autocomplete

### Important Setting: API Base URL

In [app/src/main/java/com/upscmaster/app/di/NetworkModule.kt](app/src/main/java/com/upscmaster/app/di/NetworkModule.kt), you need to set the correct IP:

```kotlin
// When testing on Android emulator (emulator calls localhost as 10.0.2.2)
private const val BOONSCROLL_BASE_URL = "http://10.0.2.2:3000/"

// When testing on a physical device (use your PC's LAN IP)
private const val BOONSCROLL_BASE_URL = "http://192.168.X.X:3000/"
```

### API Endpoints the App Calls

| Endpoint | Method | Purpose |
|----------|--------|---------|
| `/api/v1/feed/topics` | GET | Get all topics in order |
| `/api/v1/feed/:topic?page=0&size=20` | GET | Paginated questions for a topic |
| `/api/v1/search?q=constitution` | GET | Fuzzy search across all questions |
| `/api/v1/search/suggest?q=con` | GET | Autocomplete suggestions |
| `/api/v1/questions/:id/view` | POST | Track views (analytics) |
| `/api/v1/health` | GET | Backend health check |

### Source Type Badges

The `sourceType` field in question data controls how a card is displayed:

| sourceType | Meaning | Visual |
|-----------|---------|--------|
| `owner-notes` | Generated from your UPSC Google Docs + AI | Normal card |
| `web` | AI-generated on-demand (unknown topic) | "AI Generated" badge shown |

---

## 9. Backend API Details

### How to Start the API

```powershell
cd backend/boonscroll-api

# Start Elasticsearch + Redis + n8n via Docker
docker compose up -d

# Install Node.js dependencies
npm install

# Start Fastify API (dev mode with auto-reload)
npm run dev
```

API runs at `http://localhost:3000`
Swagger docs at `http://localhost:3000/docs`

### Environment Variables (`.env` file)

```env
# n8n production instance
N8N_WEBHOOK_URL=https://n8n.backend.lehana.in/webhook/boonscroll-ingest
N8N_FALLBACK_WEBHOOK_URL=https://n8n.backend.lehana.in/webhook/boonscroll-fallback

# Infrastructure
ELASTICSEARCH_URL=http://localhost:9200
REDIS_URL=redis://localhost:6379
PORT=3000

# Daily scheduler time (cron format)
SCHEDULER_CRON_TIME=0 4 * * *

# Google Docs (optional — for UPSC notes integration)
GOOGLE_SERVICE_ACCOUNT_EMAIL=your-sa@project.iam.gserviceaccount.com
GOOGLE_PRIVATE_KEY="-----BEGIN PRIVATE KEY-----\n...\n"
GOOGLE_DOC_ID=your_document_id
```

### Elasticsearch Indices

| Index | Purpose |
|-------|---------|
| `boonscroll_questions` | All Q&A pairs (main data) |
| `boonscroll_content` | Processed page tracking (to avoid duplicate generation) |
| `boonscroll_topics` | Topic metadata |

**UPSC-specific features in Elasticsearch:**
- Synonym expansion: `FR` → `Fundamental Rights`, `DPSP` → `Directive Principles`
- Edge n-gram: partial word matching (type "con" → matches "constitution")
- Relevance scoring: more relevant results ranked higher

### Redis Cache Strategy

| Data | Cache Duration | Notes |
|------|---------------|-------|
| Topic list | Long TTL | Invalidated only when new topics added |
| Questions per topic | Short TTL | Invalidated after daily generation |
| Search results | Short TTL | Common queries cached |
| Rate limiting | Per minute | 1000 requests/min per IP |

---

## 10. n8n Workflow Details (Current)

### Production n8n Instance

- **URL:** `https://n8n.backend.lehana.in`
- **Ingestor Webhook:** `https://n8n.backend.lehana.in/webhook/boonscroll-ingest`
- **Fallback Webhook:** `https://n8n.backend.lehana.in/webhook/boonscroll-fallback`

### Workflow 1: QnA Ingestor (Daily)

**Node chain:**
```
[Webhook POST /boonscroll-ingest]
        ↓
[Prepare Input — extract topic, summary, count]
        ↓
[HTTP Request → OpenRouter API]
  POST https://openrouter.ai/api/v1/chat/completions
  Model: google/gemini-2.0-flash-001
  Generates 50 UPSC Q&As
        ↓
[Code Node — Parse & Validate JSON response]
        ↓
[IF node — is QnA count > 0?]
     ↓ Yes          ↓ No
[Respond Success]  [Respond Error]
```

**Request format (from scheduler → n8n):**
```json
{
  "topic": "Indian Polity",
  "summary": "The Indian Constitution is the supreme law of India...",
  "count": 50
}
```

**Response format (n8n → scheduler → Elasticsearch):**
```json
[
  {
    "question": "What is the 42nd Amendment called?",
    "answer": "The 42nd Amendment (1976) is called the 'Mini Constitution'...",
    "difficulty": "medium",
    "subtopic": "Constitutional Amendments",
    "tags": ["amendment", "42nd", "mini constitution"]
  },
  ...
]
```

### Workflow 2: Web Fallback (On-demand)

**Node chain:**
```
[Webhook POST /boonscroll-fallback]
        ↓
[Extract query from body]
        ↓
[HTTP Request → OpenRouter API]
  Generates 10 Q&As + overview text
        ↓
[Code Node — Parse JSON, add sourceType: "web"]
        ↓
[Respond with questions + overview]
```

**Request format:**
```json
{
  "query": "quantum computing"
}
```

**Response format:**
```json
{
  "questions": [
    {
      "question": "What is quantum computing?",
      "answer": "Quantum computing uses quantum bits (qubits)...",
      "difficulty": "medium",
      "subtopic": "Science & Technology",
      "tags": ["quantum", "computing"],
      "sourceType": "web"
    }
  ],
  "overview": "Quantum computing is an emerging technology...",
  "sourceType": "web",
  "count": 10
}
```

### Importing Workflows into n8n

1. Login to `https://n8n.backend.lehana.in`
2. Go to Workflows → Import from File
3. Import `backend/boonscroll-api/n8n-workflows/boonscroll-qna-ingestor.json`
4. Import `backend/boonscroll-api/n8n-workflows/boonscroll-web-fallback.json`
5. Set up OpenRouter credentials (HTTP Header Auth → `Authorization: Bearer sk-or-v1-YOUR_KEY`)
6. Toggle both workflows to **Active**

---

## 11. Firebase Authentication

Firebase Auth was added to BoonScroll for user identification and session management.

**Supported sign-in methods:**
- Google Sign-In (primary)
- Guest mode (no account required — limited features)

**Session behavior:**
- Sessions persist for 30+ days using `SharedPreferences` + Firebase Auth state
- On app launch: checks local session → refreshes if valid → shows main app
- No need to re-login after phone restart or extended inactivity

**Firebase setup requirements:**
- `app/google-services.json` — downloaded from Firebase Console (already in repo)
- SHA-1 and SHA-256 fingerprints registered in Firebase Console (both debug and release)
- Google Sign-In enabled in Firebase Authentication settings

**Configuration file reference:**
- Setup guide: [GOOGLE_AUTHENTICATION_FIREBASE_GUIDE.md](GOOGLE_AUTHENTICATION_FIREBASE_GUIDE.md)
- Session management guide: [SESSION_MANAGEMENT_GUIDE.md](SESSION_MANAGEMENT_GUIDE.md)

---

## 12. Key Configuration Files

| File | Purpose | Who changes it |
|------|---------|----------------|
| `app/src/main/java/com/upscmaster/app/di/NetworkModule.kt` | API base URL for Android | Developer (change IP for local testing) |
| `backend/boonscroll-api/.env` | Backend env vars (n8n URL, Elasticsearch, Redis) | Developer / DevOps |
| `backend/boonscroll-api/docker-compose.yml` | Elasticsearch + Redis + local n8n containers | Developer / DevOps |
| `app/google-services.json` | Firebase project config | Developer (generated from Firebase Console) |
| `backend/boonscroll-api/n8n-workflows/*.json` | n8n workflow definitions | Developer (import into n8n UI) |
| `backend/boonscroll-api/src/scheduler/dailyProcessor.ts` | Daily question generation logic | Backend developer |

---

## 13. How to Run the Project

### One-Command Start (Windows)

```powershell
.\start-dev.ps1
```

This script starts Elasticsearch, Redis, and the Fastify API automatically.

### Step-by-Step Manual Setup

**Step 1: Start infrastructure (Docker)**
```powershell
cd backend/boonscroll-api
docker compose up -d
# Wait ~30 seconds for Elasticsearch to become healthy
```

**Step 2: Start backend API**
```powershell
cd backend/boonscroll-api
npm install
npm run dev
# API running at http://localhost:3000
```

**Step 3: Load initial questions**
```powershell
npm run scheduler -- --run-now
# This generates ~150-250 questions via n8n + Gemini
# Takes 3-5 minutes
```

**Step 4: Verify everything is working**
```powershell
# Check API health
curl http://localhost:3000/api/v1/health

# Check question count in Elasticsearch
curl http://localhost:9200/boonscroll_questions/_count

# Check topics
curl http://localhost:3000/api/v1/feed/topics
```

**Step 5: Run Android app**
1. Open Android Studio
2. Open the BoonScroll project
3. Update the IP in `NetworkModule.kt` if on a physical device
4. Click Run (Shift+F10) or `.\gradlew installDebug`

**Step 6: Run end-to-end tests**
```powershell
.\test-e2e.ps1
```

---

## 14. Old Flow vs New Flow — Quick Comparison Table

| Aspect | Old Flow (Zenith) | New Flow (BoonScroll) |
|--------|-------------------|----------------------|
| **App name** | Zenith | BoonScroll |
| **AI Node type** | n8n Agent Node (single) | n8n HTTP Request (two workflows) |
| **AI Model** | GPT-4o / system prompt agent | OpenRouter → Gemini 2.0 Flash |
| **When AI runs** | On every user request (real-time) | Daily @ 4 AM (pre-computed) |
| **Response time** | ~3–10 seconds (AI generation) | < 100ms (Elasticsearch lookup) |
| **Backend** | Just n8n webhook | Fastify API + Elasticsearch + Redis |
| **Question storage** | None (generated fresh each time) | Elasticsearch (persisted) |
| **Caching** | None | Redis (90% hit rate) |
| **Search** | None | Fuzzy search with typo tolerance |
| **Number of questions** | 3 (random) or 20 (search) per call | 50 per topic, pre-stored |
| **Images** | Unsplash URLs included in response | Not included in current API |
| **Source tracking** | `source: "notes"` or `"ai-generated"` | `sourceType: "owner-notes"` or `"web"` |
| **Unknown topics** | AI generates on the spot | Web Fallback workflow (10 Q&As) |
| **Content source** | UPSC notes (Google Sheet check) | Google Docs (via Service Account) |
| **Authentication** | None | Firebase (Google Sign-In + Guest) |
| **Scalability** | NOT scalable (real-time AI per user) | Scales to 1M+ users |
| **n8n workflows** | 1 (Agent Node) | 2 (Ingestor + Fallback) |
| **Request modes** | count: 3 (random) / count: 20 (deep) | topic feed (paged) + search |

---

## Summary for New Team Member

The project started as **Zenith** — a simple UPSC app where every user request triggered an AI call through a single n8n agent node. Each request sent a topic + count to n8n, which had a detailed system prompt instructing it to pull from UPSC notes and return 3 or 20 Q&As with Unsplash image URLs. This was functional but slow and unscalable.

It evolved into **BoonScroll** — a full production system. AI now runs only once per topic per day (at 4 AM), generating 50 questions that get stored in Elasticsearch. When users open the app, they get answers from the database in under 100ms. Two n8n workflows handle the AI: one for daily bulk generation (50 Q&As via Gemini 2.0 Flash) and one for real-time fallback when someone searches an unknown topic. Redis caches everything for speed. Firebase handles authentication. The Android app's package ID is still `com.upscmaster.app` from the old Zenith days.

If you're working on this project:
- **Backend changes** → `backend/boonscroll-api/src/`
- **Android changes** → `app/src/main/java/com/upscmaster/app/`
- **n8n workflow changes** → Edit in n8n UI at `https://n8n.backend.lehana.in`, then export and update the JSON files in `backend/boonscroll-api/n8n-workflows/`
- **API URL on device** → Change `NetworkModule.kt` to your PC's LAN IP
- **Add a new topic** → Add it to the Google Doc; the scheduler will pick it up the next 4 AM run (or run `npm run scheduler -- --run-now` manually)
