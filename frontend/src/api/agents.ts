import axios, { type AxiosInstance } from 'axios'

export interface FeishuTarget {
  id?: number
  displayName?: string | null
  webhookUrl: string
  enabled?: boolean
  sortOrder?: number
}

/** 钉钉：Webhook 与 robotCode+openConversationId 二选一 */
export interface DingTalkTarget {
  id?: number
  displayName?: string | null
  webhookUrl?: string | null
  /** 服务端是否已保存加签密钥（GET 不返回明文） */
  webhookSignSecretConfigured?: boolean
  webhookSignSecretHint?: string | null
  /** 自定义机器人「关键词」安全模式：须在正文中包含的词 */
  webhookSecurityKeyword?: string | null
  robotCode?: string | null
  openConversationId?: string | null
  enabled?: boolean
  sortOrder?: number
}

export interface ScheduleSlot {
  id?: number
  timeOfDay?: string
  enabled?: boolean
  sortOrder?: number
}

export interface AgentConfig {
  id: number
  name: string
  systemPrompt: string | null
  model: string
  temperature: number
  enableThinking: boolean
  newsKeyword?: string | null
  newsKeyword2?: string | null
  feishuTargets?: FeishuTarget[]
  dingTalkTargets?: DingTalkTarget[]
  scheduleEnabled?: boolean
  scheduleTimeZone?: string | null
  scheduleSlots?: ScheduleSlot[]
  createdAt?: string
  updatedAt?: string
}

export interface FeishuTargetInput {
  displayName?: string
  webhookUrl: string
  enabled?: boolean
}

export interface DingTalkTargetInput {
  displayName?: string
  webhookUrl?: string
  /** 加签密钥 SEC…；不传则同 Webhook URL 下保留库中旧值 */
  webhookSignSecret?: string
  /** 与机器人后台「关键词」之一一致；发送前若正文不含该词会自动加在文首 */
  webhookSecurityKeyword?: string
  clearWebhookSignSecret?: boolean
  robotCode?: string
  openConversationId?: string
  enabled?: boolean
  sortOrder?: number
}

export interface ScheduleSlotInput {
  timeOfDay: string
  enabled?: boolean
  sortOrder?: number
}

export interface AgentCreatePayload {
  name: string
  systemPrompt?: string
  model?: string
  temperature?: number
  enableThinking?: boolean
  newsKeyword?: string
  newsKeyword2?: string
  /** 多群：每行一个 Webhook；与飞书文档一致，一群一机器人一地址 */
  feishuTargets?: FeishuTargetInput[]
  dingTalkTargets?: DingTalkTargetInput[]
  /** 仅当 feishuTargets 为空时生效（兼容旧数据） */
  feishuWebhookUrl?: string
  scheduleEnabled?: boolean
  /** 定时推送时区，如 Asia/Shanghai */
  scheduleTimeZone?: string
  /** 每日多次推送，时刻为 HH:mm 或 HH:mm:ss */
  scheduleSlots?: ScheduleSlotInput[]
}

export interface FeishuDeliveryResult {
  /** feishu | dingtalk */
  channel?: string
  targetLabel?: string
  webhookUrlMasked?: string
  success: boolean
  message?: string | null
}

export interface TryChatResponse {
  reply: string
  rawUsage?: unknown
  delivered?: boolean
  deliveredCount?: number
  deliveryResults?: FeishuDeliveryResult[]
}

export interface NewsDigestResponse {
  digest: string
  rawUsage?: unknown
  delivered?: boolean
  deliveredCount?: number
  deliveryResults?: FeishuDeliveryResult[]
}

/** 与后端 push-preview 一致：合并全局与本智能体的外发目标 */
export interface OutboundPushPreview {
  totalCount: number
  targets: Array<{
    channel?: string
    targetLabel?: string
    destinationMasked?: string
  }>
}

export function createHttp(baseURL = '/api'): AxiosInstance {
  return axios.create({ baseURL, timeout: 120_000 })
}

/** 生产环境由 .env.production 的 VITE_API_BASE 指向 Nginx 前缀（如 /aicoze-svc），开发默认 /api */
const http = createHttp((import.meta.env.VITE_API_BASE as string | undefined) || '/api')

export function getApiMessage(err: unknown): string {
  if (axios.isAxiosError(err)) {
    const data = err.response?.data as { message?: string } | undefined
    if (data?.message) return data.message
    if (err.response?.status) return `HTTP ${err.response.status}`
    return err.message
  }
  if (err instanceof Error) return err.message
  return '未知错误'
}

export async function listAgents(client: AxiosInstance = http): Promise<AgentConfig[]> {
  const { data } = await client.get<AgentConfig[]>('/agents')
  return data
}

export async function getAgent(id: number, client: AxiosInstance = http): Promise<AgentConfig> {
  const { data } = await client.get<AgentConfig>(`/agents/${id}`)
  return data
}

export async function getAgentPushPreview(
  id: number,
  client: AxiosInstance = http,
): Promise<OutboundPushPreview> {
  const { data } = await client.get<OutboundPushPreview>(`/agents/${id}/push-preview`)
  return data
}

export async function createAgent(
  payload: AgentCreatePayload,
  client: AxiosInstance = http,
): Promise<AgentConfig> {
  const { data } = await client.post<AgentConfig>('/agents', payload)
  return data
}

export async function updateAgent(
  id: number,
  payload: AgentCreatePayload,
  client: AxiosInstance = http,
): Promise<AgentConfig> {
  const { data } = await client.put<AgentConfig>(`/agents/${id}`, payload)
  return data
}

export async function deleteAgent(id: number, client: AxiosInstance = http): Promise<void> {
  await client.delete(`/agents/${id}`)
}

export async function tryAgent(
  id: number,
  userMessage: string,
  options?: { deliverToFeishu?: boolean },
  client: AxiosInstance = http,
): Promise<TryChatResponse> {
  const body: Record<string, unknown> = { userMessage }
  if (options?.deliverToFeishu === true) {
    body.deliverToFeishu = true
  }
  const { data } = await client.post<TryChatResponse>(`/agents/${id}/try`, body)
  return data
}

export async function newsDigest(
  id: number,
  options?: { rawSnippets?: string; deliverToFeishu?: boolean },
  client: AxiosInstance = http,
): Promise<NewsDigestResponse> {
  const body: Record<string, unknown> = {}
  const raw = options?.rawSnippets
  if (raw != null && raw.trim() !== '') body.rawSnippets = raw.trim()
  if (options?.deliverToFeishu) body.deliverToFeishu = true
  const { data } = await client.post<NewsDigestResponse>(`/agents/${id}/news-digest`, body)
  return data
}
