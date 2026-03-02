# ✅ BoonScroll Deployment Status

## Current Status: Almost Complete! 🎉

### ✅ What's Working

1. **Docker Services: RUNNING**
   - ✅ Elasticsearch: `boonscroll-elasticsearch` (healthy)
   - ✅ Redis: `boonscroll-redis` (healthy)
   - ✅ n8n: `boonscroll-n8n` (running)

2. **Database Indices: CREATED**
   - ✅ boonscroll_questions
   - ✅ boonscroll_content
   - ✅ boonscroll_topics

3. **Android App: CONFIGURED**
   - ✅ NetworkModule updated to use `http://192.168.29.1:3000/`
   - ✅ API endpoints configured
   - ⏳ APK building (in progress)

### ⚠️ Issues to Fix

1. **n8n Workflow: NOT CONFIGURED**
   - URL: `https://n8n.backend.lehana.in/webhook/boonscroll-ingest`
   - Status: **404 - Workflow not found**
   - **Action Required**: The n8n workflow needs to be imported and activated

2. **No Questions in Database**
   - Elasticsearch has 0 questions
   - Reason: n8n webhook returning 404
   - **Need to**: Either setup n8n OR add sample data manually

---

## 🔧 Option 1: Setup n8n Workflow (Recommended)

###  Step 1: Access n8n Dashboard
Visit: https://n8n.backend.lehana.in

### Step 2: Import Workflow
1. Click "Workflows" → "Import from File"
2. Select file: `C:\Users\Imart\PersonalProjects\BoonScroll\backend\boonscroll-api\n8n-workflow.json`

### Step 3: Configure OpenAI Credentials
1. Go to "Credentials" → "Add Credential"
2. Search for "Open AI"
3. Add your OpenAI API key
4. Save

### Step 4: Update Workflow
1. Open the imported workflow
2. Click the "OpenAI" node
3. Select your credential from dropdown
4. Verify webhook path is: `boonscroll-ingest`
5. Save workflow

### Step 5: Activate Workflow
1. Toggle the switch at top-right to "Active"
2. Workflow is now live!

### Step 6: Test Webhook
```powershell
curl -X POST https://n8n.backend.lehana.in/webhook/boonscroll-ingest `
  -H "Content-Type: application/json" `
  -d '{
    "topic": "Test Topic",
    "summary": "Test summary content",
    "count": 5
  }'
```

Should return: JSON array with 5 questions

### Step 7: Generate Questions
```powershell
cd C:\Users\Imart\PersonalProjects\BoonScroll\backend\boonscroll-api
npm run scheduler -- --run-now
```

This will generate 250 questions (5 topics × 50 questions each)

---

## 🔧 Option 2: Add Sample Data Manually (Quick Test)

If you want to test the app immediately without setting up n8n:

```powershell
cd C:\Users\Imart\PersonalProjects\BoonScroll\backend\boonscroll-api
node -e "
const { exec } = require('child_process');

const sampleQuestions = [
  {
    question: 'What is the supreme law of India?',
    answer: 'The Constitution of India is the supreme law of India. It lays down the framework for government institutions and fundamental rights.',
    topic: 'Polity',
    subtopic: 'Constitution',
    category: 'polity',
    difficulty: 'easy',
    tags: ['constitution', 'supreme law'],
    questionOrder: 0
  },
  {
    question: 'How many Fundamental Rights are there in the Indian Constitution?',
    answer: 'There are 6 Fundamental Rights in Part III of the Constitution: Right to Equality, Right to Freedom, Right against Exploitation, Right to Freedom of Religion, Cultural and Educational Rights, and Right to Constitutional Remedies.',
    topic: 'Polity',
    subtopic: 'Fundamental Rights',
    category: 'polity',
    difficulty: 'medium',
    tags: ['fundamental rights', 'part iii'],
    questionOrder: 1
  }
];

const curlCmd = \`curl -X POST http://localhost:9200/boonscroll_questions/_bulk -H 'Content-Type: application/x-ndjson' -d '\${sampleQuestions.map((q,i) => '{\"index\":{\"_id\":\"'+(i+1)+'\"}}\n'+JSON.stringify(q)).join('\n')}'\`;

exec(curlCmd, (err, stdout) => {
  if (err) console.error(err);
  else console.log('Sample data added!');
});
"
```

OR use curl directly:

```powershell
curl -X POST "http://localhost:9200/boonscroll_questions/_doc/1" `
  -H "Content-Type: application/json" `
  -d '{
    "question": "What is the supreme law of India?",
    "answer": "The Constitution of India is the supreme law of India.",
    "topic": "Polity",
    "subtopic": "Constitution",
    "category": "polity",
    "difficulty": "easy",
    "tags": ["constitution"],
    "questionOrder": 0
  }'
```

