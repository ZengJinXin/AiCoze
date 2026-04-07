<script setup lang="ts">
import { computed, onMounted, reactive, ref, watch } from 'vue'
import {
  createAgent,
  deleteAgent,
  getAgentPushPreview,
  getApiMessage,
  listAgents,
  newsDigest,
  tryAgent,
  updateAgent,
  type AgentConfig,
  type AgentCreatePayload,
  type DingTalkTargetInput,
  type FeishuDeliveryResult,
  type OutboundPushPreview,
} from '../api/agents'
import { fetchSettings } from '../api/settings'

type FeishuRow = { displayName: string; webhookUrl: string; enabled: boolean }

type DingTalkRow = {
  displayName: string
  webhookUrl: string
  webhookSignSecret: string
  clearWebhookSignSecret: boolean
  webhookSignHint: string
  /** 与钉钉机器人「关键词」安全设置之一一致；未填则依赖正文是否已含关键词或后端全局配置 */
  webhookSecurityKeyword: string
  robotCode: string
  openConversationId: string
  enabled: boolean
}

type ScheduleRow = { timeOfDay: string; enabled: boolean }

function emptyFeishuRow(): FeishuRow {
  return { displayName: '', webhookUrl: '', enabled: true }
}

function emptyDingTalkRow(): DingTalkRow {
  return {
    displayName: '',
    webhookUrl: '',
    webhookSignSecret: '',
    clearWebhookSignSecret: false,
    webhookSignHint: '',
    webhookSecurityKeyword: '',
    robotCode: '',
    openConversationId: '',
    enabled: true,
  }
}

function dingRowHasContent(r: DingTalkRow): boolean {
  return !!(r.webhookUrl.trim() || r.robotCode.trim() || r.openConversationId.trim())
}

function emptyScheduleRow(): ScheduleRow {
  return { timeOfDay: '', enabled: true }
}

const agents = ref<AgentConfig[]>([])
const loading = ref(false)
const error = ref('')

const defaultModelFromSettings = ref('deepseek-chat')

const form = reactive({
  id: null as number | null,
  name: '',
  systemPrompt: '',
  model: 'deepseek-chat',
  temperature: 0.7,
  enableThinking: false,
  newsKeyword: '',
  newsKeyword2: '',
  scheduleEnabled: false,
  scheduleTimeZone: 'Asia/Shanghai',
})

const feishuRows = reactive<FeishuRow[]>([emptyFeishuRow()])
const dingTalkRows = reactive<DingTalkRow[]>([emptyDingTalkRow()])
const scheduleRows = reactive<ScheduleRow[]>([emptyScheduleRow()])

const tryOpen = ref(false)
const tryTarget = ref<AgentConfig | null>(null)
const tryMessage = ref('你好，简单介绍一下你自己。')
const tryReply = ref('')
const tryLoading = ref(false)
const tryDeliverToFeishu = ref(false)
const tryDeliveryResults = ref<FeishuDeliveryResult[]>([])
const tryPushPreview = ref<OutboundPushPreview | null>(null)
const tryPushPreviewLoading = ref(false)

const digestOpen = ref(false)
const digestTarget = ref<AgentConfig | null>(null)
const digestSnippets = ref('')
const digestResult = ref('')
const digestLoading = ref(false)
const digestDeliverToFeishu = ref(false)
const digestDeliveryResults = ref<FeishuDeliveryResult[]>([])
const digestPushPreview = ref<OutboundPushPreview | null>(null)
const digestPushPreviewLoading = ref(false)

const isEditing = computed(() => form.id != null)

watch(tryDeliverToFeishu, (v) => {
  if (tryTarget.value) {
    sessionStorage.setItem(`aicoze_try_deliver_${tryTarget.value.id}`, v ? '1' : '0')
  }
})

async function loadDefaultModel() {
  try {
    const s = await fetchSettings()
    defaultModelFromSettings.value = (s.defaultModel && s.defaultModel.trim()) || 'deepseek-chat'
  } catch {
    defaultModelFromSettings.value = 'deepseek-chat'
  }
}

