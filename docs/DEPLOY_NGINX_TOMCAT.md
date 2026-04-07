# AiCoze 部署说明（Nginx + Tomcat 静态 + Spring Boot）

## 1. 约定

| 项目 | 说明 |
|------|------|
| 前端构建目录 | **`frontend/aicoze/`**（不再使用 `dist`），拷贝到 **`%TOMCAT_HOME%\webapps\aicoze\`** |
| 页面访问路径 | **`https://你的域名/aicoze/`**（由 `VITE_PUBLIC_BASE=/aicoze/` 决定） |
| 后端 API（对外） | **`/aicoze-svc/`**（避免与 Nginx 上已有 **`/api`** 冲突） |
| 后端实际路径 | Spring Boot 仍为 **`/api/*`**（默认 **9092**），由 Nginx 把 `/aicoze-svc/` 转成 `/api/` |
| 本机集成示例 | Nginx **`D:\Program Files\nginx`**，在 **`conf\smartqa_9090.conf`** 的 **`listen 9090`** 的 `server {}` 内增加 **`/aicoze/`** 与 **`/aicoze-svc/`** 两段 `location`（可与 Smart QA 共存）；完整片段见 **`deploy/smartqa_9090_aicoze_snippet.conf`** |

本机未检测到固定 Nginx 安装路径时，可在资源管理器中搜索 **`nginx.exe`**，或运行仓库内 **`scripts\find-nginx.bat`** 查看常见路径与 `where` 结果。

## 2. 前置条件

- JDK 8+、Maven、Node.js 18+
- MySQL，库名 `aicoze`（可用 `backend/sql/init.sql`）
- Tomcat 9/10（仅用于托管 **`webapps\aicoze`** 静态资源时可与下文 Nginx 二选一组合）
- Nginx（反向代理 + 建议由 Nginx 做 SPA 回退）

## 3. 构建前端

```bat
cd /d 项目根目录
scripts\build-frontend.bat
```

生成物在 **`frontend\aicoze\`**（含 `index.html`、`assets/`）。

## 4. 部署到 Tomcat

1. 停止 Tomcat。  
2. 删除或备份旧目录 **`%TOMCAT_HOME%\webapps\aicoze`**。  
3. 将 **`frontend\aicoze`** 整个文件夹复制为 **`%TOMCAT_HOME%\webapps\aicoze`**。  

或使用：

```bat
set TOMCAT_HOME=D:\apache-tomcat-10.1.xx
scripts\copy-frontend-to-tomcat.bat
```

## 5. 启动 Spring Boot 后端

默认端口 **9092**（见 `application.yml`）。生产建议使用 jar 或 Windows 服务；开发可用：

```bat
scripts\start-aicoze-backend.bat
```

请配置环境变量 **`DEEPSEEK_API_KEY`**、数据库账号等（勿把密钥写进仓库）。

## 6. Nginx 配置片段

将下列内容合并进你的 **`nginx.conf`** 中 `server { ... }`（路径按本机修改）；可直接参考仓库内 **`deploy/smartqa_9090_aicoze_snippet.conf`** 中的两段 `location`。

### 6.1 API：`/aicoze-svc/` → 后端 `/api/`

```nginx
location /aicoze-svc/ {
    proxy_pass http://127.0.0.1:9092/api/;
    proxy_http_version 1.1;
    proxy_set_header Host $host;
    proxy_set_header X-Real-IP $remote_addr;
    proxy_set_header X-Forwarded-For $proxy_add_x_forwarded_for;
    proxy_set_header X-Forwarded-Proto $scheme;
    proxy_read_timeout 120s;
}
```

说明：浏览器请求 **`/aicoze-svc/agents`** 会被转发为 **`http://127.0.0.1:9092/api/agents`**。

### 6.2 静态 + Vue History（推荐由 Nginx 直出 `webapps` 下文件）

Tomcat 默认对 **`/aicoze/settings`** 这类前端路由会 404，建议在 **Nginx** 对静态目录使用 **`try_files`**（`TOMCAT_WEBAPPS` 改为你的路径，注意 Windows 下建议用正斜杠）：

```nginx
location /aicoze/ {
    root   D:/apache-tomcat-10.1.xx/webapps;
    try_files $uri $uri/ /aicoze/index.html;
}
```

