# ADB Wireless Pairing Script
$pairingCode = "629713"
$pairingPort = "35677"
$deviceIP = "192.168.29.105"

Write-Host "Pairing with $deviceIP`:$pairingPort using code: $pairingCode" -ForegroundColor Cyan

# Start the pairing process
$process = Start-Process -FilePath "adb" -ArgumentList "pair", "$deviceIP`:$pairingPort" -NoNewWindow -PassThru -RedirectStandardInput "pair-input.txt" -RedirectStandardOutput "pair-output.txt" -RedirectStandardError "pair-error.txt"

# Write the code to input file
Start-Sleep -Milliseconds 500
Set-Content -Path "pair-input.txt" -Value $pairingCode

# Wait for process
$process.WaitForExit(10000)

# Show output
Get-Content "pair-output.txt" -ErrorAction SilentlyContinue
Get-Content "pair-error.txt" -ErrorAction SilentlyContinue

# Clean up temp files
Remove-Item "pair-input.txt", "pair-output.txt", "pair-error.txt" -ErrorAction SilentlyContinue

if ($process.ExitCode -eq 0) {
    Write-Host "`n✅ Pairing successful!" -ForegroundColor Green
    Write-Host "Now connecting to device..." -ForegroundColor Cyan
    adb connect "$deviceIP`:34033"
} else {
    Write-Host "`n❌ Pairing failed. Exit code: $($process.ExitCode)" -ForegroundColor Red
}
