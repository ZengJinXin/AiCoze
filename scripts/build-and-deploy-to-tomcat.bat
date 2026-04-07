@echo off
chcp 65001 >nul
call "%~dp0build-frontend.bat"
if errorlevel 1 exit /b 1
call "%~dp0copy-frontend-to-tomcat.bat"
exit /b %ERRORLEVEL%