此时浏览器访问 **`/aicoze/`** 由 Nginx 读磁盘上的 **`webapps/aicoze/index.html`**，可不经过 Tomcat HTTP 端口。

### 6.3 若必须通过 Tomcat 端口访问静态

可让 Nginx **`proxy_pass`** 到 **`http://127.0.0.1:8080/aicoze/`**，仍需为 SPA 配置 **Tomcat RewriteValve** 或继续用 Nginx 对 **`/aicoze/`** 使用上面的 **`try_files`** 直出磁盘（更简单）。

## 7. 校验

1. 浏览器打开 **`http(s)://域名/aicoze/`**，应出现智能体页。  
2. 打开开发者工具 → Network，接口应以 **`/aicoze-svc/`** 开头且返回 200。  
3. 直接访问 **`http://127.0.0.1:9092/api/health`** 应 `{"status":"UP"}`。经 Nginx 时用 **`http://127.0.0.1:9090/aicoze-svc/health`**（若已配置 `/aicoze-svc/`）。

## 8. 开启 API Key 鉴权时

若 `aicoze.security.enabled=true`，浏览器请求需在 Nginx 层注入头，或由前端扩展（一般内网控制台可保持关闭）。过滤器仍只认后端路径 **`/api/...`**，与对外前缀无关。

## 9. 脚本一览（项目根目录 `scripts\`）

| 脚本 | 作用 |
|------|------|
| `build-frontend.bat` | 安装依赖（如需）并 `npm run build` |
| `copy-frontend-to-tomcat.bat` | 将 `frontend\aicoze` 复制到 `%TOMCAT_HOME%\webapps\aicoze` |
| `start-aicoze-backend.bat` | 进入 `backend` 执行 `mvn spring-boot:run` |
| `find-nginx.bat` | 列出常见 Nginx 路径与 `where nginx` |
| `restart-nginx-as-admin.bat` | **右键以管理员运行**：`net stop nginx` + `net start nginx`，用于加载新 `location`（服务模式下勿依赖普通用户的 `nginx -s reload`） |
| `build-and-deploy-to-tomcat.bat` | 连续执行构建 + 复制到 `%TOMCAT_HOME%\webapps\aicoze` |
| `verify-aicoze-stack.bat` | 检查 9092 健康、9090 静态与 API 代理是否可用（需已改配置并重启 Nginx 服务） |

修改对外路径或 API 前缀时，同步改 **`frontend/.env.production`** 中的 **`VITE_PUBLIC_BASE`**、**`VITE_API_BASE`**，并重新执行 **`build-frontend.bat`**。

## 10. Windows 下 Nginx 服务与本机验证说明

### 10.1 POST / 简报返回 403（非 Nginx 未代理）

若 **`GET /aicoze-svc/agents` 正常** 而 **`POST .../news-digest` 为 403**，多为 **Spring CORS**：浏览器请求带 **`Origin: http://127.0.0.1:9090`**（或经网关的其它源）时，后端仅允许 Vite 开发端口会校验失败。当前仓库 **`WebConfig`** 已对 **`http://localhost:*`、`http://127.0.0.1:*`** 放行；公网 **`https://域名`** 访问时需在 **`WebConfig`** 中补充对应源。若仍 403，请**重启后端**并看响应体是 Spring 的 JSON 还是 Nginx 纯文本。

### 10.2 服务与 reload

- 若 Nginx 以 **Windows 服务**（如服务名 **`nginx`**）运行，普通用户执行 **`nginx -s reload`** 可能出现 **`OpenEvent ... Access is denied`**，**配置不会生效**。
- **处理方式（任选其一）**：以**管理员**打开 PowerShell / CMD，执行 **`nginx -t`** 后 **`Restart-Service nginx`**，或 **`net stop nginx`** 再 **`net start nginx`**。
- 配置生效后，`logs\error.log` 中不应再出现把 `/aicoze/` 解析到 **`nginx/html/aicoze`** 的路径；静态应由 **`root .../webapps`** 提供，`/aicoze-svc/` 应走 **`proxy_pass`** 到 9092。
- 修改配置后已将 AiCoze 两段 **`location` 内联进 `smartqa_9090.conf`**（与单独 `include` 等价），便于排查；更新本机配置后**务必重启服务**。
