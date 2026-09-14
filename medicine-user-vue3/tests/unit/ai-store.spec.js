import { createPinia, setActivePinia } from 'pinia'
import { aiApi } from '@/api/ai'
import { useAiChatStore } from '@/stores/ai'

jest.mock('@/api/ai', () => ({
  aiApi: {
    createConversation: jest.fn(),
    listMessages: jest.fn(),
    sendMessage: jest.fn()
  }
}))

describe('AI chat store retry', () => {
  beforeEach(() => {
    setActivePinia(createPinia())
    localStorage.clear()
    aiApi.createConversation.mockReset().mockResolvedValue({ id: 12 })
    aiApi.listMessages.mockReset()
    aiApi.sendMessage.mockReset()
  })

  it('reuses the failed requestId and does not append a second user message', async () => {
    const store = useAiChatStore()
    await store.initialize(7)
    aiApi.sendMessage
      .mockRejectedValueOnce(new Error('AI 服务暂时不可用'))
      .mockResolvedValueOnce({
        assistantMessage: {
          id: 30,
          requestId: 'server-keeps-the-client-id',
          role: 'ASSISTANT',
          content: '查询成功'
        }
      })

    await expect(store.send(7, '感冒灵有哪些规格？')).rejects.toThrow('AI 服务暂时不可用')

    const failedMessage = store.messages.find(message => message.retryable)
    const firstPayload = aiApi.sendMessage.mock.calls[0][1]
    expect(failedMessage.requestId).toBe(firstPayload.requestId)

    await store.retry(7, failedMessage)

    const secondPayload = aiApi.sendMessage.mock.calls[1][1]
    expect(secondPayload).toEqual(firstPayload)
    expect(store.messages.filter(message => message.role === 'user')).toHaveLength(1)
    expect(store.messages.some(message => message.retryable)).toBe(false)
    expect(store.messages.at(-1).content).toBe('查询成功')
  })
})
