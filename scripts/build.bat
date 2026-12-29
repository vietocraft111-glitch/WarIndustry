@echo off
cd /d "%~dp0.."
call gradlew.bat clean build
if errorlevel 1 (
  echo BUILD FAILED
) else (
  echo OK: build\libs\WarIndustry.jar
)
pause