async function refresh() {
  loading.value = true
  error.value = ''
  try {
    agents.value = await listAgents()
  } catch (e) {
    error.value = getApiMessage(e)
  } finally {
    loading.value = false
  }
}

function resetForm() {
  form.id = null
  form.name = ''
  form.systemPrompt = ''
  form.model = defaultModelFromSettings.value
  form.temperature = 0.7
  form.enableThinking = false
  form.newsKeyword = ''
  form.newsKeyword2 = ''
  form.scheduleEnabled = false
  form.scheduleTimeZone = 'Asia/Shanghai'
  feishuRows.splice(0, feishuRows.length, emptyFeishuRow())
  dingTalkRows.splice(0, dingTalkRows.length, emptyDingTalkRow())
  scheduleRows.splice(0, scheduleRows.length, emptyScheduleRow())
}

function normalizeTimeOfDay(t: string): string {
  const s = t.trim()
  if (/^\d{2}:\d{2}$/.test(s)) return `${s}:00`
  return s
}

function addScheduleRow() {
  scheduleRows.push(emptyScheduleRow())
}

function removeScheduleRow(i: number) {
  scheduleRows.splice(i, 1)
  if (scheduleRows.length === 0) scheduleRows.push(emptyScheduleRow())
}

function addFeishuRow() {
  feishuRows.push(emptyFeishuRow())
}

function removeFeishuRow(i: number) {
  feishuRows.splice(i, 1)
  if (feishuRows.length === 0) feishuRows.push(emptyFeishuRow())
}

function addDingTalkRow() {
  dingTalkRows.push(emptyDingTalkRow())
}

function removeDingTalkRow(i: number) {
  dingTalkRows.splice(i, 1)
  if (dingTalkRows.length === 0) dingTalkRows.push(emptyDingTalkRow())
}

function edit(a: AgentConfig) {
  form.id = a.id
  form.name = a.name
  form.systemPrompt = a.systemPrompt ?? ''
  form.model = a.model
  form.temperature = a.temperature
  form.enableThinking = !!a.enableThinking
  form.newsKeyword = a.newsKeyword ?? ''
  form.newsKeyword2 = a.newsKeyword2 ?? ''
  form.scheduleEnabled = !!a.scheduleEnabled
  form.scheduleTimeZone = (a.scheduleTimeZone && a.scheduleTimeZone.trim()) || 'Asia/Shanghai'
  feishuRows.splice(0, feishuRows.length)
  const ts = a.feishuTargets?.filter((t) => t.webhookUrl) ?? []
  if (ts.length === 0) {
    feishuRows.push(emptyFeishuRow())
  } else {
    for (const t of ts) {
      feishuRows.push({
        displayName: t.displayName ?? '',
        webhookUrl: t.webhookUrl,
        enabled: t.enabled !== false,
      })
    }
  }
  dingTalkRows.splice(0, dingTalkRows.length)
  const dts =
    a.dingTalkTargets?.filter(
      (t) =>
        (t.webhookUrl && t.webhookUrl.trim()) ||
        (t.robotCode?.trim() && t.openConversationId?.trim()),
    ) ?? []
  if (dts.length === 0) {
    dingTalkRows.push(emptyDingTalkRow())
  } else {
    for (const t of dts) {
      const hint =
        t.webhookSignSecretConfigured && t.webhookSignSecretHint
          ? `已保存加签密钥 ${t.webhookSignSecretHint}`
          : ''
      dingTalkRows.push({
        displayName: t.displayName ?? '',
        webhookUrl: t.webhookUrl?.trim() ?? '',
        webhookSignSecret: '',
        clearWebhookSignSecret: false,
        webhookSignHint: hint,
        webhookSecurityKeyword: t.webhookSecurityKeyword?.trim() ?? '',
        robotCode: t.robotCode?.trim() ?? '',
        openConversationId: t.openConversationId?.trim() ?? '',
        enabled: t.enabled !== false,
      })
    }
  }
  scheduleRows.splice(0, scheduleRows.length)
  const slots = a.scheduleSlots?.filter((s) => s.timeOfDay) ?? []
  if (slots.length === 0) {
    scheduleRows.push(emptyScheduleRow())
  } else {
    for (const s of slots) {
      let t = (s.timeOfDay ?? '').trim()
      if (/^\d{2}:\d{2}:\d{2}$/.test(t)) t = t.slice(0, 5)
      scheduleRows.push({ timeOfDay: t, enabled: s.enabled !== false })
    }
  }
  window.scrollTo({ top: 0, behavior: 'smooth' })
}

