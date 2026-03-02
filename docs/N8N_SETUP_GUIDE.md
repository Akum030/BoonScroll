# 🤖 n8n Workflow Setup Guide

## Overview

BoonScroll uses **two n8n workflows** for AI-powered content:

| Workflow | Purpose | Trigger |
|----------|---------|--------|
| **QnA Ingestor** | Generate 50 Q&A from topic + summary | Daily @ 3 AM via backend scheduler |
| **Web Fallback** | Generate 10 Q&A on-demand for unknown topics | Real-time via search API |

Both use **OpenRouter** (Gemini 2.0 Flash) for AI generation.

## Production n8n Instance

**URL:** https://n8n.backend.lehana.in
**Ingestor Webhook:** `https://n8n.backend.lehana.in/webhook/boonscroll-ingest`
**Fallback Webhook:** `https://n8n.backend.lehana.in/webhook/boonscroll-fallback`

## Setup Steps

### 1. Access n8n Dashboard

Open https://n8n.backend.lehana.in in your browser.

### 2. Configure OpenRouter Credentials

1. Click "Credentials" in the sidebar
2. Click "Add Credential"
3. Search for "Header Auth" (HTTP Header Authentication)
4. Set:
   - **Name**: `OpenRouter API Key`
   - **Header Name**: `Authorization`
   - **Header Value**: `Bearer sk-or-v1-YOUR_OPENROUTER_KEY`
5. Click "Save"
6. **Note the credential ID** (visible in URL: `/credentials/XXXX`)

### 3. Import Workflows

**Option A: Via n8n UI**
1. Click "Workflows" → "Import from File"
2. Import `backend/boonscroll-api/n8n-workflows/boonscroll-qna-ingestor.json`
3. Import `backend/boonscroll-api/n8n-workflows/boonscroll-web-fallback.json`

**Option B: Via Docker CLI (Production)**
```bash
# Copy workflow files to container and import
for f in boonscroll-qna-ingestor.json boonscroll-web-fallback.json; do
  docker exec -i root-n8n-1 tee /tmp/$f < backend/boonscroll-api/n8n-workflows/$f > /dev/null
  docker exec root-n8n-1 n8n import:workflow --input=/tmp/$f
done
```

### 4. Replace Credential IDs

In both imported workflows, update the OpenRouter HTTP Request nodes:
1. Open each workflow
2. Click on the OpenRouter HTTP Request node
3. Under "Authentication" → "Credential", select your `OpenRouter API Key`
4. Save the workflow

> **Note:** In the JSON files, search for `REPLACE_WITH_OPENROUTER_CREDENTIAL_ID` and replace with your actual credential ID before importing.

### 5. Activate Both Workflows

1. Open each workflow in the editor
2. Toggle the switch at the top to "Active"
3. Both workflows are now live

## Workflow 1: QnA Ingestor

### Architecture

```
[1] Webhook POST             [2] Prepare Input        [3] OpenRouter HTTP Request
/boonscroll-ingest    →     Extract topic,     →    POST openrouter.ai/chat/completions
{ topic, summary,           summary, count           Model: google/gemini-2.0-flash-001
  count: 50 }                                        Generates 50 UPSC Q&A
        │
        ▼
[4] Parse & Validate QnA     [5] If QnA Valid?        [6/5A] Respond
(Code node: JSON parse) →   count > 0?         →    Success or Error JSON
```

### Request Format
```json
{
  "topic": "Indian Polity",
  "summary": "The Indian Constitution is the supreme law...",
  "count": 50
}
```

### Response Format
```json
[
  {
    "question": "What is the supreme law of India?",
    "answer": "The Indian Constitution is the supreme law...",
    "difficulty": "easy",
    "subtopic": "Constitutional Framework",
    "tags": ["constitution", "supreme law"]
  }
]
```

## Workflow 2: Web Fallback

### Architecture

