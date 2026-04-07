# AiCoze 测试用例说明

测试分层：**白盒**（Mock 下游 HTTP）、**黑盒**（仅 HTTP）、前端 **Vitest**。自动化使用 `test` Profile（H2），**绝不依赖真实 `DEEPSEEK_API_KEY`**。

## 1. 后端 API（MockMvc + MockBean）

| ID | 场景 | 期望 |
|----|------|------|
| TC-B-01 | GET `/api/agents` | 200，数组 |
| TC-B-02～06 | CRUD / 冲突 / 删除 | 同前 |
| TC-B-07 | POST `/api/agents/{id}/try`，Mock `ChatCompletionClient` | 200，`reply`、`delivered`、`deliveryResults` |
| TC-B-07a | GET `/api/agents/{id}/push-preview` | 200，`totalCount`、`targets` 数组（与合并后外发列表一致，不外呼） |
| TC-B-10 | GET `/api/health` | `status=UP` |
| TC-B-11 | POST `/api/agents/{id}/news-digest` | 200，`digest`，`delivered=false`，`deliveryResults` 空数组 |
| TC-B-12 | POST `/api/agents/{id}/news-digest` + `deliverToFeishu:true` | 200，`delivered=true`，Mock 验证飞书 Webhook 外发（`FeishuWebhookClient`） |
| TC-B-18 | 多 Webhook 部分失败（Mock 一条抛错一条成功） | 200，`deliveredCount=1`，`deliveryResults` 两条且 `success` 一 false 一 true（US-OBS-01） |
| TC-B-19 | 简报成功后 GET `/api/job-logs?agentId=` | 200，分页首条 `jobType=NEWS_DIGEST`，`status=SUCCESS`（US-OBS-02） |
| TC-B-20 | POST 创建智能体后 GET `/api/audit-logs` | 存在 `AGENT_CREATE` + 对应 `resourceId`（US-SEC-03） |
| TC-B-21 | `SecurityApiIntegrationTest`，`aicoze.security.enabled=true` | 无 Key 时 GET `/api/agents` **401**；`/api/health` **200**；`X-Api-Key` 或 `Bearer` 正确则 **200**（US-SEC-01） |

### 1.1 黑盒

| ID | 场景 | 期望 |
|----|------|------|
| TC-BB-01 | `BlackBoxApiTest` RANDOM_PORT GET `/api/health` | 200，UP |
| TC-BB-02 | `BlackBoxApiTest` GET `/api/agents` | 200，JSON 数组 |
| TC-BB-03 | GET 不存在智能体与 `push-preview` | 404，JSON 含 `message` |
| TC-BB-04 | POST 创建智能体 → GET `push-preview` → DELETE | 201 → 200 `totalCount` → 204 |

### 1.2 前端 E2E（Playwright）

| ID | 场景 | 期望 |
|----|------|------|
| TC-E2E-01 | `npm run test:e2e`，需本机 **9092** 已有后端 | 自动起 Vite 5173；首页标题/刷新、系统配置路由、有数据时试跑弹窗 |

## 2. `ChatCompletionClient`（MockRestServiceServer）

| ID | 场景 | 期望 |
|----|------|------|
| TC-B-08 | HTTP 200 JSON | 解析 `content` |
| TC-B-09 | HTTP 4xx | `LlmApiException` |

## 3. `FeishuWebhookClient`

| ID | 场景 | 期望 |
|----|------|------|
| TC-B-13 | 2xx 响应 | 无异常 |
| TC-B-14 | 4xx 响应 | `FeishuDeliveryException` |

## 4. `SnippetLineFilter`（纯单元）

| ID | 场景 | 期望 |
|----|------|------|
| TC-B-15 | 重复行 | 去重后行数减少 |

## 5. `AgentConfigService.resolveChatModel`（纯单元）

| ID | 场景 | 期望 |
|----|------|------|
| TC-B-16 | `enableThinking=true` | `deepseek-reasoner` |
| TC-B-17 | 模型 `deepseek-v3.2` | 映射为 `deepseek-chat` |

## 6. 前端 Vitest

| ID | 场景 | 期望 |
|----|------|------|
| TC-F-01～02 | `getApiMessage` / `tryAgent` | 同前 |
| TC-F-03 | `newsDigest` body 组合 | `{}` / `rawSnippets` / `deliverToFeishu` |

## 7. 执行命令

```bash
cd backend && mvn test
cd frontend && npm run test
```

## 8. 手工回归（真实 Key）

- 配置 `DEEPSEEK_API_KEY` 后试跑、生成简报、勾选飞书推送（使用测试群机器人）。
- 启用 `aicoze.scheduler.enabled=true` 前确认智能体 Webhook 指向安全环境。
