import json, os, sys

temp = os.environ.get('TEMP', '/tmp')
input_path = os.path.join(temp, 'flashcard_workflow.json')
output_path = os.path.join(temp, 'flashcard_workflow_updated.json')

with open(input_path, 'r', encoding='utf-8') as f:
    data = json.load(f)

# Find the Code1 node and update its jsCode
for node in data.get('nodes', []):
    if node.get('name') == 'Code1':
        old_code = node['parameters']['jsCode']
        print(f'Found Code1 node, code length: {len(old_code)}')
        print(f'Contains validation: {"validation.valid" in old_code}')
        
        new_code = """// Extract UPSC questions from AI Agent response (Groq)
const inputData = $input.first().json;

console.log('=== AI AGENT RAW OUTPUT ===');
console.log(JSON.stringify(inputData, null, 2));

let aiResponse;

if (inputData.output) {
  aiResponse = inputData.output;
} else if (inputData.text) {
  aiResponse = inputData.text;
} else if (inputData.response) {
  aiResponse = inputData.response;
} else {
  aiResponse = JSON.stringify(inputData);
}

console.log('Extracted AI response:', aiResponse.substring(0, 200));

try {
  let cleanResponse = aiResponse
    .replace(/```json/g, '')
    .replace(/```/g, '')
    .trim();

  const jsonMatch = cleanResponse.match(/\\{[\\s\\S]*\\}/);

  if (!jsonMatch) {
    throw new Error('No JSON found in AI response');
  }

  const questionsData = JSON.parse(jsonMatch[0]);

  if (!questionsData.questions || !Array.isArray(questionsData.questions)) {
    throw new Error('Invalid response: missing questions array');
  }

  console.log('Parsed ' + questionsData.questions.length + ' questions');

  return [{
    json: {
      questions: questionsData.questions,
      source: questionsData.source || 'ai-generated',
      topic: questionsData.topic || '',
      totalQuestions: questionsData.totalQuestions || questionsData.questions.length,
      generatedAt: questionsData.generatedAt || new Date().toISOString()
    }
  }];

} catch (error) {
  console.error('Parse error:', error.message);

  return [{
    json: {
      questions: [],
      source: 'error',
      topic: '',
      totalQuestions: 0,
      error: error.message,
      rawResponse: aiResponse
    }
  }];
}"""
        node['parameters']['jsCode'] = new_code
        print('Code1 updated to Q&A extraction!')
        break

with open(output_path, 'w', encoding='utf-8') as f:
    json.dump(data, f)
print(f'Saved updated workflow to {output_path}')