function validateDingTalkRowsForSave(): string | null {
  for (const r of dingTalkRows) {
    if (!dingRowHasContent(r)) continue
    const w = r.webhookUrl.trim()
    const rc = r.robotCode.trim()
    const oc = r.openConversationId.trim()
    if (w && (rc || oc)) {
      return '钉钉：每一行只能选 Webhook 或 robotCode+openConversationId 之一'
    }
    if ((rc && !oc) || (!rc && oc)) {
      return '钉钉开放平台方式需同时填写 robotCode 与 openConversationId'
    }
  }
  return null
}

function payloadDingTalkTargets() {
  let i = 0
  return dingTalkRows
    .filter(dingRowHasContent)
    .map((r) => {
      const w = r.webhookUrl.trim()
      if (w) {
        const row: DingTalkTargetInput = {
          displayName: r.displayName.trim() || undefined,
          webhookUrl: w,
          enabled: r.enabled,
          sortOrder: i++,
        }
        if (r.clearWebhookSignSecret) row.clearWebhookSignSecret = true
        if (r.webhookSignSecret.trim()) row.webhookSignSecret = r.webhookSignSecret.trim()
        if (r.webhookSecurityKeyword.trim()) row.webhookSecurityKeyword = r.webhookSecurityKeyword.trim()
        return row
      }
      return {
        displayName: r.displayName.trim() || undefined,
        robotCode: r.robotCode.trim(),
        openConversationId: r.openConversationId.trim(),
        enabled: r.enabled,
        sortOrder: i++,
      }
    })
}

async function save() {
  error.value = ''
  try {
    const dingErr = validateDingTalkRowsForSave()
    if (dingErr) {
      error.value = dingErr
      return
    }
    const feishuTargets = feishuRows
      .filter((r) => r.webhookUrl.trim())
      .map((r) => ({
        displayName: r.displayName.trim() || undefined,
        webhookUrl: r.webhookUrl.trim(),
        enabled: r.enabled,
      }))
    const dingTalkTargets = payloadDingTalkTargets()
    const payload: AgentCreatePayload = {
      name: form.name.trim(),
      systemPrompt: form.systemPrompt,
      model: form.model.trim(),
      temperature: form.temperature,
      enableThinking: form.enableThinking,
      newsKeyword: form.newsKeyword.trim() || undefined,
      newsKeyword2: form.newsKeyword2.trim() || undefined,
      feishuTargets,
      dingTalkTargets,
      scheduleEnabled: form.scheduleEnabled,
    }
    if (!payload.name) {
      error.value = '名称不能为空'
      return
    }
    const tz = form.scheduleTimeZone.trim() || 'Asia/Shanghai'
    payload.scheduleTimeZone = tz
    if (form.scheduleEnabled) {
      const scheduleSlots = scheduleRows
        .filter((r) => r.timeOfDay.trim())
        .map((r, i) => ({
          timeOfDay: normalizeTimeOfDay(r.timeOfDay),
          enabled: r.enabled,
          sortOrder: i,
        }))
      if (scheduleSlots.length === 0) {
        error.value = '启用定时推送时请至少填写一个推送时刻'
        return
      }
      payload.scheduleSlots = scheduleSlots
    }
    if (form.id == null) {
      await createAgent(payload)
    } else {
      await updateAgent(form.id, payload)
    }
    resetForm()
    await refresh()
  } catch (e) {
    error.value = getApiMessage(e)
  }
}

async function remove(a: AgentConfig) {
  if (!confirm(`删除「${a.name}」？`)) return
  error.value = ''
  try {
    await deleteAgent(a.id)
    await refresh()
  } catch (e) {
    error.value = getApiMessage(e)
  }
}

