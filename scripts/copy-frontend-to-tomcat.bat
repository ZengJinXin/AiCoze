@echo off
chcp 65001 >nul
setlocal
if "%TOMCAT_HOME%"=="" (
  echo 请先设置环境变量 TOMCAT_HOME，例如：
  echo   set TOMCAT_HOME=D:\apache-tomcat-10.1.xx
  exit /b 1
)

set "SRC=%~dp0..\frontend\aicoze"
set "DST=%TOMCAT_HOME%\webapps\aicoze"

if not exist "%SRC%\index.html" (
  echo 未找到 %SRC%\index.html，请先运行 build-frontend.bat
  exit /b 1
)

echo 源: %SRC%
echo 目标: %DST%
echo 将删除旧目录并复制新版本 ...
if exist "%DST%" rd /s /q "%DST%"
xcopy "%SRC%" "%DST%\" /E /I /Y
if errorlevel 1 exit /b 1

echo 完成。请重启 Tomcat（若仅用 Nginx 读 webapps 磁盘则 reload nginx 即可）。
endlocal
exit /b 0
