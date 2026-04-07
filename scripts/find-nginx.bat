@echo off
chcp 65001 >nul
echo === 常见 Nginx 安装路径 ===
if exist "D:\nginx\nginx.exe" echo [存在] D:\nginx\nginx.exe
if exist "C:\nginx\nginx.exe" echo [存在] C:\nginx\nginx.exe
if exist "D:\tools\nginx\nginx.exe" echo [存在] D:\tools\nginx\nginx.exe
if exist "C:\Program Files\nginx\nginx.exe" echo [存在] C:\Program Files\nginx\nginx.exe

echo.
echo === where nginx（若在 PATH 中）===
where nginx 2>nul
if errorlevel 1 echo 未在 PATH 中找到 nginx.exe

echo.
echo 配置文件一般为 conf\nginx.conf，修改后执行 nginx -s reload
pause
