@echo off
echo ============================================
echo   Starting Homexa Website (Demo Profile)
echo   URL: http://localhost:8080/
echo ============================================
echo.
java -version >nul 2>&1
if errorlevel 1 (
    echo ERROR: Java 21 is required to run Homexa.
    echo Please install Java 21 LTS from https://adoptium.net/
    pause
    exit /b 1
)
cd /d "%~dp0"
java -jar target\homexa-1.0.0.jar --spring.profiles.active=demo
pause
