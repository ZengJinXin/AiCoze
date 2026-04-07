@echo off
chcp 65001 >nul
setlocal
cd /d "%~dp0..\frontend"

if not exist "node_modules\" (
  echo [AiCoze] 正在 npm install ...
  call npm install
  if errorlevel 1 exit /b 1
)

echo [AiCoze] 正在生产构建（输出目录 aicoze，API 前缀见 .env.production）...
call npm run build
if errorlevel 1 exit /b 1

echo.
echo 完成：静态文件在 frontend\aicoze\
echo 下一步：运行 copy-frontend-to-tomcat.bat 或手动复制到 %%TOMCAT_HOME%%\webapps\aicoze
endlocal
exit /b 0
