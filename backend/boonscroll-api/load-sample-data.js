const Elasticsearch = require('@elastic/elasticsearch');

const client = new Elasticsearch.Client({
  node: 'http://localhost:9200'
});

const sampleQuestions = [
  // Polity Questions
  { question: "What is the supreme law of India?", answer: "The Constitution of India is the supreme law. It was adopted on 26th November 1949 and came into force on 26th January 1950.", topic: "Polity", subtopic: "Constitution", category: "polity", difficulty: "easy", tags: ["constitution", "supreme law"], questionOrder: 0, topicOrder: 0 },
  { question: "How many Fundamental Rights are there?", answer: "There are 6 Fundamental Rights in Part III of the Constitution: Right to Equality, Freedom, against Exploitation, Freedom of Religion, Cultural & Educational Rights, and Constitutional Remedies.", topic: "Polity", subtopic: "Fundamental Rights", category: "polity", difficulty: "medium", tags: ["fundamental rights"], questionOrder: 1, topicOrder: 0 },
  { question: "What is Article 14?", answer: "Article 14 guarantees Equality before law and equal protection of laws. It is the foundation of the Right to Equality.", topic: "Polity", subtopic: "Equality", category: "polity", difficulty: "medium", tags: ["article 14", "equality"], questionOrder: 2, topicOrder: 0 },
  { question: "What is Article 21?", answer: "Article 21 protects the Right to Life and Personal Liberty. No person shall be deprived of life or liberty except according to procedure established by law.", topic: "Polity", subtopic: "Life and Liberty", category: "polity", difficulty: "easy", tags: ["article 21", "life", "liberty"], questionOrder: 3, topicOrder: 0 },
  { question: "What is Article 32?", answer: "Article 32 is the Right to Constitutional Remedies. DR. BR Ambedkar called it the 'heart and soul' of the Constitution. It allows citizens to approach the Supreme Court for enforcement of Fundamental Rights.", topic: "Polity", subtopic: "Remedies", category: "polity", difficulty: "medium", tags: ["article 32"], questionOrder: 4, topicOrder: 0 },
  
  // History Questions
  { question: "Who founded the Mauryan Empire?", answer: "Chandragupta Maurya founded the Mauryan Empire in 322 BCE with the help of Chanakya (Kautilya). He defeated the Nanda dynasty.", topic: "History", subtopic: "Ancient India", category: "history", difficulty: "easy", tags: ["mauryan", "chandragupta"], questionOrder: 0, topicOrder: 1 },
  { question: "Who was Ashoka?", answer: "Ashoka was the third Mauryan emperor (268-232 BCE). After the Kalinga War, he embraced Buddhism and spread it across Asia. His edicts are found throughout India.", topic: "History", subtopic: "Ancient India", category: "history", difficulty: "easy", tags: ["ashoka", "mauryan"], questionOrder: 1, topicOrder: 1 },
  { question: "What was the Quit India Movement?", answer: "The Quit India Movement was launched by Mahatma Gandhi on 8th August 1942 with the slogan 'Do or Die'. It was a mass civil disobedience movement demanding immediate British withdrawal from India.", topic: "History", subtopic: "Freedom Struggle", category: "history", difficulty: "medium", tags: ["quit india", "gandhi"], questionOrder: 2, topicOrder: 1 },
  { question: "When did India gain independence?", answer: "India gained independence on 15th August 1947. The Indian Independence Act 1947 was passed by the British Parliament, ending nearly 200 years of British rule.", topic: "History", subtopic: "Freedom Struggle", category: "history", difficulty: "easy", tags: ["independence"], questionOrder: 3, topicOrder: 1 },
  { question: "Who was the first Prime Minister of India?", answer: "Jawaharlal Nehru was the first Prime Minister of India, serving from 1947 to 1964. He played a key role in shaping modern India.", topic: "History", subtopic: "Modern India", category: "history", difficulty: "easy", tags: ["nehru", "pm"], questionOrder: 4, topicOrder: 1 },
  
  // Geography Questions
  { question: "What is the longest river in India?", answer: "The Ganga (Ganges) is the longest river in India at 2,525 km. It originates from the Gangotri Glacier in Uttarakhand and flows into the Bay of Bengal.", topic: "Geography", subtopic: "Rivers", category: "geography", difficulty: "easy", tags: ["ganga", "rivers"], questionOrder: 0, topicOrder: 2 },
  { question: "What are the Western Ghats?", answer: "The Western Ghats are a mountain range along the western coast of India. They are a UNESCO World Heritage Site and one of the world's biodiversity hotspots, covering states from Gujarat to Kerala.", topic: "Geography", subtopic: "Mountains", category: "geography", difficulty: "medium", tags: ["western ghats"], questionOrder: 1, topicOrder: 2 },
  { question: "Which is the highest peak in India?", answer: "Kanchenjunga is the highest peak in India at 8,586 meters. It is located in Sikkim on the India-Nepal border and is the third highest mountain in the world.", topic: "Geography", subtopic: "Mountains", category: "geography", difficulty: "medium", tags: ["kanchenjunga"], questionOrder: 2, topicOrder: 2 },
  { question: "What is the Deccan Plateau?", answer: "The Deccan Plateau is a large plateau in southern India, bounded by the Western Ghats, Eastern Ghats, and the Satpura range. It covers most of peninsular India and has an average elevation of 600 meters.", topic: "Geography", subtopic: "Plateaus", category: "geography", difficulty: "medium", tags: ["deccan"], questionOrder: 3, topicOrder: 2 },
  { question: "Which is the largest state in India by area?", answer: "Rajasthan is the largest state in India by area, covering 342,239 sq km. It is located in the northwestern part of India and is known for the Thar Desert.", topic: "Geography", subtopic: "States", category: "geography", difficulty: "easy", tags: ["rajasthan"], questionOrder: 4, topicOrder: 2 },
  
  // Economy Questions
  { question: "What is GDP?", answer: "GDP (Gross Domestic Product) is the total monetary value of all goods and services produced within a country's borders in a specific period. It is a key indicator of economic health.", topic: "Economy", subtopic: "Economic Indicators", category: "economy", difficulty: "easy", tags: ["gdp"], questionOrder: 0, topicOrder: 3 },
  { question: "What is the difference between fiscal and monetary policy?", answer: "Fiscal policy deals with government spending and taxation (managed by Ministry of Finance). Monetary policy deals with money supply and interest rates (managed by RBI).", topic: "Economy", subtopic: "Economic Policy", category: "economy", difficulty: "medium", tags: ["fiscal", "monetary"], questionOrder: 1, topicOrder: 3 },
  { question: "What is the RBI?", answer: "The Reserve Bank of India (RBI) is India's central bank, established in 1935. It controls monetary policy, regulates banks, manages foreign exchange, and issues currency.", topic: "Economy", subtopic: "Banking", category: "economy", difficulty: "easy", tags: ["rbi"], questionOrder: 2, topicOrder: 3 },
  { question: "What is inflation?", answer: "Inflation is the rate at which the general level of prices for goods and services rises, eroding purchasing power. In India, it is measured by the Consumer Price Index (CPI).", topic: "Economy", subtopic: "Economic Concepts", category: "economy", difficulty: "easy", tags: ["inflation"], questionOrder: 3, topicOrder: 3 },
  { question: "What is GST?", answer: "GST (Goods and Services Tax) is an indirect tax levied on the supply of goods and services in India. It was implemented on 1st July 2017, replacing multiple indirect taxes.", topic: "Economy", subtopic: "Taxation", category: "economy", difficulty: "medium", tags: ["gst"], questionOrder: 4, topicOrder: 3 }
];

