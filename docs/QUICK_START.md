# 🚀 BoonScroll Quick Start Guide

Get BoonScroll running in 15 minutes!

## Step 1: Backend Setup (5 minutes)

### Option A: Quick Docker Setup
```bash
cd backend/boonscroll-api

# Copy environment file
cp .env.example .env

# Edit .env (set your OpenAI key)
# OPENAI_API_KEY=your_key_here

# Start all services
docker-compose up -d
```

### Option B: Manual Setup
```bash
# Start Elasticsearch
docker run -d --name elasticsearch \
  -p 9200:9200 \
  -e "discovery.type=single-node" \
  -e "xpack.security.enabled=false" \
  docker.elastic.co/elasticsearch/elasticsearch:8.11.0

# Start Redis
docker run -d --name redis -p 6379:6379 redis:7-alpine

# Start API
cd backend/boonscroll-api
npm install
npm run dev
```

## Step 2: Seed Initial Content (3 minutes)

The app needs questions in Elasticsearch. Run the scheduler manually:

```bash
cd backend/boonscroll-api
npm run scheduler -- --run-now
```

This will:
1. Fetch sample UPSC content
2. Generate 250 questions (5 pages × 50 questions)
3. Index to Elasticsearch

## Step 3: Test API (1 minute)

```bash
# Health check
curl http://localhost:3000/api/v1/health

# Get questions
curl http://localhost:3000/api/v1/questions/polity

# Search
curl "http://localhost:3000/api/v1/search?q=constitution"
```

## Step 4: Android App (5 minutes)

1. Open Android Studio
2. Open the `uc_flash` project
3. Wait for Gradle sync
4. Update API URL in `NetworkModule.kt`:
   ```kotlin
   private const val BOONSCROLL_BASE_URL = "http://10.0.2.2:3000/"  // For emulator
   // OR
   private const val BOONSCROLL_BASE_URL = "http://YOUR_IP:3000/"   // For device
   ```
5. Run on emulator/device

## Step 5: Configure Google Docs (Optional)

To use your actual UPSC document:

1. Create a Google Cloud project
2. Enable Google Docs API
3. Create a Service Account
4. Share your document with the service account email
5. Update `.env`:
   ```
   GOOGLE_SERVICE_ACCOUNT_EMAIL=your-sa@project.iam.gserviceaccount.com
   GOOGLE_PRIVATE_KEY="-----BEGIN PRIVATE KEY-----\n...\n-----END PRIVATE KEY-----"
   GOOGLE_DOC_ID=your_document_id
   ```

## 🎉 You're Done!

The app should now:
- ✅ Show questions from Elasticsearch
- ✅ Support fuzzy search
- ✅ Have infinite scroll
- ✅ Load in <100ms

## Troubleshooting

### API returns empty questions
```bash
# Check if Elasticsearch has data
curl "http://localhost:9200/boonscroll_questions/_count"

# If count is 0, run the scheduler
npm run scheduler -- --run-now
```

### Android can't connect
- For emulator: Use `10.0.2.2` instead of `localhost`
- For device: Use your computer's IP and ensure same WiFi

### Slow responses
```bash
# Check Elasticsearch health
curl http://localhost:9200/_cluster/health

# Check Redis
redis-cli ping
```

## Next Steps

1. **Production**: See [Deployment Guide](DEPLOYMENT_GUIDE.md)
2. **Architecture**: See [Architecture Docs](BOONSCROLL_ARCHITECTURE.md)
3. **Customize**: Add your own document content
4. **Scale**: Deploy to cloud with auto-scaling
