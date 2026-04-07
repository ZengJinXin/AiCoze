<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import { fetchSettings, postDingTalkTest, postDingTalkWebhookTest, saveSettings } from '../api/settings'
import { getApiMessage, type DingTalkTargetInput } from '../api/agents'

type FeishuRow = { displayName: string; webhookUrl: string; enabled: boolean }

function emptyFeishuRow(): FeishuRow {
  return { displayName: '', webhookUrl: '', enabled: true }
}

const loading = ref(true)
const saving = ref(false)
const error = ref('')
const savedOk = ref(false)
const dingTestLoading = ref(false)
const dingTestHint = ref('')
const keyHint = ref<string | null>(null)
const keyConfigured = ref(false)
const dingOpenConfigured = ref(false)
const dingKeyHint = ref<string | null>(null)
const dingSecretHint = ref<string | null>(null)

const form = reactive({
  deepseekBaseUrl: '',
  defaultModel: '',
  deepseekApiKey: '',
  clearApiKey: false,
  dingTalkAppKey: '',
  dingTalkAppSecret: '',
  clearDingTalkOpenApi: false,
})

const feishuRows = reactive<FeishuRow[]>([emptyFeishuRow()])

type DingTalkRow = {
  displayName: string
  webhookUrl: string
  webhookSignSecret: string
  clearWebhookSignSecret: boolean
  webhookSignHint: string
  webhookSecurityKeyword: string
  robotCode: string
  openConversationId: string
  enabled: boolean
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
const dingTalkRows = reactive<DingTalkRow[]>([emptyDingTalkRow()])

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

function applyGlobalFeishuFromApi(rows: { displayName?: string | null; webhookUrl?: string; enabled?: boolean }[]) {
  const withUrl = rows.filter((r) => r.webhookUrl?.trim())
  feishuRows.splice(0, feishuRows.length)
  if (withUrl.length === 0) {
    feishuRows.push(emptyFeishuRow())
  } else {
    for (const r of withUrl) {
      feishuRows.push({
        displayName: r.displayName ?? '',
        webhookUrl: r.webhookUrl ?? '',
        enabled: r.enabled !== false,
      })
    }
  }
}

function payloadGlobalFeishu() {
  return feishuRows
    .filter((r) => r.webhookUrl.trim())
    .map((r) => ({
      displayName: r.displayName.trim() || undefined,
      webhookUrl: r.webhookUrl.trim(),
      enabled: r.enabled,
    }))
}

function applyGlobalDingTalkFromApi(
  rows: {
    displayName?: string | null
    webhookUrl?: string | null
    webhookSignSecretConfigured?: boolean
    webhookSignSecretHint?: string | null
    webhookSecurityKeyword?: string | null
    robotCode?: string | null
    openConversationId?: string | null
    enabled?: boolean
  }[],
) {
  const filled = rows.filter(
    (r) =>
      (r.webhookUrl && r.webhookUrl.trim()) ||
      (r.robotCode?.trim() && r.openConversationId?.trim()),
  )
  dingTalkRows.splice(0, dingTalkRows.length)
  if (filled.length === 0) {
    dingTalkRows.push(emptyDingTalkRow())
  } else {
    for (const r of filled) {
      const hint =
        r.webhookSignSecretConfigured && r.webhookSignSecretHint
          ? `已保存加签密钥 ${r.webhookSignSecretHint}`
          : ''
      dingTalkRows.push({
        displayName: r.displayName ?? '',
        webhookUrl: r.webhookUrl?.trim() ?? '',
        webhookSignSecret: '',
        clearWebhookSignSecret: false,
        webhookSignHint: hint,
        webhookSecurityKeyword: r.webhookSecurityKeyword?.trim() ?? '',
        robotCode: r.robotCode?.trim() ?? '',
        openConversationId: r.openConversationId?.trim() ?? '',
        enabled: r.enabled !== false,
      })
    }
  }
}

function validateDingTalkRowsForSave(): string | null {
  for (const r of dingTalkRows) {
    if (!dingRowHasContent(r)) continue
    const w = r.webhookUrl.trim()
    const rc = r.robotCode.trim()
    const oc = r.openConversationId.trim()
    if (w && (rc || oc)) {
      return '钉钉全局配置：每一行只能选 Webhook 或 robotCode+会话ID 之一'
    }
    if ((rc && !oc) || (!rc && oc)) {
      return '钉钉开放平台方式需同时填写 robotCode 与 openConversationId'
    }
  }
  return null
}

function payloadGlobalDingTalk() {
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

async function load() {
  loading.value = true
  error.value = ''
  try {
    const s = await fetchSettings()
    form.deepseekBaseUrl = s.deepseekBaseUrl || ''
    form.defaultModel = (s.defaultModel && s.defaultModel.trim()) || 'deepseek-chat'
    form.deepseekApiKey = ''
    form.clearApiKey = false
    form.dingTalkAppKey = ''
    form.dingTalkAppSecret = ''
    form.clearDingTalkOpenApi = false
    keyHint.value = s.deepseekApiKeyHint
    keyConfigured.value = s.deepseekApiKeyConfigured
    dingOpenConfigured.value = !!s.dingTalkOpenApiConfigured
    dingKeyHint.value = s.dingTalkAppKeyHint ?? null
    dingSecretHint.value = s.dingTalkAppSecretHint ?? null
    applyGlobalFeishuFromApi(s.globalFeishuTargets ?? [])
    applyGlobalDingTalkFromApi(s.globalDingTalkTargets ?? [])
  } catch (e) {
    error.value = getApiMessage(e)
  } finally {
    loading.value = false
  }
}

async function save() {
  saving.value = true
  error.value = ''
  savedOk.value = false
  try {
    const dingErr = validateDingTalkRowsForSave()
    if (dingErr) {
      error.value = dingErr
      return
    }
    let updateDeepseekApiKey = false
    let deepseekApiKey: string | undefined
    if (form.clearApiKey) {
      updateDeepseekApiKey = true
      deepseekApiKey = ''
    } else if (form.deepseekApiKey.trim()) {
      updateDeepseekApiKey = true
      deepseekApiKey = form.deepseekApiKey.trim()
    }
    let updateDingTalkOpenApiCredentials = false
    let dingTalkAppKey: string | undefined
    let dingTalkAppSecret: string | undefined
    if (form.clearDingTalkOpenApi) {
      updateDingTalkOpenApiCredentials = true
      dingTalkAppKey = ''
      dingTalkAppSecret = ''
    } else if (form.dingTalkAppKey.trim() || form.dingTalkAppSecret.trim()) {
      if (!form.dingTalkAppKey.trim() || !form.dingTalkAppSecret.trim()) {
        error.value = '钉钉 Client ID 与 Client Secret 请同时填写，或留空且勾选清除'
        return
      }
      updateDingTalkOpenApiCredentials = true
      dingTalkAppKey = form.dingTalkAppKey.trim()
      dingTalkAppSecret = form.dingTalkAppSecret.trim()
    }
    await saveSettings({
      deepseekBaseUrl: form.deepseekBaseUrl,
      defaultModel: form.defaultModel,
      updateDeepseekApiKey,
      deepseekApiKey,
      updateDingTalkOpenApiCredentials,
      dingTalkAppKey,
      dingTalkAppSecret,
      globalFeishuTargets: payloadGlobalFeishu(),
      globalDingTalkTargets: payloadGlobalDingTalk(),
    })
    savedOk.value = true
    form.deepseekApiKey = ''
    form.clearApiKey = false
    form.dingTalkAppKey = ''
    form.dingTalkAppSecret = ''
    form.clearDingTalkOpenApi = false
    await load()
    window.setTimeout(() => {
      savedOk.value = false
    }, 2000)
  } catch (e) {
    error.value = getApiMessage(e)
  } finally {
    saving.value = false
  }
}

async function runDingTalkTestSend() {
  dingTestHint.value = ''
  error.value = ''
  const openRow = dingTalkRows.find((r) => r.robotCode.trim() && r.openConversationId.trim())
  const hookRow = dingTalkRows.find((r) => r.webhookUrl.trim())
  if (openRow && hookRow && openRow === hookRow) {
    error.value = '同一行不能同时填 Webhook 与开放平台字段，请拆成两行再测试'
    return
  }
  dingTestLoading.value = true
  try {
    if (hookRow) {
      const res = await postDingTalkWebhookTest({
        webhookUrl: hookRow.webhookUrl.trim(),
        webhookSignSecret: hookRow.webhookSignSecret.trim() || undefined,
      })
      dingTestHint.value = res.ok && res.message ? res.message : '已向 Webhook 发送测试，请到群内查看'
      return
    }
    if (openRow) {
      const res = await postDingTalkTest({
        robotCode: openRow.robotCode.trim(),
        openConversationId: openRow.openConversationId.trim(),
      })
      dingTestHint.value = res.ok && res.message ? res.message : '已请求开放平台发群消息，请到群内查看'
      return
    }
    error.value =
      '请至少在一行填写 Webhook URL（旧版机器人），或同时填写 robotCode 与 openConversationId（开放平台）后再测试'
  } catch (e) {
    error.value = getApiMessage(e)
  } finally {
    dingTestLoading.value = false
  }
}

onMounted(load)
</script>

<template>
  <div class="page">
    <header class="hero">
      <div>
        <h2>系统配置</h2>
        <p class="sub">
          配置写入数据库（<code>app_global_settings</code>、<code>global_feishu_target</code>、<code>global_dingtalk_target</code>），不写进 Git。简报推送会同时发往下方「全局 Webhook」与对应智能体上配置的群。
        </p>
      </div>
      <button class="btn ghost" type="button" :disabled="loading" @click="load">重新加载</button>
    </header>

    <p v-if="error" class="banner err">{{ error }}</p>

    <section v-if="loading" class="card muted">加载中…</section>

    <section v-else class="card">
      <h2>DeepSeek</h2>
      <p class="muted small">
        定时简报等后台任务会使用此处保存的 Key；未配置时仍可回退到环境变量 <code>DEEPSEEK_API_KEY</code>。
      </p>
      <p v-if="keyConfigured" class="small muted">
        当前已保存密钥提示：<code>{{ keyHint }}</code>
      </p>
      <p v-else class="small muted">尚未在库中保存 API Key。</p>

      <div class="grid">
        <label class="span-2">
          <span>DeepSeek API Key（留空表示本次不修改已保存的密钥）</span>
          <input
            v-model="form.deepseekApiKey"
            type="password"
            autocomplete="off"
            maxlength="256"
            placeholder="填写新密钥以覆盖；不填则保留原值"
          />
        </label>
        <label class="check span-2">
          <input v-model="form.clearApiKey" type="checkbox" />
          <span>清除已保存的 API Key（保存后生效）</span>
        </label>
        <label class="span-2">
          <span>API Base URL（可选）</span>
          <input
            v-model="form.deepseekBaseUrl"
            maxlength="256"
            placeholder="https://api.deepseek.com/v1"
          />
        </label>
        <label>
          <span>新建智能体默认模型</span>
          <input v-model="form.defaultModel" maxlength="64" placeholder="deepseek-chat" />
        </label>
      </div>

      <h3 style="margin-top: 22px; margin-bottom: 0">钉钉开放平台应用</h3>
      <p class="muted small">
        机器人通过 <code>robotCode</code> 发群消息时需用企业内部应用的 Client ID / Secret 换
        <code>accessToken</code>。可在此保存（写入数据库）；若已设置环境变量
        <code>DINGTALK_APP_KEY</code> / <code>DINGTALK_APP_SECRET</code> 则<strong>优先使用环境变量</strong>。
      </p>
      <p v-if="dingOpenConfigured" class="small muted">
        库中已保存凭证提示：Client ID <code>{{ dingKeyHint }}</code> · Secret
        <code>{{ dingSecretHint }}</code>
      </p>
      <p v-else class="small muted">尚未在库中保存钉钉 Client ID / Secret。</p>
      <div class="grid">
        <label>
          <span>钉钉 Client ID（AppKey，留空表示本次不修改）</span>
          <input
            v-model="form.dingTalkAppKey"
            type="password"
            autocomplete="off"
            maxlength="256"
            placeholder="填写新值以覆盖库中 Client ID"
          />
        </label>
        <label>
          <span>钉钉 Client Secret（留空表示本次不修改）</span>
          <input
            v-model="form.dingTalkAppSecret"
            type="password"
            autocomplete="off"
            maxlength="512"
            placeholder="与应用配套的 Secret"
          />
        </label>
        <label class="check span-2">
          <input v-model="form.clearDingTalkOpenApi" type="checkbox" />
          <span>清除已保存的钉钉 Client ID / Secret（保存后生效）</span>
        </label>
      </div>

      <div class="actions">
        <button class="btn primary" type="button" :disabled="saving" @click="save">
          {{ saving ? '保存中…' : '保存到数据库' }}
        </button>
        <span v-if="savedOk" class="muted small">已保存</span>
      </div>
    </section>

    <section v-if="!loading" class="card">
      <h2>飞书 Webhook（全局）</h2>
      <p class="muted small">
        在此填写的地址会保存到表 <code>global_feishu_target</code>；勾选「生成后推送」时，除各智能体自己的群外，还会向这里启用的地址各发一份。
        也可只在下方配置、智能体里不再重复填 Webhook。
      </p>
      <div v-for="(row, idx) in feishuRows" :key="idx" class="feishu-row">
        <label>
          <span>推送备注</span>
          <input v-model="row.displayName" maxlength="128" placeholder="如：全员通知群" />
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
      <button class="btn ghost" type="button" @click="addFeishuRow">+ 添加全局 Webhook</button>
      <p class="muted small" style="margin-top: 12px">
        修改后请点击上方「保存到数据库」，会<strong>整表替换</strong>全局 Webhook 列表（空行会被忽略）。
      </p>
    </section>

    <section v-if="!loading" class="card">
      <h2>钉钉（全局）</h2>
      <p class="muted small">
        保存到 <code>global_dingtalk_target</code>。<strong>每一行二选一</strong>：旧版自定义机器人填 Webhook；在
        <a href="https://open.dingtalk.com/document/dingstart/dingtalk-developer" target="_blank" rel="noopener noreferrer"
          >钉钉开放平台</a
        >
        创建企业内部应用并开通机器人后，填 <code>robotCode</code> + 群的 <code>openConversationId</code>（见
        <a
          href="https://open.dingtalk.com/document/orgapp/robot-sends-a-group-message"
          target="_blank"
          rel="noopener noreferrer"
          >机器人发送群聊消息</a
        >）。开放平台发群消息需在上方「钉钉开放平台应用」保存 Client ID/Secret，或配置环境变量
        <code>DINGTALK_APP_KEY</code> / <code>DINGTALK_APP_SECRET</code>（环境变量优先）。
      </p>
      <div v-for="(row, idx) in dingTalkRows" :key="'d' + idx" class="schedule-block" style="margin-top: 10px">
        <div class="feishu-row">
          <label>
            <span>推送备注</span>
            <input v-model="row.displayName" maxlength="128" placeholder="如：运营群" />
          </label>
          <label class="check inline">
            <input v-model="row.enabled" type="checkbox" />
            <span>启用</span>
          </label>
          <button class="btn ghost sm" type="button" @click="removeDingTalkRow(idx)">删除</button>
        </div>
        <label class="block">
          <span>Webhook URL（旧版自定义机器人，与下方二选一）</span>
          <input
            v-model="row.webhookUrl"
            maxlength="512"
            placeholder="https://oapi.dingtalk.com/robot/send?access_token=..."
          />
        </label>
        <p v-if="row.webhookSignHint" class="muted small" style="margin-top: 4px">{{ row.webhookSignHint }}</p>
        <label class="block">
          <span>加签密钥 SEC…（可选，与钉钉安全设置「加签」一致；留空保存则保留原密钥）</span>
          <input
            v-model="row.webhookSignSecret"
            type="password"
            autocomplete="off"
            maxlength="512"
            placeholder="填写新密钥以覆盖；不填则保留库中已保存的加签密钥"
          />
        </label>
        <label class="check block">
          <input v-model="row.clearWebhookSignSecret" type="checkbox" />
          <span>清除该行已保存的加签密钥（保存到数据库后生效）</span>
        </label>
        <label class="block">
          <span>安全关键词（可选）</span>
          <input
            v-model="row.webhookSecurityKeyword"
            maxlength="128"
            placeholder="机器人若启用「自定义关键词」，填后台配置的任一词；也可在环境变量 DINGTALK_WEBHOOK_KEYWORD 设全局默认"
          />
        </label>
        <div class="grid">
          <label>
            <span>robotCode</span>
            <input v-model="row.robotCode" maxlength="64" placeholder="开发者后台机器人编码" />
          </label>
          <label>
            <span>openConversationId</span>
            <input v-model="row.openConversationId" maxlength="512" placeholder="目标群的会话 ID（cid…）" />
          </label>
        </div>
      </div>
      <div class="feishu-row" style="margin-top: 12px; flex-wrap: wrap; gap: 8px">
        <button class="btn ghost" type="button" @click="addDingTalkRow">+ 添加钉钉目标</button>
        <button
          class="btn primary sm"
          type="button"
          :disabled="dingTestLoading || loading"
          @click="runDingTalkTestSend"
        >
          {{ dingTestLoading ? '测试中…' : '发送钉钉测试消息' }}
        </button>
      </div>
      <p v-if="dingTestHint" class="muted small" style="margin-top: 8px; color: #15803d">{{ dingTestHint }}</p>
      <p class="muted small" style="margin-top: 12px">
        保存时<strong>整表替换</strong>钉钉全局列表；空行忽略；勿在同一行同时填 Webhook 与 robotCode。「发送钉钉测试消息」会优先对<strong>已填
        Webhook</strong> 的行走自定义机器人文本推送（若填写了加签密钥或库中已有密钥，会自动带
        <code>timestamp</code> / <code>sign</code>）；若无 Webhook 行则对<strong>已填 robotCode + openConversationId</strong> 的行走开放平台发群消息（换票优先环境变量
        <code>DINGTALK_APP_KEY</code> / <code>DINGTALK_APP_SECRET</code>，否则用上方保存的 Client ID / Secret）。
      </p>
    </section>
  </div>
</template>
