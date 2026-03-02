# 🎯 n8n Workflow Setup (Do This Later - Your App Works Without It!)

## What n8n Does
n8n will automatically generate 50 questions for each topic by calling OpenAI. You've already loaded 20 sample questions, so your app works NOW. This is just for generating hundreds more questions automatically.

---

## Simple n8n Workflow (3 Nodes, 5 Minutes)

### Step 1: Open n8n
Go to: **https://n8n.backend.lehana.in**

### Step 2: Create New Workflow

Click "+ New Workflow" button

### Step 3: Add Nodes (One by One)

#### Node 1: Webhook (Trigger)
1. Click "+" → Search "Webhook"
2. Click "Webhook" node
3. Settings:
   - **HTTP Method**: POST
   - **Path**: `boonscroll-ingest`
   - Click "Execute Node" to get the webhook URL
   - Leave everything else default

#### Node 2: OpenAI (or any AI node)
1. Click "+" after Webhook → Search "OpenAI"
2. If you don't have OpenAI:
   - Use "HTTP Request" node instead
   - Or use "Code" node to return dummy data
3. For OpenAI:
   - **Operation**: "Message a Model"
   - **Model**: gpt-4o-mini (or gpt-3.5-turbo)
   - **Prompt**: Copy this:

```
You are a UPSC expert. Generate exactly {{ $json.count }} questions on this topic.

Topic: {{ $json.topic }}
Content: {{ $json.summary }}

Return a JSON array with {{ $json.count }} objects. Each object must have:
- question: The question text
- answer: Detailed answer (2-3 sentences)
- difficulty: "easy", "medium", or "hard"
- subtopic: A specific subtopic
- tags: Array of 2-3 relevant tags

Return ONLY the JSON array, no markdown, no extra text. Start with [ and end with ].
```

   - In "Options" → Set "Max Tokens" to 16000

#### Node 3: Respond to Webhook
1. Click "+" after OpenAI → Search "Respond to Webhook"
2. Settings:
   - **Response Body**: `{{ $json.output }}` (or whatever the OpenAI output is)
   - Leave everything else default

### Step 4: Connect the Nodes
Drag lines from:
- Webhook → OpenAI
- OpenAI → Respond to Webhook

### Step 5: Activate Workflow
Click the toggle switch at top-right to turn it ON (green)

### Step 6: Save
Click "Save" button

---

## If You Don't Have OpenAI API

### Option A: Use HTTP Request to Free AI API
Replace OpenAI node with "HTTP Request":
- URL: `https://api.groq.com/v1/chat/completions` (Groq is free!)
- Method: POST
- Body: Similar prompt structure

### Option B: Use Code Node (Returns Dummy Data)
Replace OpenAI node with "Code" node:
```javascript
const count = $input.item.json.count || 50;
const topic = $input.item.json.topic;

const questions = [];
for(let i = 0; i < count; i++) {
  questions.push({
    question: `Sample question ${i+1} about ${topic}?`,
    answer: `This is a sample answer for question ${i+1} about ${topic}.`,
    difficulty: i % 3 === 0 ? 'easy' : (i % 3 === 1 ? 'medium' : 'hard'),
    subtopic: `${topic} - Part ${Math.floor(i/10) + 1}`,
    tags: [topic.toLowerCase(), `sample${i}`]
  });
}

return { json: questions };
```

---

## Test Your Workflow

Once active, test it:

```powershell
curl -X POST https://n8n.backend.lehana.in/webhook/boonscroll-ingest `
  -H "Content-Type: application/json" `
  -d '{
    "topic": "Test Topic",
    "summary": "Test content",
    "count": 5
  }'
```

Should return JSON array with 5 questions.

---

## Generate Questions Automatically

Once n8n is working, run:

```powershell
cd C:\Users\Imart\PersonalProjects\BoonScroll\backend\boonscroll-api
npm run scheduler -- --run-now
```

This will:
1. Read 5 sample topics (Polity, History, Geography, Economy, Science)
2. Call your n8n webhook for each topic
3. Generate 50 questions per topic = 250 total
4. Index them to Elasticsearch
5. Your app now has 270 questions! (20 sample + 250 generated)

---

## Daily Automation

The scheduler runs every day at 4 AM automatically. To check if new topics need questions, it will:
1. Look for topics without questions
2. Generate 50 questions for each new topic
3. Keep your app fresh with new content!

---

## Summary

**Your app works NOW with 20 sample questions!**

n8n is OPTIONAL - only if you want:
- Hundreds of auto-generated questions
- Daily automatic content updates
- AI-powered Q&A generation

**n8n Setup Time**: 5-10 minutes
**Complexity**: Very easy (just 3 nodes!)
**Cost**: Free if you use Groq API or dummy data

---

**You're done! Your app is running! 🎉**
