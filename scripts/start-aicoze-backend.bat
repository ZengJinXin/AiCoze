@echo off
setlocal EnableExtensions

set "JDK8_HOME=C:\Program Files\Java\jdk1.8.0_333"
where javac >nul 2>&1
if errorlevel 1 (
  if exist "%JDK8_HOME%\bin\javac.exe" (
    set "JAVA_HOME=%JDK8_HOME%"
    set "PATH=%JAVA_HOME%\bin;%PATH%"
    echo [INFO] JAVA_HOME set to "%JDK8_HOME%".
  ) else (
    echo [WARN] javac not found, and default JDK path does not exist: "%JDK8_HOME%".
  )
)

pushd "%~dp0..\backend" || (
  echo [ERROR] Backend directory not found: "%~dp0..\backend"
  pause
  exit /b 1
)

if "%DEEPSEEK_API_KEY%"=="" (
  echo [WARN] DEEPSEEK_API_KEY is empty. Some LLM features may be unavailable.
)

echo [AiCoze] Starting backend on port 9092. Press Ctrl+C to stop.
call mvn -f pom.xml spring-boot:run
set "EXIT_CODE=%ERRORLEVEL%"

popd

if not "%EXIT_CODE%"=="0" (
  echo [ERROR] Backend exited with code %EXIT_CODE%.
  pause
)

endlocal & exit /b %EXIT_CODE%