async function loadTryPushPreview() {
  if (!tryTarget.value) return
  tryPushPreviewLoading.value = true
  tryPushPreview.value = null
  try {
    tryPushPreview.value = await getAgentPushPreview(tryTarget.value.id)
  } catch {
    tryPushPreview.value = null
  } finally {
    tryPushPreviewLoading.value = false
  }
}

async function openTry(a: AgentConfig) {
  tryTarget.value = a
  tryReply.value = ''
  tryDeliveryResults.value = []
  tryDeliverToFeishu.value = sessionStorage.getItem(`aicoze_try_deliver_${a.id}`) === '1'
  tryOpen.value = true
  await loadTryPushPreview()
}

async function runTry() {
  if (!tryTarget.value) return
  tryLoading.value = true
  tryReply.value = ''
  tryDeliveryResults.value = []
  error.value = ''
  try {
    const res = await tryAgent(tryTarget.value.id, tryMessage.value.trim() || ' ', {
      deliverToFeishu: tryDeliverToFeishu.value,
    })
    tryReply.value = res.reply || ''
    tryDeliveryResults.value = res.deliveryResults ?? []
  } catch (e) {
    error.value = getApiMessage(e)
  } finally {
    tryLoading.value = false
  }
}

async function loadDigestPushPreview() {
  if (!digestTarget.value) return
  digestPushPreviewLoading.value = true
  digestPushPreview.value = null
  try {
    digestPushPreview.value = await getAgentPushPreview(digestTarget.value.id)
  } catch {
    digestPushPreview.value = null
  } finally {
    digestPushPreviewLoading.value = false
  }
}

async function openDigest(a: AgentConfig) {
  digestTarget.value = a
  digestSnippets.value = ''
  digestResult.value = ''
  digestDeliveryResults.value = []
  digestDeliverToFeishu.value = false
  digestOpen.value = true
  await loadDigestPushPreview()
}

async function runDigest() {
  if (!digestTarget.value) return
  digestLoading.value = true
  digestResult.value = ''
  digestDeliveryResults.value = []
  error.value = ''
  try {
    const raw = digestSnippets.value.trim()
    const res = await newsDigest(digestTarget.value.id, {
      rawSnippets: raw || undefined,
      deliverToFeishu: digestDeliverToFeishu.value,
    })
    digestResult.value = res.digest || ''
    digestDeliveryResults.value = res.deliveryResults ?? []
  } catch (e) {
    error.value = getApiMessage(e)
  } finally {
    digestLoading.value = false
  }
}

function dingTargetActive(t: NonNullable<AgentConfig['dingTalkTargets']>[number]): boolean {
  if (t.enabled === false) return false
  if (t.webhookUrl?.trim()) return true
  return !!(t.robotCode?.trim() && t.openConversationId?.trim())
}

function feishuSummary(a: AgentConfig): string {
  const fs = a.feishuTargets?.filter((t) => t.enabled !== false && t.webhookUrl?.trim()) ?? []
  const ds = a.dingTalkTargets?.filter(dingTargetActive) ?? []
  const parts: string[] = []
  if (fs.length) {
    const names = fs.map((t) => t.displayName?.trim() || '未命名').join('、')
    parts.push(`飞书 ${fs.length}（${names}）`)
  }
  if (ds.length) {
    const names = ds
      .map((t) => {
        const n = t.displayName?.trim() || '未命名'
        if (t.webhookUrl?.trim()) return `${n}(Webhook)`
        return `${n}(开放平台)`
      })
      .join('、')
    parts.push(`钉钉 ${ds.length}（${names}）`)
  }
  return parts.length ? parts.join(' · ') : '—'
}

function scheduleSummary(a: AgentConfig): string {
  if (!a.scheduleEnabled) return '—'
  const slots = a.scheduleSlots?.filter((s) => s.enabled !== false && s.timeOfDay) ?? []
  if (slots.length === 0) return '开（默认 10:00）'
  const times = slots.map((s) => s.timeOfDay).join('、')
  const z = a.scheduleTimeZone?.trim() || 'Asia/Shanghai'
  return `${slots.length} 次 · ${times}（${z}）`
}

