import http from '@/api/http'
import { aiApi } from '@/api/ai'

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
})
