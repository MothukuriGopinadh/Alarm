@echo off
REM StepWake - Quick Setup Helper
REM This script helps you prepare to run the Android app

echo.
echo ========================================
echo   StepWake Android App - Setup Helper
echo ========================================
echo.

REM Check if Android Studio is installed
echo Checking for Android Studio...
if exist "C:\Program Files\Android\Android Studio\bin\studio.exe" (
    echo ✓ Android Studio found!
    echo.
    echo Would you like to open Android Studio now?
    echo Press Y for Yes, any other key for No
    set /p choice=
    if /i "%choice%"=="Y" (
        start "" "C:\Program Files\Android\Android Studio\bin\studio.exe"
        echo Opening Android Studio...
        timeout /t 3
    )
) else if exist "C:\Program Files (x86)\Android\Android Studio\bin\studio.exe" (
    echo ✓ Android Studio found!
    echo.
    echo Would you like to open Android Studio now?
    echo Press Y for Yes, any other key for No
    set /p choice=
    if /i "%choice%"=="Y" (
        start "" "C:\Program Files (x86)\Android\Android Studio\bin\studio.exe"
        echo Opening Android Studio...
        timeout /t 3
    )
) else (
    echo ✗ Android Studio not found
    echo.
    echo Please install Android Studio first:
    echo https://developer.android.com/studio
    echo.
    pause
    start "" "https://developer.android.com/studio"
    exit /b 1
)

echo.
echo ========================================
echo   Next Steps:
echo ========================================
echo.
echo 1. In Android Studio:
echo    File → Open → Navigate to this folder
echo    C:\Users\mothu\OneDrive\Desktop\stepwake\stepwake
echo.
echo 2. Wait for Gradle sync to complete
echo.
echo 3. Connect your Android phone via USB
echo    (or use Android Emulator)
echo.
echo 4. Click the green ▶ Run button
echo.
echo 5. Select your device and click OK
echo.
echo 6. App will install and run!
echo.
echo ========================================
echo.
pause