onMounted(async () => {
  await loadDefaultModel()
  if (form.id == null) {
    form.model = defaultModelFromSettings.value
  }
  await refresh()
})
</script>

<template>
  <div class="page">
    <header class="hero">
      <div>
        <h2>智能体</h2>
        <p class="sub">
          配置 / 试跑 / 简报 / 飞书与钉钉推送 · DeepSeek（<code>deepseek-chat</code> / <code>deepseek-reasoner</code>）· 模型密钥与<strong>全局</strong>
          Webhook 在
          <router-link :to="{ name: 'settings' }">系统配置</router-link>
          ；此处可再填<strong>本智能体</strong>专属群（推送时与全局合并）。
        </p>
      </div>
      <button class="btn ghost" type="button" :disabled="loading" @click="refresh">刷新列表</button>
    </header>

    <p v-if="error" class="banner err">{{ error }}</p>

    <section class="card">
      <h2>{{ isEditing ? '编辑智能体' : '新建智能体' }}</h2>
      <div class="grid">
        <label>
          <span>名称</span>
          <input v-model="form.name" maxlength="128" placeholder="唯一名称" />
        </label>
        <label>
          <span>模型</span>
          <input v-model="form.model" maxlength="64" />
        </label>
        <label>
          <span>温度</span>
          <input v-model.number="form.temperature" type="number" min="0" max="2" step="0.1" />
        </label>
        <label class="check">
          <input v-model="form.enableThinking" type="checkbox" />
          <span>开启思考模式（调用 <code>deepseek-reasoner</code>）</span>
        </label>
        <label class="check span-2">
          <input v-model="form.scheduleEnabled" type="checkbox" />
          <span>启用每日定时简报并推送飞书/钉钉（需配置飞书 Webhook 或钉钉 Webhook / robotCode+会话；后端 <code>aicoze.scheduler.enabled=true</code>）</span>
        </label>
        <label>
          <span>定时时区</span>
          <input v-model="form.scheduleTimeZone" maxlength="64" placeholder="Asia/Shanghai" />
        </label>
        <div class="schedule-block span-2">
          <h3>定时推送时刻（可多条）</h3>
          <p class="muted small">
            默认扫描间隔为每分钟；时刻填 <code>HH:mm</code> 即可（保存时会带秒）。若需按秒对齐，在后端将
            <code>aicoze.scheduler.tick-ms</code> 设为 <code>1000</code>。
          </p>
          <div v-for="(row, idx) in scheduleRows" :key="idx" class="schedule-row">
            <label>
              <span>时刻</span>
              <input v-model="row.timeOfDay" type="time" step="1" />
            </label>
            <label class="check inline">
              <input v-model="row.enabled" type="checkbox" />
              <span>启用</span>
            </label>
            <button class="btn ghost sm" type="button" @click="removeScheduleRow(idx)">删除</button>
          </div>
          <button class="btn ghost" type="button" @click="addScheduleRow">+ 添加时刻</button>
        </div>
        <label>
          <span>新闻关键词 1（领域一）</span>
          <input v-model="form.newsKeyword" maxlength="128" placeholder="默认：大模型" />
        </label>
        <label>
          <span>新闻关键词 2（领域二）</span>
          <input v-model="form.newsKeyword2" maxlength="128" placeholder="默认：信贷" />
        </label>
      </div>

      <div class="feishu-block">
        <h3>飞书推送（可多群）</h3>
        <p class="muted small">
          按
          <a
            href="https://open.feishu.cn/document/client-docs/bot-v3/add-custom-bot"
            target="_blank"
            rel="noopener noreferrer"
            >飞书自定义机器人文档</a
          >：每个群添加一个机器人会得到<strong>不同的 Webhook</strong>；推多个群请添加多行。「推送备注」仅用于本系统展示，不是飞书里的用户姓名。
        </p>
        <div v-for="(row, idx) in feishuRows" :key="idx" class="feishu-row">
          <label>
            <span>推送备注（群名/用途）</span>
            <input v-model="row.displayName" maxlength="128" placeholder="如：运营群" />
          </label>
          <label class="grow">
            <span>Webhook URL</span>
            <input
              v-model="row.webhookUrl"
              maxlength="512"
              placeholder="https://open.feishu.cn/open-apis/bot/v2/hook/..."
            />
          </label>
          <label class="check inline">
            <input v-model="row.enabled" type="checkbox" />
            <span>启用</span>
          </label>
          <button class="btn ghost sm" type="button" @click="removeFeishuRow(idx)">删除</button>
        </div>
        <button class="btn ghost" type="button" @click="addFeishuRow">+ 添加飞书 Webhook</button>
      </div>

      <div class="feishu-block">
        <h3>钉钉推送（可多群）</h3>
        <p class="muted small">
          <strong>每一行二选一</strong>：旧版自定义机器人填
          <a
            href="https://open.dingtalk.com/document/orgapp/custom-bot-creation-and-installation"
            target="_blank"
            rel="noopener noreferrer"
            >Webhook</a
          >
          （<code>oapi…access_token=…</code>）；开放平台应用机器人填
          <code>robotCode</code> + 群的 <code>openConversationId</code>（见
          <a
            href="https://open.dingtalk.com/document/orgapp/robot-sends-a-group-message"
            target="_blank"
            rel="noopener noreferrer"
            >机器人发送群聊消息</a
          >、
          <a href="https://open.dingtalk.com/document/dingstart/dingtalk-developer" target="_blank" rel="noopener noreferrer"
            >成为钉钉开发者</a
          >）。开放平台需在「系统配置」保存钉钉 Client ID/Secret，或设置环境变量
          <code>DINGTALK_APP_KEY</code> / <code>DINGTALK_APP_SECRET</code>（环境变量优先）。
        </p>
        <div v-for="(row, idx) in dingTalkRows" :key="'d' + idx" class="schedule-block" style="margin-top: 10px">
          <div class="feishu-row">
            <label>
              <span>推送备注</span>
              <input v-model="row.displayName" maxlength="128" placeholder="如：技术群" />
            </label>
            <label class="check inline">
              <input v-model="row.enabled" type="checkbox" />
              <span>启用</span>
            </label>
            <button class="btn ghost sm" type="button" @click="removeDingTalkRow(idx)">删除</button>
          </div>
          <label class="block">
            <span>Webhook URL（与下方二选一）</span>
            <input
              v-model="row.webhookUrl"
              maxlength="512"
              placeholder="https://oapi.dingtalk.com/robot/send?access_token=..."
            />
          </label>
          <p v-if="row.webhookSignHint" class="muted small" style="margin-top: 4px">{{ row.webhookSignHint }}</p>
          <label class="block">
            <span>加签密钥 SEC…（可选；留空保存则保留原密钥）</span>
            <input
              v-model="row.webhookSignSecret"
              type="password"
              autocomplete="off"
              maxlength="512"
              placeholder="与钉钉机器人安全设置「加签」一致"
            />
          </label>
          <label class="check block">
            <input v-model="row.clearWebhookSignSecret" type="checkbox" />
            <span>清除该行已保存的加签密钥</span>
          </label>
          <label class="block">
            <span>安全关键词（可选）</span>
            <input
              v-model="row.webhookSecurityKeyword"
              maxlength="128"
              placeholder="机器人若启用「自定义关键词」，填后台配置的任一词；未填时正文须已含关键词"
            />
          </label>
          <div class="grid">
            <label>
              <span>robotCode</span>
              <input v-model="row.robotCode" maxlength="64" placeholder="开发者后台机器人编码" />
            </label>
            <label>
              <span>openConversationId</span>
              <input v-model="row.openConversationId" maxlength="512" placeholder="目标群的会话 ID" />
            </label>
          </div>
        </div>
        <button class="btn ghost" type="button" @click="addDingTalkRow" style="margin-top: 8px">+ 添加钉钉目标</button>
      </div>

      <label class="block">
        <span>系统提示词</span>
        <textarea v-model="form.systemPrompt" rows="5" placeholder="定义角色与边界"></textarea>
      </label>
      <div class="actions">
        <button class="btn primary" type="button" @click="save">保存</button>
        <button v-if="isEditing" class="btn ghost" type="button" @click="resetForm">取消编辑</button>
      </div>
    </section>

    <section class="card">
      <h2>智能体列表</h2>
      <p v-if="loading" class="muted">加载中…</p>
      <table v-else-if="agents.length">
        <thead>
          <tr>
            <th>名称</th>
            <th>模型</th>
            <th>温度</th>
            <th>思考</th>
            <th>关键词</th>
            <th>推送</th>
            <th>定时</th>
            <th></th>
          </tr>
        </thead>
        <tbody>
          <tr v-for="a in agents" :key="a.id">
            <td>{{ a.name }}</td>
            <td>
              <code>{{ a.model }}</code>
            </td>
            <td>{{ a.temperature }}</td>
            <td>{{ a.enableThinking ? '是' : '否' }}</td>
            <td class="kw">
              <span v-if="a.newsKeyword || a.newsKeyword2"
                >{{ a.newsKeyword || '—' }} / {{ a.newsKeyword2 || '—' }}</span
              >
              <span v-else class="muted">默认</span>
            </td>
            <td class="kw">{{ feishuSummary(a) }}</td>
            <td class="kw">{{ scheduleSummary(a) }}</td>
            <td class="row-actions">
              <button class="link" type="button" @click="edit(a)">编辑</button>
              <button class="link" type="button" @click="openTry(a)">试跑</button>
              <button class="link" type="button" @click="openDigest(a)">简报</button>
              <button class="link danger" type="button" @click="remove(a)">删除</button>
            </td>
          </tr>
        </tbody>
      </table>
      <p v-else class="muted">暂无数据，请先创建。</p>
    </section>

    <div v-if="tryOpen" class="modal-mask" @click.self="tryOpen = false">
      <div class="modal card">
        <header class="modal-head">
          <h3>试跑：{{ tryTarget?.name }}</h3>
          <button class="btn ghost" type="button" @click="tryOpen = false">关闭</button>
        </header>
        <p class="muted small">
          默认仅在本页展示模型回复。勾选下方选项后，会在生成回复后按该智能体已保存的推送列表（并与系统配置中的全局飞书/钉钉目标合并）同步到飞书 Webhook 与钉钉（Webhook 或开放平台），与「简报」推送规则一致。
        </p>
        <label class="block">
          <span>用户消息</span>
          <textarea v-model="tryMessage" rows="3"></textarea>
        </label>
        <label class="check block">
          <input v-model="tryDeliverToFeishu" type="checkbox" />
          <span>生成回复后推送到飞书/钉钉（需已配置至少一个启用目标）</span>
        </label>
        <div v-if="tryPushPreviewLoading" class="muted small">正在加载推送目标清单…</div>
        <div v-else-if="tryPushPreview" class="push-preview">
          <p class="muted small">
            合并<strong>系统全局</strong>与<strong>本智能体</strong>后，当前共
            <strong>{{ tryPushPreview.totalCount }}</strong>
            个外发目标；勾选推送时将按此列表逐条发送。
          </p>
          <ul v-if="tryPushPreview.targets.length" class="preview-targets">
            <li v-for="(t, i) in tryPushPreview.targets" :key="i">
              {{ t.channel === 'dingtalk' ? '钉钉' : '飞书' }} · {{ t.targetLabel || '—' }}
              <span v-if="t.destinationMasked" class="muted">（{{ t.destinationMasked }}）</span>
            </li>
          </ul>
          <p v-else class="small preview-warn">当前为 0 个目标：勾选推送将报错，请先在下方表单或系统配置中填写启用目标。</p>
        </div>
        <button class="btn primary" type="button" :disabled="tryLoading" @click="runTry">
          {{ tryLoading ? '请求中…' : '发送' }}
        </button>
        <div v-if="tryReply" class="reply">
          <h4>模型回复</h4>
          <pre>{{ tryReply }}</pre>
        </div>
        <div v-if="tryDeliveryResults.length" class="reply">
          <h4>推送结果</h4>
          <ul class="delivery-list">
            <li v-for="(r, i) in tryDeliveryResults" :key="i">
              <span :class="r.success ? 'ok' : 'fail'">{{ r.success ? '成功' : '失败' }}</span>
              · {{ r.channel === 'dingtalk' ? '钉钉' : '飞书' }}
              · {{ r.targetLabel || '—' }}
              <span v-if="r.webhookUrlMasked" class="muted">（{{ r.webhookUrlMasked }}）</span>
              <span v-if="r.message" class="muted"> — {{ r.message }}</span>
            </li>
          </ul>
        </div>
      </div>
    </div>

    <div v-if="digestOpen" class="modal-mask" @click.self="digestOpen = false">
      <div class="modal card">
        <header class="modal-head">
          <h3>新闻简报：{{ digestTarget?.name }}</h3>
          <button class="btn ghost" type="button" @click="digestOpen = false">关闭</button>
        </header>
        <p class="muted small">
          可选：粘贴模拟「插件聚合」正文；留空则使用内置占位素材。需在「系统配置」或环境变量
          <code>DEEPSEEK_API_KEY</code> 中提供 DeepSeek 密钥。
        </p>
        <label class="block">
          <span>原始素材（可选）</span>
          <textarea v-model="digestSnippets" rows="5" placeholder="多条标题/摘要/链接…"></textarea>
        </label>
        <label class="check block">
          <input v-model="digestDeliverToFeishu" type="checkbox" />
          <span>生成后推送到该智能体已保存的飞书 Webhook 与钉钉目标（Webhook 或开放平台；与系统配置中的全局目标合并）</span>
        </label>
        <div v-if="digestPushPreviewLoading" class="muted small">正在加载推送目标清单…</div>
        <div v-else-if="digestPushPreview" class="push-preview">
          <p class="muted small">
            合并<strong>系统全局</strong>与<strong>本智能体</strong>后，当前共
            <strong>{{ digestPushPreview.totalCount }}</strong>
            个外发目标；勾选推送时将按此列表逐条发送。
          </p>
          <ul v-if="digestPushPreview.targets.length" class="preview-targets">
            <li v-for="(t, i) in digestPushPreview.targets" :key="i">
              {{ t.channel === 'dingtalk' ? '钉钉' : '飞书' }} · {{ t.targetLabel || '—' }}
              <span v-if="t.destinationMasked" class="muted">（{{ t.destinationMasked }}）</span>
            </li>
          </ul>
          <p v-else class="small preview-warn">当前为 0 个目标：勾选推送将报错，请先在智能体或系统配置中填写启用目标。</p>
        </div>
        <button class="btn primary" type="button" :disabled="digestLoading" @click="runDigest">
          {{ digestLoading ? '生成中…' : '生成简报' }}
        </button>
        <div v-if="digestResult" class="reply">
          <h4>简报（Markdown）</h4>
          <pre>{{ digestResult }}</pre>
        </div>
        <div v-if="digestDeliveryResults.length" class="reply">
          <h4>推送结果</h4>
          <ul class="delivery-list">
            <li v-for="(r, i) in digestDeliveryResults" :key="i">
              <span :class="r.success ? 'ok' : 'fail'">{{ r.success ? '成功' : '失败' }}</span>
              · {{ r.channel === 'dingtalk' ? '钉钉' : '飞书' }}
              · {{ r.targetLabel || '—' }}
              <span v-if="r.webhookUrlMasked" class="muted">（{{ r.webhookUrlMasked }}）</span>
              <span v-if="r.message" class="muted"> — {{ r.message }}</span>
            </li>
          </ul>
        </div>
      </div>
    </div>
  </div>
</template>

<style scoped>
.hero .sub :deep(a) {
  color: #4f46e5;
  font-weight: 600;
}

.delivery-list {
  margin: 0;
  padding-left: 1.2rem;
  font-size: 0.9rem;
}
.delivery-list .ok {
  color: #15803d;
  font-weight: 600;
}
.delivery-list .fail {
  color: #b91c1c;
  font-weight: 600;
}

.push-preview {
  margin: 8px 0 12px;
}
.preview-targets {
  margin: 6px 0 0;
  padding-left: 1.2rem;
  max-height: 9rem;
  overflow: auto;
  font-size: 0.88rem;
}
.preview-warn {
  margin: 6px 0 0;
  color: #b45309;
}
</style>
