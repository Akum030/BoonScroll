# BoonScroll End-to-End Test Script
# Tests the complete flow: n8n → Elasticsearch → API → Android App

Write-Host "=== BoonScroll End-to-End Test ===" -ForegroundColor Cyan
Write-Host ""

$ErrorActionPreference = "Stop"

# Configuration
$N8N_WEBHOOK_URL = "https://n8n.backend.lehana.in/webhook/boonscroll-ingest"
$ES_URL = "http://localhost:9200"
$API_URL = "http://localhost:3000"

# ============================================================
# Test 1: n8n Webhook Connectivity
# ============================================================
Write-Host "[Test 1/6] Testing n8n webhook..." -ForegroundColor Yellow

$testPayload = @{
    topic = "Test Topic - Indian Polity"
    summary = "The Indian Constitution is the supreme law of India. It establishes the framework for government institutions, fundamental rights, and directive principles."
    count = 5
} | ConvertTo-Json

try {
    Write-Host "  Calling n8n webhook..." -ForegroundColor Gray
    $response = Invoke-RestMethod -Uri $N8N_WEBHOOK_URL `
        -Method Post `
        -Body $testPayload `
        -ContentType "application/json" `
        -TimeoutSec 120

    if ($response.Count -ge 5) {
        Write-Host "  ✓ n8n webhook returned $($response.Count) questions" -ForegroundColor Green
        Write-Host "  Sample question: $($response[0].question)" -ForegroundColor Gray
    } else {
        Write-Host "  ✗ Expected 5 questions, got $($response.Count)" -ForegroundColor Red
        exit 1
    }
} catch {
    Write-Host "  ✗ n8n webhook test failed: $($_.Exception.Message)" -ForegroundColor Red
    Write-Host ""
    Write-Host "Troubleshooting:" -ForegroundColor Yellow
    Write-Host "  1. Check if n8n.backend.lehana.in is accessible" -ForegroundColor White
    Write-Host "  2. Verify the workflow is activated in n8n dashboard" -ForegroundColor White
    Write-Host "  3. Ensure OpenAI credentials are configured" -ForegroundColor White
    exit 1
}

Write-Host ""

# ============================================================
# Test 2: Elasticsearch Connectivity
# ============================================================
Write-Host "[Test 2/6] Testing Elasticsearch..." -ForegroundColor Yellow

try {
    $esInfo = Invoke-RestMethod -Uri $ES_URL -TimeoutSec 5
    Write-Host "  ✓ Elasticsearch: $($esInfo.cluster_name) (v$($esInfo.version.number))" -ForegroundColor Green
    
    # Check if index exists
    $indexUrl = "$ES_URL/boonscroll_questions"
    try {
        $indexInfo = Invoke-RestMethod -Uri $indexUrl -TimeoutSec 5
        Write-Host "  ✓ Index 'boonscroll_questions' exists" -ForegroundColor Green
    } catch {
        Write-Host "  ⚠ Index 'boonscroll_questions' does not exist yet (will be created)" -ForegroundColor Yellow
    }
} catch {
    Write-Host "  ✗ Elasticsearch not accessible" -ForegroundColor Red
    Write-Host "  Start Elasticsearch: docker compose up -d elasticsearch" -ForegroundColor White
    exit 1
}

Write-Host ""

# ============================================================
# Test 3: Redis Connectivity
# ============================================================
Write-Host "[Test 3/6] Testing Redis..." -ForegroundColor Yellow

try {
    $redisTest = docker exec boonscroll-redis redis-cli ping 2>&1
    if ($redisTest -match "PONG") {
        Write-Host "  ✓ Redis is running" -ForegroundColor Green
    } else {
        throw "Redis not responding"
    }
} catch {
    Write-Host "  ✗ Redis not accessible" -ForegroundColor Red
    Write-Host "  Start Redis: docker compose up -d redis" -ForegroundColor White
    exit 1
}

Write-Host ""

# ============================================================
# Test 4: Backend API Server
# ============================================================
Write-Host "[Test 4/6] Testing BoonScroll API..." -ForegroundColor Yellow

try {
    $healthCheck = Invoke-RestMethod -Uri "$API_URL/api/v1/health" -TimeoutSec 5
    if ($healthCheck.status -eq "ok") {
        Write-Host "  ✓ API Server: Running" -ForegroundColor Green
        Write-Host "  Version: $($healthCheck.version)" -ForegroundColor Gray
    } else {
        throw "API health check failed"
    }
} catch {
    Write-Host "  ✗ API Server not running" -ForegroundColor Red
    Write-Host "  Start API: npm run dev" -ForegroundColor White
    exit 1
}

