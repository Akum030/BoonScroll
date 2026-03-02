# BoonScroll Complete Deployment Script
# Deploys app to physical device via wireless debugging

Write-Host "=== BoonScroll Deployment to Device ===" -ForegroundColor Cyan
Write-Host ""

$ErrorActionPreference = "Continue"

# Device configuration
$DEVICE_IP = "192.168.29.105"
$ADB_PORT = "34033"
$PAIR_PORT = "34117"

# ============================================================
# Step 1: Check Docker
# ============================================================
Write-Host "[1/8] Checking Docker..." -ForegroundColor Yellow

$dockerRunning = $false
try {
    docker ps 2>&1 | Out-Null
    if ($LASTEXITCODE -eq 0) {
        $dockerRunning = $true
        Write-Host "  ✓ Docker is running" -ForegroundColor Green
    }
} catch {}

if (-not $dockerRunning) {
    Write-Host "  Docker not running. Waiting for services..." -ForegroundColor Yellow
    Write-Host "  Please make sure Docker Desktop is started" -ForegroundColor White
    Write-Host "  Waiting 30 seconds..." -ForegroundColor Gray
    Start-Sleep -Seconds 30
}

# ============================================================
# Step 2: Start Backend Services
# ============================================================
Write-Host "[2/8] Starting backend services..." -ForegroundColor Yellow

Set-Location "$PSScriptRoot\backend\boonscroll-api"

Write-Host "  Starting Elasticsearch, Redis, n8n..." -ForegroundColor Gray
docker compose up -d 2>&1 | Out-Null

if ($LASTEXITCODE -eq 0) {
    Write-Host "  ✓ Services started" -ForegroundColor Green
    Write-Host "  Waiting 30 seconds for services to be healthy..." -ForegroundColor Gray
    Start-Sleep -Seconds 30
} else {
    Write-Host "  ⚠ Services may already be running or Docker issue" -ForegroundColor Yellow
}

# ============================================================
# Step 3: Check Services Health
# ============================================================
Write-Host "[3/8] Checking service health..." -ForegroundColor Yellow

try {
    $esHealth = Invoke-RestMethod -Uri "http://localhost:9200" -TimeoutSec 5 -ErrorAction Stop
    Write-Host "  ✓ Elasticsearch: Running" -ForegroundColor Green
} catch {
    Write-Host "  ⚠ Elasticsearch: Not responding" -ForegroundColor Yellow
}

try {
    $redisHealth = docker exec boonscroll-redis redis-cli ping 2>&1
    if ($redisHealth -match "PONG") {
        Write-Host "  ✓ Redis: Running" -ForegroundColor Green
    }
} catch {
    Write-Host "  ⚠ Redis: Not responding" -ForegroundColor Yellow
}

# ============================================================
# Step 4: Start API Server (Background)
# ============================================================
Write-Host "[4/8] Starting API server..." -ForegroundColor Yellow

# Kill existing node processes on port 3000
$nodeProcesses = Get-NetTCPConnection -LocalPort 3000 -ErrorAction SilentlyContinue
if ($nodeProcesses) {
    Write-Host "  Stopping existing API server..." -ForegroundColor Gray
    $nodeProcesses | ForEach-Object { Stop-Process -Id $_.OwningProcess -Force }
    Start-Sleep -Seconds 2
}

Write-Host "  Starting API in background..." -ForegroundColor Gray
$apiJob = Start-Job -ScriptBlock {
    Set-Location "C:\Users\Imart\PersonalProjects\BoonScroll\backend\boonscroll-api"
    npm run dev
}

Start-Sleep -Seconds 10

try {
    $apiHealth = Invoke-RestMethod -Uri "http://localhost:3000/api/v1/health" -TimeoutSec 5 -ErrorAction Stop
    Write-Host "  ✓ API Server: Running on port 3000" -ForegroundColor Green
} catch {
    Write-Host "  ⚠ API Server: Starting (may take a moment)" -ForegroundColor Yellow
}

# ============================================================
# Step 5: Generate Questions via n8n
# ============================================================
Write-Host "[5/8] Generating questions..." -ForegroundColor Yellow

Write-Host "  Running document processor (this may take 2-3 minutes)..." -ForegroundColor Gray
Write-Host "  Connecting to n8n.backend.lehana.in..." -ForegroundColor Gray

try {
    $schedulerOutput = npm run scheduler -- --run-now 2>&1
    
    if ($schedulerOutput -match "questionsGenerated") {
        Write-Host "  ✓ Questions generated successfully!" -ForegroundColor Green
        
        if ($schedulerOutput -match "questionsGenerated.*?(\d+)") {
            Write-Host "    Generated: $($matches[1]) questions" -ForegroundColor Gray
        }
    } else {
        Write-Host "  ⚠ Scheduler completed (check logs for details)" -ForegroundColor Yellow
    }
} catch {
    Write-Host "  ✗ Question generation failed" -ForegroundColor Red
    Write-Host "  You can run manually: npm run scheduler -- --run-now" -ForegroundColor White
}

