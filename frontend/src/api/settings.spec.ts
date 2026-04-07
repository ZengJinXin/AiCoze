import { describe, expect, it, vi } from 'vitest'
import { fetchSettings, saveSettings } from './settings'

describe('settings API', () => {
  it('fetchSettings maps globalFeishuTargets', async () => {
    const client = (await import('./agents')).createHttp()
    vi.spyOn(client, 'get').mockResolvedValue({
      data: {
        deepseekBaseUrl: '',
        defaultModel: 'deepseek-chat',
        deepseekApiKeyConfigured: false,
        deepseekApiKeyHint: null,
        globalFeishuTargets: [{ webhookUrl: 'https://x/hook', displayName: 'a', enabled: true }],
      },
    } as never)
    const s = await fetchSettings(client)
    expect(s.globalFeishuTargets).toHaveLength(1)
    expect(s.globalFeishuTargets[0].webhookUrl).toBe('https://x/hook')
  })

  it('saveSettings sends globalFeishuTargets in body', async () => {
    const client = (await import('./agents')).createHttp()
    const put = vi.spyOn(client, 'put').mockResolvedValue({ data: {} } as never)
    await saveSettings(
      {
        updateDeepseekApiKey: false,
        globalFeishuTargets: [{ webhookUrl: 'https://open.feishu.cn/hook', enabled: true }],
      },
      client,
    )
    expect(put).toHaveBeenCalledWith('/settings', {
      updateDeepseekApiKey: false,
      globalFeishuTargets: [{ webhookUrl: 'https://open.feishu.cn/hook', enabled: true }],
    })
  })
})
