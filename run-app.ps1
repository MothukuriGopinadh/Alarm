# StepWake Android App - PowerShell Helper
# This script helps you run the Android app

Write-Host "`n" -ForegroundColor Green
Write-Host "╔════════════════════════════════════════════╗" -ForegroundColor Cyan
Write-Host "║   StepWake Android App - Setup Helper      ║" -ForegroundColor Cyan
Write-Host "╚════════════════════════════════════════════╝" -ForegroundColor Cyan
Write-Host "`n"

# Check if Android Studio is installed
Write-Host "Checking for Android Studio..." -ForegroundColor Yellow

$androidStudioPaths = @(
    "C:\Program Files\Android\Android Studio\bin\studio.exe",
    "C:\Program Files (x86)\Android\Android Studio\bin\studio.exe",
    "C:\Android\Android Studio\bin\studio.exe"
)

$studioFound = $false
$studioPath = ""

foreach ($path in $androidStudioPaths) {
    if (Test-Path $path) {
        $studioFound = $true
        $studioPath = $path
        break
    }
}

if ($studioFound) {
    Write-Host "✓ Android Studio found at: $studioPath" -ForegroundColor Green
    Write-Host "`n"
    
    $response = Read-Host "Would you like to open Android Studio now? (Y/N)"
    if ($response -eq "Y" -or $response -eq "y") {
        Write-Host "Opening Android Studio..." -ForegroundColor Green
        & $studioPath
    }
} else {
    Write-Host "✗ Android Studio not found" -ForegroundColor Red
    Write-Host "`n"
    Write-Host "Please install Android Studio:" -ForegroundColor Yellow
    Write-Host "https://developer.android.com/studio" -ForegroundColor Cyan
    Write-Host "`n"
    
    $response = Read-Host "Would you like to open the download page now? (Y/N)"
    if ($response -eq "Y" -or $response -eq "y") {
        Start-Process "https://developer.android.com/studio"
    }
    exit
}

Write-Host "`n"
Write-Host "╔════════════════════════════════════════════╗" -ForegroundColor Cyan
Write-Host "║          NEXT STEPS                        ║" -ForegroundColor Cyan
Write-Host "╚════════════════════════════════════════════╝" -ForegroundColor Cyan
Write-Host "`n"

Write-Host "1. In Android Studio:" -ForegroundColor Green
Write-Host "   File → Open" -ForegroundColor White
Write-Host "   Navigate to:" -ForegroundColor White
Write-Host "   C:\Users\mothu\OneDrive\Desktop\stepwake\stepwake" -ForegroundColor Cyan
Write-Host "`n"

Write-Host "2. Wait for Gradle sync to complete" -ForegroundColor Green
Write-Host "   (Look for 'Gradle build successful' message)" -ForegroundColor White
Write-Host "`n"

Write-Host "3. Connect your Android phone via USB" -ForegroundColor Green
Write-Host "   OR use Android Emulator" -ForegroundColor White
Write-Host "`n"

Write-Host "4. Click the green ▶ Run button" -ForegroundColor Green
Write-Host "   OR press Shift+F10" -ForegroundColor White
Write-Host "`n"

Write-Host "5. Select your device and click OK" -ForegroundColor Green
Write-Host "`n"

Write-Host "6. App will install and run! 🎉" -ForegroundColor Green
Write-Host "`n"

Write-Host "═════════════════════════════════════════════" -ForegroundColor Cyan
Write-Host "`n"

Write-Host "For detailed setup guide, read:" -ForegroundColor Yellow
Write-Host "SETUP_GUIDE.md" -ForegroundColor Cyan
Write-Host "`n"

Write-Host "For quick start guide, read:" -ForegroundColor Yellow
Write-Host "GETTING_STARTED.md" -ForegroundColor Cyan
Write-Host "`n"
