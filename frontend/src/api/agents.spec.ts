import axios from 'axios'
import { describe, expect, it, vi } from 'vitest'
import {
  createHttp,
  getAgentPushPreview,
  getApiMessage,
  listAgents,
  newsDigest,
  tryAgent,
} from './agents'

describe('getApiMessage', () => {
  it('reads backend message field', () => {
    const err = new axios.AxiosError('x')
    err.response = { status: 400, data: { message: 'bad' } } as never
    expect(getApiMessage(err)).toBe('bad')
  })

  it('falls back to status', () => {
    const err = new axios.AxiosError('x')
    err.response = { status: 502, data: {} } as never
    expect(getApiMessage(err)).toBe('HTTP 502')
  })
})

describe('listAgents / tryAgent', () => {
  it('parses success', async () => {
    const client = createHttp()
    vi.spyOn(client, 'get').mockResolvedValue({ data: [{ id: 1, name: 'a' }] } as never)
    const rows = await listAgents(client)
    expect(rows[0].name).toBe('a')
  })

  it('tryAgent throws on failure', async () => {
    const client = createHttp()
    vi.spyOn(client, 'post').mockRejectedValue(new axios.AxiosError('fail'))
    await expect(tryAgent(1, 'hi', undefined, client)).rejects.toBeTruthy()
  })

  it('newsDigest posts body or flags', async () => {
    const client = createHttp()
    const post = vi.spyOn(client, 'post').mockResolvedValue({ data: { digest: 'x' } } as never)
    await newsDigest(2, undefined, client)
    expect(post).toHaveBeenCalledWith('/agents/2/news-digest', {})
    await newsDigest(2, { rawSnippets: '  hi  ' }, client)
    expect(post).toHaveBeenCalledWith('/agents/2/news-digest', { rawSnippets: 'hi' })
    await newsDigest(2, { deliverToFeishu: true }, client)
    expect(post).toHaveBeenCalledWith('/agents/2/news-digest', { deliverToFeishu: true })
  })

  it('tryAgent posts deliverToFeishu when requested', async () => {
    const client = createHttp()
    const post = vi.spyOn(client, 'post').mockResolvedValue({ data: { reply: 'ok' } } as never)
    await tryAgent(3, 'hello', { deliverToFeishu: true }, client)
    expect(post).toHaveBeenCalledWith('/agents/3/try', { userMessage: 'hello', deliverToFeishu: true })
  })

  it('getAgentPushPreview GETs push-preview', async () => {
    const client = createHttp()
    const get = vi
      .spyOn(client, 'get')
      .mockResolvedValue({ data: { totalCount: 0, targets: [] } } as never)
    const p = await getAgentPushPreview(9, client)
    expect(get).toHaveBeenCalledWith('/agents/9/push-preview')
    expect(p.totalCount).toBe(0)
  })
})