```
[1] Webhook POST             [2] Extract Query        [3] OpenRouter HTTP Request
/boonscroll-fallback  →     Get query string   →    POST openrouter.ai/chat/completions
{ query: "quantum           from body                Model: google/gemini-2.0-flash-001
  computing" }                                       Generates 10 UPSC Q&A + overview
        │
        ▼
[4] Parse Fallback           [5] Respond
(Code: parse JSON,    →    Return questions + overview
 add sourceType: web)       sourceType: "web"
```

### Request Format
```json
{
  "query": "quantum computing"
}
```

### Response Format
```json
{
  "questions": [
    {
      "question": "What is quantum computing?",
      "answer": "Quantum computing uses qubits...",
      "difficulty": "medium",
      "subtopic": "Science & Technology",
      "tags": ["quantum", "computing"],
      "sourceType": "web"
    }
  ],
  "overview": "Quantum computing is a type of computation...",
  "sourceType": "web",
  "count": 10
}
```

## Testing
  }'
```

## Testing

### Test QnA Ingestor

```bash
curl -X POST https://n8n.backend.lehana.in/webhook/boonscroll-ingest \
  -H "Content-Type: application/json" \
  -d '{
    "topic": "Indian Polity",
    "summary": "The Indian Constitution is the supreme law of India.",
    "count": 5
  }'

## Troubleshooting

### Issue: Webhook returns 404

**Solution:**
- Verify the workflow is activated (toggle in top-right)
- Check the webhook path is exactly: `boonscroll-ingest` or `boonscroll-fallback`
- Ensure the workflow is saved after making changes

### Issue: OpenRouter node fails

**Solution:**
- Verify OpenRouter API key is valid and has credits
- Check the model `google/gemini-2.0-flash-001` is available
- Try a different model: `anthropic/claude-3.5-haiku` or `openai/gpt-4o-mini`
- Increase timeout in workflow settings if needed

### Issue: Response is empty or malformed

**Solution:**
- Check the AI prompt in the HTTP Request node body
- Verify the Code node's JSON parsing logic
- Check n8n execution logs for raw responses

### Issue: Timeout errors

**Solution:**
- Increase timeout in backend config (currently 180 seconds for ingest, 90 seconds for fallback)
- Reduce `count` parameter if generating too many questions
- Check OpenRouter API status at https://openrouter.ai/status

## Content Source Types

| sourceType | Origin | When |
|-----------|--------|------|
| `owner-notes` | Google Docs → QnA Ingestor | Daily 3 AM processing |
| `web` | Web Fallback workflow | Real-time search (0 ES results) |
| `ai-generated` | Direct AI generation | Future use |

## Production Checklist

- [ ] OpenRouter HTTP Header Auth credential created
- [ ] QnA Ingestor workflow imported and activated
- [ ] Web Fallback workflow imported and activated  
- [ ] Both workflows have correct credential IDs
- [ ] Backend `.env` has both webhook URLs
- [ ] Test ingest: `curl -X POST .../webhook/boonscroll-ingest`
- [ ] Test fallback: `curl -X POST .../webhook/boonscroll-fallback`
- [ ] Backend scheduler test: `npm run scheduler -- --run-now`
- [ ] Questions visible in Elasticsearch
- [ ] Android app showing questions with AI Generated badges

## Performance

- **QnA Ingestor:** 30-60 seconds per 50 questions
- **Web Fallback:** 5-15 seconds per 10 questions  
- **Cost per 50 Q&As:** ~$0.01 (Gemini 2.0 Flash via OpenRouter)
- **Daily Processing:** 5 topics × 50 questions = 250 new Q&As/day
- **Monthly Cost:** ~$1.50 for scheduled + on-demand fallback

## Monitoring

### Check Workflow Executions

1. Open n8n dashboard
2. Click "Executions" in sidebar
3. View recent workflow runs for both workflows
4. Check for errors or failures

Backend logs will show:
```
[INFO] Calling n8n webhook - topic: "Indian Polity"
[INFO] n8n returned 50 questions for topic: "Indian Polity" 
[INFO] Indexed 50 questions with order 0
[INFO] Web fallback triggered for query: "quantum computing"
[INFO] Fallback returned 10 AI-generated questions
```
