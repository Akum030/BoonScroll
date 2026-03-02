# BoonScroll Complete Setup and Deploy
Write-Host "=== BoonScroll Setup and Deploy ===" -ForegroundColor Cyan
Write-Host ""

#Step 1: Start Docker Services
Write-Host "[1/6] Starting Docker services..." -ForegroundColor Yellow
Set-Location "C:\Users\Imart\PersonalProjects\BoonScroll\backend\boonscroll-api"
docker compose up -d
Start-Sleep -Seconds 25
Write-Host "  Services started" -ForegroundColor Green

# Step 2: Start API
Write-Host "[2/6] Starting API server..." -ForegroundColor Yellow
$apiJob = Start-Job -ScriptBlock {
    Set-Location "C:\Users\Imart\PersonalProjects\BoonScroll\backend\boonscroll-api"
    npm run dev
}
Start-Sleep -Seconds 15
Write-Host "  API starting (Job: $($apiJob.Id))" -ForegroundColor Green

# Step 3: Generate Questions
Write-Host "[3/6 Generating questions via n8n..." -ForegroundColor Yellow
Write-Host "  This may take 2-3 minutes..." -ForegroundColor Gray
npm run scheduler -- --run-now
Write-Host "  Questions generated" -ForegroundColor Green

# Step 4: Build APK
Write-Host "[4/6] Building APK..." -ForegroundColor Yellow
Set-Location "C:\Users\Imart\PersonalProjects\BoonScroll"
.\gradlew assembleDebug
Write-Host "  APK built successfully" -ForegroundColor Green

# Step 5: Check Device Connection
Write-Host "[5/6] Checking device connection..." -ForegroundColor Yellow
$devices = adb devices
if ($devices -match "192.168.29.105") {
    Write-Host "  Device connected" -ForegroundColor Green
} else {
    Write-Host "  Device not connected -pairing needed" -ForegroundColor Yellow
    Write-Host ""
    Write-Host "  Please run these commands:" -ForegroundColor White
    Write-Host "  1. adb pair 192.168.29.105:34117" -ForegroundColor Cyan
    Write-Host "  2. Enter pairing code from your phone" -ForegroundColor Gray
    Write-Host "  3. adb connect 192.168.29.105:34033" -ForegroundColor Cyan
    Write-Host "  4. adb install -r app\build\outputs\apk\debug\app-debug.apk" -ForegroundColor Cyan
    Write-Host ""
    exit 0
}

# Step 6: Install APK
Write-Host "[6/6] Installing APK on device..." -ForegroundColor Yellow
adb install -r "app\build\outputs\apk\debug\app-debug.apk"
Write-Host "  App installed" -ForegroundColor Green

Write-Host ""
Write-Host "=== Setup Complete ===" -ForegroundColor Cyan
Write-Host "  Backend running on port 3000" -ForegroundColor White
Write-Host "  App installed on Pixel 6a" -ForegroundColor White
Write-Host ""
Write-Host "Launch app on device manually or run:" -ForegroundColor Yellow
Write-Host "  adb shell am start -n com.upscmaster.app/.MainActivity" -ForegroundColor Cyan
Write-Host ""
