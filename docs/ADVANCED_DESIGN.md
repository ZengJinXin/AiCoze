# AiCoze 高级产品设计

## 1. 目标与范围

- **目标**：本地 Web 管理智能体，调用 **DeepSeek 官方** OpenAI 兼容 API 完成对话试跑、新闻简报；可选 **飞书 / 钉钉 Webhook 推送** 与 **定时任务**（对标 Coze 商单「定时新闻推送」）。
- **范围**：CRUD、试跑、简报、`news-digest` 可选 `deliverToFeishu`、按智能体开关的定时推送；不含多租户、不含真实博查商业 API（可后续接第三方搜索 Key）。

## 2. 技术架构

| 层级 | 技术 | 说明 |
|------|------|------|
| 前端 | Vue 3 + Vite + TypeScript | 配置、试跑、简报、外发勾选；开发时代理 **`/api`** → **9092**；生产构建见 **`frontend/.env.production`**（`VITE_API_BASE=/aicoze-svc` 等） |
| 后端 | Spring Boot 2.7 + Java 8 | REST、`@Scheduled`（可开关） |
| 持久化 | MySQL + JPA | `agent_config` |
| 模型 | DeepSeek 官方 | `POST {base}/v1/chat/completions`，文档：[api-docs.deepseek.com](https://api-docs.deepseek.com/zh-cn/) |
| 密钥 | 环境变量 | **`DEEPSEEK_API_KEY`**，禁止写入仓库 |

**模型映射（产品规则）**：

- 关闭「思考」：默认请求模型名 **`deepseek-chat`**（非思考 V3.2）；历史存量 `deepseek-v3.2` 等映射为 `deepseek-chat`。
- 开启「思考」：固定请求 **`deepseek-reasoner`**（与官方说明一致）。

## 3. 领域模型 `agent_config`

| 字段 | 说明 |
|------|------|
| model | 默认 `deepseek-chat` |
| enable_thinking | 为 true 时实际调用 `deepseek-reasoner` |
| news_keyword / news_keyword2 | 简报双领域关键词 |
| feishu_webhook_url | 兼容旧数据的单列 Webhook；有 `agent_feishu_target` 行后可为空 |
| agent_feishu_target | 多行：display_name（本地备注）、webhook_url、enabled、sort_order；与[飞书说明](https://open.feishu.cn/document/client-docs/bot-v3/add-custom-bot)一致——**一群一机器人一 Webhook** |
| schedule_enabled | 定时推送总开关之一（另需后端 `aicoze.scheduler.enabled=true`） |
| schedule_time_zone | IANA 时区字符串，默认 `Asia/Shanghai` |
| schedule_slots | 多时段：`timeOfDay`、`enabled`；若没有任何启用中的时段，调度器沿用旧默认 **10:00**（在智能体时区下匹配） |

## 4. API（前缀 **`/api`**，经 Nginx 时对外多为 **`/aicoze-svc/`**）

| 方法 | 路径 | 说明 |
|------|------|------|
| GET | `/api/health` | `{ "status": "UP" }` |
| | `/api/agents` … | CRUD 等 |
| POST | `/api/agents/{id}/try` | 对话试跑 |
| POST | `/api/agents/{id}/news-digest` | body 可选 `rawSnippets`、`deliverToFeishu`；响应含 `digest`、`delivered`、`deliveredCount`、`deliveryResults`（`FeishuDeliveryResultDto`：channel、targetLabel、webhookUrlMasked、success、message） |

错误体：`{ "message": "..." }`。LLM/飞书下游失败多为 **502**。

## 5. 定时任务

- `aicoze.scheduler.enabled`：总开关（默认 `false`）。
- `aicoze.scheduler.tick-ms`：扫描周期（毫秒，默认 `60000`）。实现为 **`@Scheduled` 固定间隔**（非全局 Cron 表达式）。`tick-ms ≥ 60000` 时按「时+分」与智能体时段对齐；`tick-ms < 60000`（如 `1000`）可按「时+分+秒」对齐，详见 `SchedulerProperties` 与 `NewsDigestScheduler`。
- 每个智能体通过 **`schedule_slots`**（及 `schedule_time_zone`）配置多时区、多推送时刻；若无任何启用中的时段，则在该智能体时区下匹配 **10:00** 的默认时刻（与代码中 `LEGACY_DEFAULT_TIME` 一致）。
- 扫描 `schedule_enabled=true` 的智能体，触发与 `news-digest` + 外发（飞书/钉钉等合并逻辑）等价的定时执行。

## 6. 配置与安全

- `application.yml` 仅 `${DEEPSEEK_API_KEY:}`，示例见 `backend/env.example`。
- **勿在聊天/仓库中明文保存 API Key**；泄露后应在平台立即**轮换**。

## 7. 本地运行

1. MySQL（库可由 JDBC `createDatabaseIfNotExist` 自动建）
2. `DEEPSEEK_API_KEY` 已导出
3. `cd backend && mvn spring-boot:run`（**9092**）
4. `cd frontend && npm run dev`
5. 需定时推送时：`aicoze.scheduler.enabled: true` 并重启后端

需求与验收条目见 `docs/PRODUCT_BACKLOG_AND_ACCEPTANCE.md`。
