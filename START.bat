@echo off
setlocal
cd /d "%~dp0"
where java >nul 2>&1
if errorlevel 1 (
 echo Install Java 17 or newer, then reopen VS Code.
 pause
 exit /b 1
)
echo Wait for "Started SpendSense", then visit http://127.0.0.1:8080
echo Press Ctrl+C to stop.
java -jar SpendSense.jar
if errorlevel 1 pause