---

## 📱 Deploy to Device

### Step 1: Pair Device (One-time)
```powershell
adb pair 192.168.29.105:34117
# Enter the 6-digit pairing code from your phone: 838277
```

### Step 2: Connect to Device
```powershell
adb connect 192.168.29.105:34033
```

### Step 3: Check if APK is Built
```powershell
ls C:\Users\Imart\PersonalProjects\BoonScroll\app\build\outputs\apk\debug\app-debug.apk
```

### Step 4: Install APK
```powershell
adb install -r C:\Users\Imart\PersonalProjects\BoonScroll\app\build\outputs\apk\debug\app-debug.apk
```

### Step 5: Launch App
```powershell
adb shell am start -n com.upscmaster.app/.MainActivity
```

---

## 🚀 Start API Server

The API server needs to be running for the app to work:

```powershell
cd C:\Users\Imart\PersonalProjects\BoonScroll\backend\boonscroll-api
npm run dev
```

**API will run on**: `http://192.168.29.1:3000` (or your PC's IP)

---

## 📋 Complete Checklist

### Backend
- [x] Docker services running
- [x] Elasticsearch indices created
- [x] Redis connected
- [ ] n8n workflow configured
- [ ] Questions generated and indexed
- [ ] API server running

### Android
- [x] NetworkModule configured with correct IP
- [ ] APK built
- [ ] Device paired with ADB
- [ ] Device connected
- [ ] APK installed on device
- [ ] App tested and working

---

## 🔍 Troubleshooting

### Can't Find PC's IP Address?
```powershell
ipconfig | Select-String "IPv4.*192.168"
```

Look for your active network adapter's IPv4 address (likely `192.168.29.X`)

Then update NetworkModule.kt with that IP:
```kotlin
private const val BOONSCROLL_BASE_URL = "http://192.168.29.X:3000/"
```

### Device Won't Pair?
1. Go to Developer Options > Wireless Debugging on phone
2. Click "Pair device with pairing code"
3. Note the IP:PORT and 6-digit code
4. Run: `adb pair IP:PORT`
5. Enter the code when prompted

### App Can't Connect to API?
1. Verify API is running: `curl http://localhost:3000/api/v1/health`
2. Check firewall allows port 3000
3. Verify phone and PC are on same WiFi network
4. Check NetworkModule.kt has correct IP address

### No Questions in App?
1. Option A: Setup n8n and generate questions (see above)
2. Option B: Add sample data manually to Elasticsearch
3. Check Elasticsearch has data: `curl http://localhost:9200/boonscroll_questions/_count`

---

## 🎯 Next Steps (Recommended Order)

1. **Setup n8n workflow** (10 minutes)
   - Import workflow
   - Add OpenAI key
   - Activate

2. **Generate questions** (3 minutes)
   ```powershell
   npm run scheduler -- --run-now
   ```

3. **Start API server** (keep running)
   ```powershell
   npm run dev
   ```

4. **Pair and connect device** (1 minute)
   ```powershell
   adb pair 192.168.29.105:34117
   adb connect 192.168.29.105:34033
   ```

5. **Build and install APK** (5 minutes)
   ```powershell
   .\gradlew assembleDebug
   adb install -r app\build\outputs\apk\debug\app-debug.apk
   ```

6. **Launch app on device** (instant)
   ```powershell
   adb shell am start -n com.upscmaster.app/.MainActivity
   ```

7. **Test the app!** 🎉
   - Should see topics list
   - Click on a topic
   - Scroll through questions
   - Try search

---

## 📞 Quick Commands Reference

```powershell
# Check Docker services
docker ps

# Check Elasticsearch count
curl http://localhost:9200/boonscroll_questions/_count

# Start API
cd backend\boonscroll-api; npm run dev

# Build APK
.\gradlew assembleDebug

# Connect device
adb connect 192.168.29.105:34033

# Install app
adb install -r app\build\outputs\apk\debug\app-debug.apk

# Launch app
adb shell am start -n com.upscmaster.app/.MainActivity

# View logs
adb logcat | Select-String -Pattern "BoonScroll"
```

---

**Current Time**: 01:56 AM
**Status**: Ready to deploy once n8n is configured OR sample data is added
**Estimated Time to Complete**: 15-20 minutes

---

💡 **Tip**: You can test the app with sample data first, then setup n8n properly later for automatic question generation!