async function loadData() {
  try {
    console.log('Connecting to Elasticsearch...');
    
    // Wait for indices to exist (server creates them)
    let retries = 0;
    while (retries < 10) {
      const exists = await client.indices.exists({ index: 'boonscroll_questions' });
      if (exists) break;
      console.log('Waiting for indices to be created by server...');
      await new Promise(r => setTimeout(r, 2000));
      retries++;
    }
    
    // Bulk insert questions with all required fields
    const body = sampleQuestions.flatMap((doc, index) => [
      { index: { _index: 'boonscroll_questions', _id: `sample_${index}` } },
      {
        ...doc,
        id: `sample_${index}`,
        generatedAt: new Date().toISOString(),
        viewCount: 0,
        relevanceScore: 1.0,
        sourceType: 'owner-notes',
        sourcePageNumber: 0,
        imageUrl: '',
      }
    ]);
    
    const result = await client.bulk({ body, refresh: true });
    
    if (result.errors) {
      const errors = result.items.filter(i => i.index && i.index.error);
      console.error('Errors:', errors.map(e => e.index.error.reason).join(', '));
    } else {
      console.log(`✓ Successfully loaded ${sampleQuestions.length} questions`);
    }
    
    // Verify count
    const count = await client.count({ index: 'boonscroll_questions' });
    console.log(`✓ Total questions in database: ${count.count}`);

    // Load topics with all required fields (summary, processedAt needed by server)
    const topics = [
      { name: 'Polity', summary: 'Indian Polity, Constitution, Fundamental Rights, Parliament', questionCount: 5, topicOrder: 0, processedAt: new Date().toISOString() },
      { name: 'History', summary: 'Ancient India, Medieval India, Modern History, Freedom Struggle', questionCount: 5, topicOrder: 1, processedAt: new Date().toISOString() },
      { name: 'Geography', summary: 'Rivers, Mountains, Plateaus, States of India', questionCount: 5, topicOrder: 2, processedAt: new Date().toISOString() },
      { name: 'Economy', summary: 'GDP, Monetary Policy, Fiscal Policy, Banking, Taxation', questionCount: 5, topicOrder: 3, processedAt: new Date().toISOString() },
    ];

    const topicsBody = topics.flatMap((doc, i) => [
      { index: { _index: 'boonscroll_topics', _id: `topic_${doc.name.toLowerCase().replace(/\s+/g, '_')}` } },
      doc
    ]);

    await client.bulk({ body: topicsBody, refresh: true });
    console.log(`✓ Loaded ${topics.length} topics into boonscroll_topics`);

  } catch (error) {
    console.error('Error:', error.message);
  }
}

loadData();