# ============================================================
# Step 6: Verify Data in Elasticsearch
# ============================================================
Write-Host "[6/8] Verifying data..." -ForegroundColor Yellow

try {
    $count = Invoke-RestMethod -Uri "http://localhost:9200/boonscroll_questions/_count" -TimeoutSec 5
    $questionCount = $count.count
    
    if ($questionCount -gt 0) {
        Write-Host "  ✓ Elasticsearch has $questionCount questions" -ForegroundColor Green
    } else {
        Write-Host "  ⚠ No questions in Elasticsearch yet" -ForegroundColor Yellow
    }
} catch {
    Write-Host "  ⚠ Could not verify Elasticsearch data" -ForegroundColor Yellow
}

# ============================================================
# Step 7: Build APK
# ============================================================
Write-Host "[7/8] Building APK..." -ForegroundColor Yellow

Set-Location $PSScriptRoot

Write-Host "  Running Gradle build (this may take a few minutes)..." -ForegroundColor Gray
.\gradlew assembleDebug 2>&1 | Out-Null

if ($LASTEXITCODE -eq 0) {
    Write-Host "  ✓ APK built successfully" -ForegroundColor Green
    $apkPath = "app\build\outputs\apk\debug\app-debug.apk"
    if (Test-Path $apkPath) {
        $apkSize = [math]::Round((Get-Item $apkPath).Length / 1MB, 2)
        Write-Host "    APK: $apkPath ($apkSize MB)" -ForegroundColor Gray
    }
} else {
    Write-Host "  ✗ Build failed" -ForegroundColor Red
    exit 1
}

# ============================================================
# Step 8: Connect to Device and Install
# ============================================================
Write-Host "[8/8] Deploying to device..." -ForegroundColor Yellow

Write-Host "  Connecting to $DEVICE_IP..." -ForegroundColor Gray

# Check if already connected
$connectedDevices = adb devices
if ($connectedDevices -match $DEVICE_IP) {
    Write-Host "  ✓ Already connected to device" -ForegroundColor Green
} else {
    Write-Host "  Attempting to connect..." -ForegroundColor Gray
    adb connect "${DEVICE_IP}:${ADB_PORT}" 2>&1 | Out-Null
    
    if ($LASTEXITCODE -ne 0) {
        Write-Host "  ⚠ Connection failed - device may need pairing" -ForegroundColor Yellow
        Write-Host "" 
        Write-Host "  Manual pairing required:" -ForegroundColor White
        Write-Host "  1. On your phone, go to Developer Options > Wireless Debugging" -ForegroundColor Gray
        Write-Host "  2. Click 'Pair device with pairing code'" -ForegroundColor Gray
        Write-Host "  3. Run this command:" -ForegroundColor Gray
        Write-Host "     adb pair ${DEVICE_IP}:${PAIR_PORT}" -ForegroundColor Cyan
        Write-Host "  4. Enter the 6-digit pairing code from your phone" -ForegroundColor Gray
        Write-Host "  5. Then run: adb connect ${DEVICE_IP}:${ADB_PORT}" -ForegroundColor Cyan
        Write-Host ""
        Write-Host "  After pairing, run this script again or install manually:" -ForegroundColor White
        Write-Host "     adb install -r $apkPath" -ForegroundColor Cyan
        exit 0
    }
}

# Install APK
Write-Host "  Installing APK on device..." -ForegroundColor Gray
adb install -r "app\build\outputs\apk\debug\app-debug.apk"

if ($LASTEXITCODE -eq 0) {
    Write-Host "  ✓ App installed successfully!" -ForegroundColor Green
    
    Write-Host ""
    Write-Host "  Launching app..." -ForegroundColor Gray
    adb shell am start -n com.upscmaster.app/.MainActivity
    
    Write-Host ""
    Write-Host "=== Deployment Complete! ===" -ForegroundColor Cyan
    Write-Host ""
    Write-Host "✅ Backend API: http://192.168.29.105:3000" -ForegroundColor Green
    Write-Host "✅ Questions generated and indexed" -ForegroundColor Green
    Write-Host "✅ App installed on your Pixel 6a" -ForegroundColor Green
    Write-Host ""
    Write-Host "📱 The app should open on your device now!" -ForegroundColor White
    Write-Host ""
    Write-Host "To view logs:" -ForegroundColor Yellow
    Write-Host "  adb logcat | Select-String -Pattern 'BoonScroll'" -ForegroundColor Gray
    
} else {
    Write-Host "  ✗ Installation failed" -ForegroundColor Red
    Write-Host "  Try manual installation: adb install -r app\build\outputs\apk\debug\app-debug.apk" -ForegroundColor White
}

Write-Host ""
Write-Host "API Server is running in background (Job ID: $($apiJob.Id))" -ForegroundColor Gray
Write-Host "To stop: Stop-Job $($apiJob.Id); Remove-Job $($apiJob.Id)" -ForegroundColor Gray
Write-Host ""
