@echo off
cd /d "%~dp0"
call gradlew.bat --version
if errorlevel 1 echo Initialization failed. Check Java 17 and Internet access.
pause
