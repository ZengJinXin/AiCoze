@echo off
chcp 65001 >nul
echo === 1) 直连后端健康（9092 /api/health）===
curl -s -o NUL -w "HTTP %%{http_code}\n" http://127.0.0.1:9092/api/health
curl -s http://127.0.0.1:9092/api/health
echo.

echo === 2) 经 Nginx 9090 的 API 代理（/aicoze-svc/health -^> /api/health）===
curl -s -o NUL -w "HTTP %%{http_code}\n" http://127.0.0.1:9090/aicoze-svc/health
curl -s http://127.0.0.1:9090/aicoze-svc/health
echo.

echo === 2b) CORS 预检（Origin :9090；若 403 说明后端未放行该源，需更新 WebConfig 并重启后端）===
curl -s -o NUL -w "HTTP %%{http_code}\n" -X OPTIONS "http://127.0.0.1:9090/aicoze-svc/agents" -H "Origin: http://127.0.0.1:9090" -H "Access-Control-Request-Method: GET"
echo.

echo === 3) 经 Nginx 9090 的前端根（应返回 HTML）===
curl -s -o NUL -w "HTTP %%{http_code}\n" http://127.0.0.1:9090/aicoze/
echo.

echo 若 2) 为 404 且 error.log 出现 nginx/html/aicoze，说明 Nginx 未加载新 location，请以管理员重启 nginx 服务。
echo 本机若无 curl，可用浏览器打开 http://127.0.0.1:9090/aicoze/ 与 .../aicoze-svc/health 自测。
pause
