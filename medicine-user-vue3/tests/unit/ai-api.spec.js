import http from '@/api/http'
import { aiApi } from '@/api/ai'
import { TextDecoder } from 'util'

global.TextDecoder = TextDecoder

jest.mock('@/api/http', () => ({
  __esModule: true,
  default: jest.fn()
}))

describe('aiApi', () => {
  beforeEach(() => {
    http.mockReset()
    http.mockResolvedValue({ data: { id: 1 } })
  })

  it('creates a conversation with the agreed endpoint', async () => {
    await expect(aiApi.createConversation()).resolves.toEqual({ id: 1 })
    expect(http).toHaveBeenCalledWith({
      method: 'post',
      url: '/user/agent/conversations',
      data: {}
    })
  })

  it('only sends the round identifiers on cancel and the task id on discard', async () => {
    await aiApi.cancelRound(13, 'req-1', 7)
    expect(http).toHaveBeenCalledWith({
      method: 'post',
      url: '/user/agent/conversations/13/messages/cancel',
      data: { requestId: 'req-1', executionVersion: 7 }
    })
    await aiApi.dismissTask(13, 'abc')
    expect(http).toHaveBeenCalledWith({
      method: 'delete',
      url: '/user/agent/conversations/13/tasks/abc'
    })
  })

  it('loads conversation messages with paging parameters', async () => {
    await aiApi.listMessages(12, { size: 50 })
    expect(http).toHaveBeenCalledWith({
      method: 'get',
      url: '/user/agent/conversations/12/messages',
      params: { size: 50 }
    })
  })

  it('sends requestId and message and allows a longer AI timeout', async () => {
    const payload = { requestId: 'request-1', message: '我有些流鼻涕' }
    await aiApi.sendMessage(12, payload)
    expect(http).toHaveBeenCalledWith({
      method: 'post',
      url: '/user/agent/conversations/12/messages',
      data: payload,
      timeout: 60000,
      signal: undefined
    })
  })

  it('parses named SSE events from the streaming endpoint', async () => {
    localStorage.setItem('medicine_user_token', 'test-token')
    const frames = [
      'event: delta\ndata: {"text":"感冒"}\n\n',
      'event: result\ndata: {"assistantMessage":{"content":"感冒用药建议"}}\n\n'
    ]
    const reader = {
      read: jest.fn()
        .mockResolvedValueOnce({ value: Buffer.from(frames[0]), done: false })
        .mockResolvedValueOnce({ value: Buffer.from(frames[1]), done: false })
        .mockResolvedValueOnce({ value: undefined, done: true })
    }
    global.fetch = jest.fn().mockResolvedValue({
      ok: true,
      body: { getReader: () => reader }
    })
    const delta = jest.fn()

    const result = await aiApi.streamMessage(
      12,
      { requestId: 'request-stream', message: '感冒了' },
      { delta }
    )

    expect(delta).not.toHaveBeenCalled()
    expect(result.assistantMessage.content).toBe('感冒用药建议')
    expect(global.fetch).toHaveBeenCalledWith(
      '/api/user/agent/conversations/12/messages/stream',
      expect.objectContaining({
        method: 'POST',
        headers: expect.objectContaining({ Authorization: 'Bearer test-token' })
      })
    )
  })
})
