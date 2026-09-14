import { createPinia, setActivePinia } from 'pinia'
import { aiApi } from '@/api/ai'
import { useAiChatStore } from '@/stores/ai'

jest.mock('@/api/ai', () => ({
  aiApi: {
    createConversation: jest.fn(),
    listConversations: jest.fn(),
    listMessages: jest.fn(),
    sendMessage: jest.fn()
  }
}))

describe('AI chat store retry', () => {
  beforeEach(() => {
    setActivePinia(createPinia())
    localStorage.clear()
    aiApi.createConversation.mockReset().mockResolvedValue({ id: 12 })
    aiApi.listConversations.mockReset().mockResolvedValue({ records: [] })
    aiApi.listMessages.mockReset().mockResolvedValue({ records: [] })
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

  it('loads active conversations and switches message history', async () => {
    const store = useAiChatStore()
    localStorage.setItem('medicine_ai_conversation_7', '12')
    aiApi.listConversations.mockResolvedValue({
      records: [
        { id: 12, title: '感冒咨询', status: 'ACTIVE' },
        { id: 13, title: '用药咨询', status: 'ACTIVE' },
        { id: 14, title: '已关闭', status: 'CLOSED' }
      ]
    })
    aiApi.listMessages
      .mockResolvedValueOnce({ records: [{ id: 1, role: 'USER', content: '问题一' }] })
      .mockResolvedValueOnce({ records: [{ id: 2, role: 'USER', content: '问题二' }] })

    await store.initialize(7)
    expect(store.conversations.map(item => item.id)).toEqual([12, 13])
    expect(store.conversationId).toBe(12)
    expect(store.messages.at(-1).content).toBe('问题一')

    await store.selectConversation(7, 13)
    expect(store.conversationId).toBe(13)
    expect(store.messages.at(-1).content).toBe('问题二')
    expect(localStorage.getItem('medicine_ai_conversation_7')).toBe('13')
  })

  it('creates a separately selectable conversation', async () => {
    const store = useAiChatStore()
    await store.initialize(7)
    aiApi.createConversation.mockResolvedValue({ id: 21, title: '新对话 09-14 10:30', status: 'ACTIVE' })

    await store.createNewConversation(7)

    expect(store.conversationId).toBe(21)
    expect(store.conversations[0].id).toBe(21)
    expect(store.messages).toHaveLength(1)
    expect(aiApi.createConversation).toHaveBeenCalledWith(expect.stringMatching(/^新对话 \d{2}-\d{2} \d{2}:\d{2}$/))
  })
})
