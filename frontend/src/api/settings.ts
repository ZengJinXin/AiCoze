import axios, { type AxiosInstance } from 'axios'
import { createHttp, type DingTalkTargetInput, type FeishuTargetInput } from './agents'

export interface GlobalFeishuRow {
  id?: number
  displayName?: string | null
  webhookUrl: string
  enabled?: boolean
  sortOrder?: number
}

export interface GlobalDingTalkRow {
  id?: number
  displayName?: string | null
  webhookUrl?: string | null
  webhookSignSecretConfigured?: boolean
  webhookSignSecretHint?: string | null
  robotCode?: string | null
  openConversationId?: string | null
  enabled?: boolean
  sortOrder?: number
}

export interface AppSettings {
  deepseekBaseUrl: string
  defaultModel: string
  deepseekApiKeyConfigured: boolean
  deepseekApiKeyHint: string | null
  dingTalkOpenApiConfigured: boolean
  dingTalkAppKeyHint: string | null
  dingTalkAppSecretHint: string | null
  globalFeishuTargets: GlobalFeishuRow[]
  globalDingTalkTargets: GlobalDingTalkRow[]
}

export interface AppSettingsSavePayload {
  deepseekBaseUrl?: string
  defaultModel?: string
  updateDeepseekApiKey: boolean
  deepseekApiKey?: string
  updateDingTalkOpenApiCredentials?: boolean
  dingTalkAppKey?: string
  dingTalkAppSecret?: string
  /** 传入则整表替换系统级 Webhook（可与 DeepSeek 字段一并保存） */
  globalFeishuTargets?: FeishuTargetInput[]
  globalDingTalkTargets?: DingTalkTargetInput[]
}

const http: AxiosInstance = createHttp()

export async function fetchSettings(client: AxiosInstance = http): Promise<AppSettings> {
  const { data } = await client.get<AppSettings>('/settings')
  return data
}

export async function saveSettings(
  payload: AppSettingsSavePayload,
  client: AxiosInstance = http,
): Promise<AppSettings> {
  const { data } = await client.put<AppSettings>('/settings', payload)
  return data
}

export interface DingTalkTestPayload {
  robotCode: string
  openConversationId: string
  title?: string
  markdownText?: string
}

export interface DingTalkTestResult {
  ok: boolean
  message?: string | null
}

/** 使用服务端配置的 AppKey/Secret 向指定群发送一条测试 Markdown（不写库） */
export async function postDingTalkTest(
  payload: DingTalkTestPayload,
  client: AxiosInstance = http,
): Promise<DingTalkTestResult> {
  const { data } = await client.post<DingTalkTestResult>('/settings/dingtalk-test', payload)
  return data
}

/** 旧版自定义机器人 Webhook 文本测试；加签时在 payload 中传 webhookSignSecret */
export async function postDingTalkWebhookTest(
  payload: { webhookUrl: string; webhookSignSecret?: string },
  client: AxiosInstance = http,
): Promise<DingTalkTestResult> {
  const body: { webhookUrl: string; webhookSignSecret?: string } = {
    webhookUrl: payload.webhookUrl,
  }
  const s = payload.webhookSignSecret?.trim()
  if (s) body.webhookSignSecret = s
  const { data } = await client.post<DingTalkTestResult>('/settings/dingtalk-webhook-test', body)
  return data
}
