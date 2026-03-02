const https = require('https');

const API_KEY = 'eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9.eyJzdWIiOiIwMDk3MWU3ZC1lY2RhLTQ0NmMtYjg4MC0yMjcxZjJjNzEyMjkiLCJpc3MiOiJuOG4iLCJhdWQiOiJwdWJsaWMtYXBpIiwiaWF0IjoxNzY5ODYwOTYxfQ.0_WoiqN4aG-dVmLb1GPGS5gd22zTko-OD4hSO1bToBQ';
const WORKFLOW_ID = 'vxNJ5mOR8Ay29WHo';

const jsCode = [
  '// Extract UPSC questions from AI Agent response',
  'const inputData = $input.first().json;',
  '',
  'let aiResponse;',
  'if (inputData.output) { aiResponse = inputData.output; }',
  'else if (inputData.text) { aiResponse = inputData.text; }',
  'else if (inputData.response) { aiResponse = inputData.response; }',
  'else { aiResponse = JSON.stringify(inputData); }',
  '',
  'try {',
  '  let cleanResponse = aiResponse.replace(/```json/g, "").replace(/```/g, "").trim();',
  '  const jsonMatch = cleanResponse.match(/{[\\s\\S]*}/);',
  '  if (!jsonMatch) throw new Error("No JSON found in AI response");',
  '  const questionsData = JSON.parse(jsonMatch[0]);',
  '  if (!questionsData.questions || !Array.isArray(questionsData.questions)) {',
  '    throw new Error("Invalid response: missing questions array");',
  '  }',
  '  return [{ json: {',
  '    questions: questionsData.questions,',
  '    source: questionsData.source || "ai-generated",',
  '    topic: questionsData.topic || "",',
  '    totalQuestions: questionsData.totalQuestions || questionsData.questions.length,',
  '    generatedAt: questionsData.generatedAt || new Date().toISOString()',
  '  }}];',
  '} catch (error) {',
  '  return [{ json: {',
  '    questions: [],',
  '    source: "error",',
  '    topic: "",',
  '    totalQuestions: 0,',
  '    error: error.message,',
  '    rawResponse: aiResponse',
  '  }}];',
  '}'
].join('\n');

const systemMessage = [
  'You are an expert UPSC exam question generator. Generate high-quality flashcard questions.',
  '',
  '## INPUT',
  'You receive: { "topic": "...", "count": N }',
  '',
  '## RULES',
  '- Generate exactly the requested count of questions',
  '- Questions must be UPSC-exam relevant',
  '- Answers: 2-3 lines, factually accurate, exam-relevant',
  '- Include imageUrl from Unsplash for each (use real unsplash photo IDs)',
  '- Cover breadth of the topic',
  '- Progressive difficulty',
  '',
  '## OUTPUT FORMAT',
  'Return ONLY valid JSON (no markdown, no code blocks):',
  '{',
  '  "questions": [',
  '    {',
  '      "id": "q1",',
  '      "question": "What are the fundamental rights in the Indian Constitution?",',
  '      "answer": "The Constitution guarantees six fundamental rights: Right to Equality, Right to Freedom, Right against Exploitation, Right to Freedom of Religion, Cultural and Educational Rights, and Right to Constitutional Remedies.",',
  '      "imageUrl": "https://images.unsplash.com/photo-1589829545856-d10d557cf95f"',
  '    }',
  '  ],',
  '  "source": "ai-generated",',
  '  "topic": "Indian Constitution",',
  '  "totalQuestions": 3,',
  '  "generatedAt": "2024-01-15T10:30:00Z"',
  '}'
].join('\n');

