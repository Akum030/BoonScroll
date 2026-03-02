# BoonScroll Development Setup Script
# Run this script in PowerShell to start all services

Write-Host "=== BoonScroll Development Setup ===" -ForegroundColor Cyan
Write-Host ""

# 1. Add tools to PATH
$env:PATH = "C:\Program Files\Docker\Docker\resources\bin;C:\Program Files\nodejs;$env:PATH"

# 2. Check Docker
Write-Host "[1/5] Checking Docker..." -ForegroundColor Yellow
try {
    $dockerVersion = docker --version 2>&1
    Write-Host "  Docker: $dockerVersion" -ForegroundColor Green
} catch {
    Write-Host "  ERROR: Docker not found. Install Docker Desktop from https://docker.com" -ForegroundColor Red
    exit 1
}

# 3. Check if Docker daemon is running
Write-Host "[2/5] Checking Docker daemon..." -ForegroundColor Yellow
$dockerInfo = docker info 2>&1
if ($LASTEXITCODE -ne 0) {
    Write-Host "  Docker daemon not running. Starting Docker Desktop..." -ForegroundColor Yellow
    Start-Process "C:\Program Files\Docker\Docker\Docker Desktop.exe"
    Write-Host "  Waiting 60 seconds for Docker to start..." -ForegroundColor Yellow
    Start-Sleep -Seconds 60
    
    # Retry
    docker info 2>&1 | Out-Null
    if ($LASTEXITCODE -ne 0) {
        Write-Host "  ERROR: Docker daemon still not running." -ForegroundColor Red
        Write-Host "  Please open Docker Desktop manually, accept the terms, and re-run this script." -ForegroundColor Red
        exit 1
    }
}
Write-Host "  Docker daemon is running!" -ForegroundColor Green

# 4. Start infrastructure (Elasticsearch + Redis + n8n)
Write-Host "[3/5] Starting infrastructure (Elasticsearch, Redis, n8n)..." -ForegroundColor Yellow
Set-Location "$PSScriptRoot\backend\boonscroll-api"
docker compose up -d
Write-Host "  Waiting 30 seconds for services to be healthy..." -ForegroundColor Yellow
Start-Sleep -Seconds 30

# 5. Check services
Write-Host "[4/5] Checking services..." -ForegroundColor Yellow
try {
    $esResponse = Invoke-RestMethod -Uri "http://localhost:9200" -TimeoutSec 5 -ErrorAction Stop
    Write-Host "  Elasticsearch: OK (cluster: $($esResponse.cluster_name))" -ForegroundColor Green
} catch {
    Write-Host "  Elasticsearch: NOT READY (still starting...)" -ForegroundColor Yellow
}

try {
    $n8nResponse = Invoke-WebRequest -Uri "http://localhost:5678" -TimeoutSec 5 -ErrorAction Stop -UseBasicParsing
    Write-Host "  n8n: OK (status: $($n8nResponse.StatusCode))" -ForegroundColor Green
} catch {
    Write-Host "  n8n: NOT READY (still starting...)" -ForegroundColor Yellow
}

# 6. Install npm deps and start API server
Write-Host "[5/5] Starting BoonScroll API server..." -ForegroundColor Yellow
npm install
npm run dev

Write-Host ""
Write-Host "=== Setup Complete ===" -ForegroundColor Cyan
Write-Host "  API Server:     http://localhost:3000" -ForegroundColor White
Write-Host "  Elasticsearch:  http://localhost:9200" -ForegroundColor White
Write-Host "  n8n (Local):    http://localhost:5678" -ForegroundColor White
Write-Host "  n8n (Prod):     https://n8n.backend.lehana.in" -ForegroundColor White
Write-Host "  Redis:          localhost:6379" -ForegroundColor White
Write-Host ""
Write-Host "🎯 Current Configuration:" -ForegroundColor Cyan
if (Test-Path "$PSScriptRoot\backend\boonscroll-api\.env") {
    $n8nUrl = Select-String -Path "$PSScriptRoot\backend\boonscroll-api\.env" -Pattern "N8N_WEBHOOK_URL=(.+)" | ForEach-Object { $_.Matches.Groups[1].Value }
    if ($n8nUrl -match "lehana") {
        Write-Host "  ✓ Using PRODUCTION n8n: n8n.backend.lehana.in" -ForegroundColor Green
    } else {
        Write-Host "  ⚠ Using LOCAL n8n: localhost:5678" -ForegroundColor Yellow
    }
}
Write-Host ""
Write-Host "Next steps:" -ForegroundColor Yellow
Write-Host "  1. Generate initial questions:" -ForegroundColor White
Write-Host "     npm run scheduler -- --run-now" -ForegroundColor Gray
Write-Host ""
Write-Host "  2. Test the system:" -ForegroundColor White
Write-Host "     .\test-e2e.ps1" -ForegroundColor Gray
Write-Host ""
Write-Host "  3. Open Android Studio and run the app" -ForegroundColor White
Write-Host ""
Write-Host "📚 Documentation:" -ForegroundColor Cyan
Write-Host "  - Complete Guide: docs\COMPLETE_FLOW.md" -ForegroundColor White
Write-Host "  - n8n Setup: docs\N8N_SETUP_GUIDE.md" -ForegroundColor White
Write-Host "  - Android Setup: docs\ANDROID_APP_SETUP.md" -ForegroundColor White
Write-Host ""