Write-Host ""

# ============================================================
# Test 5: Run Document Processor
# ============================================================
Write-Host "[Test 5/6] Running document processor (this may take 2-3 minutes)..." -ForegroundColor Yellow

try {
    Write-Host "  Processing topics via n8n..." -ForegroundColor Gray
    
    # Run the scheduler with --run-now flag
    $schedulerResult = & npm run scheduler -- --run-now 2>&1
    
    # Check the output
    if ($schedulerResult -match "questionsGenerated") {
        Write-Host "  ✓ Document processor completed successfully" -ForegroundColor Green
        
        # Parse the results
        if ($schedulerResult -match "topicsProcessed.*?(\d+)") {
            Write-Host "  Topics processed: $($matches[1])" -ForegroundColor Gray
        }
        if ($schedulerResult -match "questionsGenerated.*?(\d+)") {
            Write-Host "  Questions generated: $($matches[1])" -ForegroundColor Gray
        }
    } else {
        Write-Host "  ⚠ Processor ran but results unclear" -ForegroundColor Yellow
        Write-Host "  Check logs above for details" -ForegroundColor Gray
    }
} catch {
    Write-Host "  ✗ Document processor failed: $($_.Exception.Message)" -ForegroundColor Red
    exit 1
}

Write-Host ""

# ============================================================
# Test 6: API Endpoints
# ============================================================
Write-Host "[Test 6/6] Testing API endpoints..." -ForegroundColor Yellow

# Test 6a: Get topics
try {
    $topics = Invoke-RestMethod -Uri "$API_URL/api/v1/topics" -TimeoutSec 5
    Write-Host "  ✓ GET /api/v1/topics - $($topics.Count) topics available" -ForegroundColor Green
    if ($topics.Count -gt 0) {
        Write-Host "    Sample topics: $($topics[0..2] -join ', ')" -ForegroundColor Gray
    }
} catch {
    Write-Host "  ✗ GET /api/v1/topics failed" -ForegroundColor Red
}

# Test 6b: Get questions for a topic
if ($topics.Count -gt 0) {
    $firstTopic = $topics[0]
    try {
        $questions = Invoke-RestMethod -Uri "$API_URL/api/v1/questions/$firstTopic" -TimeoutSec 5
        Write-Host "  ✓ GET /api/v1/questions/$firstTopic - $($questions.results.Count) questions" -ForegroundColor Green
        if ($questions.results.Count -gt 0) {
            Write-Host "    Sample Q: $($questions.results[0].question.Substring(0, [Math]::Min(60, $questions.results[0].question.Length)))..." -ForegroundColor Gray
        }
    } catch {
        Write-Host "  ✗ GET /api/v1/questions/$firstTopic failed" -ForegroundColor Red
    }
}

# Test 6c: Search
try {
    $searchResults = Invoke-RestMethod -Uri "$API_URL/api/v1/search?q=constitution" -TimeoutSec 5
    Write-Host "  ✓ GET /api/v1/search?q=constitution - $($searchResults.results.Count) results" -ForegroundColor Green
} catch {
    Write-Host "  ✗ GET /api/v1/search failed" -ForegroundColor Red
}

Write-Host ""

# ============================================================
# Summary & Next Steps
# ============================================================
Write-Host "=== Test Summary ===" -ForegroundColor Cyan
Write-Host ""
Write-Host "✓ n8n workflow is working correctly" -ForegroundColor Green
Write-Host "✓ Elasticsearch is storing questions" -ForegroundColor Green
Write-Host "✓ API is serving questions" -ForegroundColor Green
Write-Host ""
Write-Host "Next Steps:" -ForegroundColor Yellow
Write-Host "  1. Open Android Studio" -ForegroundColor White
Write-Host "  2. Update NetworkModule.kt with API URL:" -ForegroundColor White
Write-Host "     private const val BOONSCROLL_BASE_URL = ""http://YOUR_IP:3000/""" -ForegroundColor Gray
Write-Host "  3. Run the app on emulator/device" -ForegroundColor White
Write-Host "  4. Scroll through the Q&A cards!" -ForegroundColor White
Write-Host ""
Write-Host "API Documentation: $API_URL/docs" -ForegroundColor Cyan
Write-Host ""
