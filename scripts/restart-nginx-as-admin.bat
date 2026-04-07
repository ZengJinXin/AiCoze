@echo off
chcp 65001 >nul
:: 必须以「右键 → 以管理员身份运行」执行，否则 net stop/start 会拒绝访问（系统错误 5）
echo 正在以管理员方式重启 Windows 服务 nginx ...
net stop nginx
if errorlevel 1 (
  echo 停止失败：请确认已管理员运行，且服务名称为 nginx
  pause
  exit /b 1
)
net start nginx
if errorlevel 1 (
  echo 启动失败
  pause
  exit /b 1
)
echo 完成。可运行 verify-aicoze-stack.bat 或访问 http://127.0.0.1:9090/aicoze-svc/health
pause