const nodes = [
  {
    parameters: {
      httpMethod: 'POST',
      path: 'lets_upsc',
      responseMode: 'responseNode',
      options: {}
    },
    type: 'n8n-nodes-base.webhook',
    typeVersion: 2.1,
    position: [0, 0],
    id: 'bc86d96b-7742-43ba-989b-8d6aa0dfbd10',
    name: 'Webhook1',
    webhookId: 'df0aa6cf-d97e-4942-bd36-82aac3bc019a'
  },
  {
    parameters: {
      promptType: 'define',
      text: '=Generate {{$json.count}} high-quality UPSC exam questions on the topic: {{$json.topic}}\n\nProvide detailed answers (2-3 lines each) and relevant educational image URLs for each question. Return the response in the exact JSON format specified in the system prompt.',
      options: {
        systemMessage: '=' + systemMessage
      }
    },
    type: '@n8n/n8n-nodes-langchain.agent',
    typeVersion: 2.1,
    position: [416, 0],
    id: '5a6058c9-ff4b-4a2c-b654-4afcdcb5f7ff',
    name: 'AI Agent'
  },
  {
    parameters: {
      model: 'openai/gpt-oss-120b',
      options: {}
    },
    type: '@n8n/n8n-nodes-langchain.lmChatGroq',
    typeVersion: 1,
    position: [416, 224],
    id: '159b9986-fdb1-48cd-a369-218a5167f465',
    name: 'Groq Chat Model',
    credentials: {
      groqApi: {
        id: '561y8etTujTxTvGt',
        name: 'Groq account 3'
      }
    }
  },
  {
    parameters: { jsCode: jsCode },
    type: 'n8n-nodes-base.code',
    typeVersion: 2,
    position: [816, 0],
    id: '8ca9bda3-1531-4689-9f50-806b0c78269c',
    name: 'Code1'
  },
  {
    parameters: {
      respondWith: 'json',
      responseBody: '={{ $json }}',
      options: {}
    },
    type: 'n8n-nodes-base.respondToWebhook',
    typeVersion: 1.4,
    position: [1040, 0],
    id: '6f00c165-f26f-4097-bd7c-df1f43dec1df',
    name: 'Respond to Webhook'
  }
];

const connections = {
  'Webhook1': { main: [[{ node: 'AI Agent', type: 'main', index: 0 }]] },
  'AI Agent': { main: [[{ node: 'Code1', type: 'main', index: 0 }]] },
  'Groq Chat Model': { ai_languageModel: [[{ node: 'AI Agent', type: 'ai_languageModel', index: 0 }]] },
  'Code1': { main: [[{ node: 'Respond to Webhook', type: 'main', index: 0 }]] }
};

const payload = JSON.stringify({
  name: 'FlashCard App',
  nodes: nodes,
  connections: connections,
  settings: { executionOrder: 'v1' }
});

function apiRequest(method, path, body) {
  return new Promise((resolve, reject) => {
    const options = {
      hostname: 'n8n.backend.lehana.in',
      port: 443,
      path: path,
      method: method,
      headers: {
        'Content-Type': 'application/json',
        'X-N8N-API-KEY': API_KEY
      }
    };
    if (body) options.headers['Content-Length'] = Buffer.byteLength(body);

    const req = https.request(options, (res) => {
      let data = '';
      res.on('data', (c) => data += c);
      res.on('end', () => resolve({ status: res.statusCode, body: data }));
    });
    req.on('error', reject);
    if (body) req.write(body);
    req.end();
  });
}

async function main() {
  // Step 1: Update the workflow
  console.log('Updating workflow...');
  const updateRes = await apiRequest('PUT', `/api/v1/workflows/${WORKFLOW_ID}`, payload);
  console.log('Update status:', updateRes.status);
  
  if (updateRes.status !== 200) {
    console.log('Update failed:', updateRes.body.substring(0, 500));
    return;
  }
  console.log('Workflow updated successfully!');

  // Step 2: Activate it
  console.log('Activating workflow...');
  const activateRes = await apiRequest('POST', `/api/v1/workflows/${WORKFLOW_ID}/activate`, '{}');
  console.log('Activate status:', activateRes.status);
  
  if (activateRes.status === 200) {
    console.log('Workflow activated successfully!');
  } else {
    console.log('Activate response:', activateRes.body.substring(0, 300));
  }

  // Step 3: Test the webhook
  console.log('\nTesting webhook...');
  const testPayload = JSON.stringify({ topic: 'Indian Polity', count: 3 });
  const testRes = await apiRequest('POST', '/webhook/lets_upsc', testPayload);
  console.log('Test status:', testRes.status);
  console.log('Test response:', testRes.body.substring(0, 1000));
}

main().catch(console.error);
