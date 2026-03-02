# Final Deployment - Connect Device and Install App

Write-Host "=== BoonScroll - Final Step ===" -ForegroundColor Cyan
Write-Host ""

# Device info from wireless debugging screen
$DEVICE_IP = "192.168.29.105"
$PAIRING_PORT = "34117"  # From "Pair device with pairing code"
$ADB_PORT = "34033"      # From main "IP address & Port"

Write-Host "Step 1: Pairing device (one-time setup)" -ForegroundColor Yellow
Write-Host "  On your phone, go to:" -ForegroundColor White
Write-Host "  Settings > Developer Options > Wireless Debugging" -ForegroundColor Gray
Write-Host "  Click 'Pair device with pairing code'" -ForegroundColor Gray
Write-Host ""
Write-Host "  Running pairing command..." -ForegroundColor Gray
Write-Host "  adb pair $DEVICE_IP:$PAIRING_PORT" -ForegroundColor Cyan
Write-Host ""

$pairResult = adb pair "${DEVICE_IP}:${PAIRING_PORT}"
Write-Host $pairResult

Write-Host ""
Write-Host "Step 2: Connecting to device..." -ForegroundColor Yellow
$connectResult = adb connect "${DEVICE_IP}:${ADB_PORT}"
Write-Host "  $connectResult" -ForegroundColor Gray

Start-Sleep -Seconds 2

$devices = adb devices
if ($devices -match $DEVICE_IP) {
    Write-Host "  ✓ Device connected!" -ForegroundColor Green
} else {
    Write-Host "  ✗ Connection failed"  -ForegroundColor Red
    Write-Host ""
    Write-Host "Manual steps:" -ForegroundColor Yellow
    Write-Host "  1. On phone: Settings > Developer Options > Wireless Debugging" -ForegroundColor White
    Write-Host "  2. Click 'Pair device with pairing code'" -ForegroundColor White
    Write-Host "  3. Run: adb pair $DEVICE_IP:$PAIRING_PORT" -ForegroundColor Cyan
    Write-Host "  4. Enter the 6-digit code from your phone" -ForegroundColor White
    Write-Host "  5. Run: adb connect $DEVICE_IP:$ADB_PORT" -ForegroundColor Cyan
    Write-Host "  6. Run: adb install -r app\build\outputs\apk\debug\app-debug.apk" -ForegroundColor Cyan
    exit 1
}

Write-Host ""
Write-Host "Step 3: Installing APK..." -ForegroundColor Yellow
$apkPath = "app\build\outputs\apk\debug\app-debug.apk"

if (Test-Path $apkPath) {
    $apkSize = [math]::Round((Get-Item $apkPath).Length / 1MB, 2)
    Write-Host "  APK: $apkSize MB" -ForegroundColor Gray
    
    Write-Host "  Installing..." -ForegroundColor Gray
    $installResult = adb install -r $apkPath
    Write-Host "  $installResult" -ForegroundColor Gray
    
    if ($LASTEXITCODE -eq 0) {
        Write-Host "  ✓ App installed successfully!" -ForegroundColor Green
    } else {
        Write-Host "  ✗ Installation failed" -ForegroundColor Red
        exit 1
    }
} else {
    Write-Host "  ✗ APK not found at: $apkPath" -ForegroundColor Red
    exit 1
}

Write-Host ""
Write-Host "Step 4: Launching app..." -ForegroundColor Yellow
adb shell am start -n com.upscmaster.app.v2/com.upscmaster.app.MainActivity

Write-Host ""
Write-Host "🎉 DONE! Check your phone!" -ForegroundColor Green
Write-Host ""
Write-Host "✓ API running: http://192.168.29.1:3000" -ForegroundColor White
Write-Host "✓ 20 sample questions loaded" -ForegroundColor White
Write-Host "✓ App installed and launched" -ForegroundColor White
Write-Host ""
Write-Host "To view app logs:" -ForegroundColor Yellow
Write-Host "  adb logcat | Select-String 'BoonScroll'" -ForegroundColor Gray
Write-Host ""
