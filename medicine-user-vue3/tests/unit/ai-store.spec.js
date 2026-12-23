import { createPinia, setActivePinia } from 'pinia'
import { aiApi } from '@/api/ai'
import { useAiChatStore } from '@/stores/ai'

jest.mock('@/api/ai', () => ({
  aiApi: {
    createConversation: jest.fn(),
    listConversations: jest.fn(),
    listMessages: jest.fn(),
    sendMessage: jest.fn(),
    cancelRound: jest.fn(),
    dismissTask: jest.fn(),
    streamMessage: jest.fn()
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
    aiApi.cancelRound.mockReset()
    aiApi.dismissTask.mockReset()
    aiApi.streamMessage.mockReset()
  })

  it('reuses the failed requestId and does not append a second user message', async () => {
    const store = useAiChatStore()
    await store.initialize(7)
    aiApi.streamMessage
      .mockRejectedValueOnce(new Error('AI 服务暂时不可用'))
      .mockImplementationOnce(async (conversationId, payload, handlers) => {
        const response = {
          assistantMessage: {
            id: 30,
            requestId: 'server-keeps-the-client-id',
            role: 'ASSISTANT',
            content: '查询成功'
          }
        }
        handlers.result(response)
        return response
      })

    await expect(store.send(7, '感冒灵有哪些规格？')).rejects.toThrow('AI 服务暂时不可用')

    const failedMessage = store.messages.find(message => message.retryable)
    const firstPayload = aiApi.streamMessage.mock.calls[0][1]
    expect(failedMessage.requestId).toBe(firstPayload.requestId)

    await store.retry(7, failedMessage)

    const secondPayload = aiApi.streamMessage.mock.calls[1][1]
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

  it('starts a clean local draft without creating a backend conversation', async () => {
    const store = useAiChatStore()
    aiApi.listConversations.mockResolvedValue({
      records: [{ id: 12, title: '感冒咨询', status: 'ACTIVE' }]
    })
    aiApi.listMessages.mockResolvedValue({ records: [{ id: 1, role: 'USER', content: '旧问题' }] })
    await store.initialize(7)

    await store.startNewConversation(7)

    expect(store.conversationId).toBeNull()
    expect(store.conversations.map(item => item.id)).toEqual([12])
    expect(store.messages).toHaveLength(1)
    expect(aiApi.createConversation).not.toHaveBeenCalled()
    expect(localStorage.getItem('medicine_ai_conversation_7')).toBeNull()
  })

  it('creates the draft on first send and applies the summarized title', async () => {
    const store = useAiChatStore()
    await store.initialize(7)
    await store.startNewConversation(7)
    aiApi.createConversation.mockResolvedValue({ id: 21, title: '新对话', status: 'ACTIVE' })
    aiApi.streamMessage.mockImplementation(async (conversationId, payload, handlers) => {
      const response = {
        conversationTitle: '夜间干咳用药咨询',
        assistantMessage: { id: 30, role: 'ASSISTANT', content: '请补充是否发热。' }
      }
      expect(handlers.delta).toBeUndefined()
      expect(handlers.replace).toBeUndefined()
      handlers.phase({ code: 'ANALYZING', message: 'UNVERIFIED' })
      expect(store.streamingStatus).not.toContain('UNVERIFIED')
      expect(store.messages.at(-1).role).toBe('user')
      handlers.result(response)
      return response
    })

    await store.send(7, '晚上一直干咳，没有发烧')

    expect(aiApi.createConversation).toHaveBeenCalledWith()
    expect(aiApi.createConversation).toHaveBeenCalledTimes(1)
    expect(store.conversationId).toBe(21)
    expect(store.conversations[0].title).toBe('夜间干咳用药咨询')
  })
  it('does not retry a conflicting request', async () => {
    const store = useAiChatStore()
    await store.initialize(7)
    aiApi.streamMessage.mockRejectedValueOnce(Object.assign(new Error('conflict'), { retryable: false }))
    await expect(store.send(7, '问题')).rejects.toThrow('conflict')
    const failed = store.messages.at(-1)
    expect(failed.retryable).toBe(false)
    await store.retry(7, failed)
    expect(aiApi.streamMessage).toHaveBeenCalledTimes(1)
  })

  it('only displays reviewed cards on a history reload', async () => {
    const store = useAiChatStore()
    const card = { spuId: 11, skuId: 101 }
    const structuredContent = { riskLevel: 'SELF_CARE', recommendations: [card] }
    aiApi.listMessages.mockResolvedValueOnce({ records: [
      { id: 1, role: 'ASSISTANT', safetyStatus: 'PASS', structuredContent },
      { id: 2, role: 'ASSISTANT', safetyStatus: 'VERIFIED', structuredContent },
      { id: 3, role: 'ASSISTANT', safetyStatus: 'BLOCKED', structuredContent: {
        ...structuredContent, riskLevel: 'HIGH', needHumanHandoff: true
      } }
    ] })
    await store.loadConversationMessages(7, 12)
    expect(store.messages.slice(1).map(message => message.recommendations)).toEqual([[], [card], []])
    expect(store.messages.at(-1).needHumanHandoff).toBe(true)
  })

  const stock = { id: 'a'.repeat(32), label: '查询库存' }
  const refund = { id: 'b'.repeat(32), label: '申请退款' }

  async function start() {
    const store = useAiChatStore()
    aiApi.listConversations.mockResolvedValue({ records: [{ id: 12, status: 'ACTIVE' }, { id: 13, status: 'ACTIVE' }] })
    aiApi.listMessages.mockResolvedValueOnce({ records: [], pendingTasks: [stock, refund, { id: 'bad' }] })
    await store.initialize(7)
    let release
    let hooks
    let signal
    let started
    const ready = new Promise(resolve => { started = resolve })
    const promise = new Promise((resolve, reject) => { release = { resolve, reject } })
    aiApi.streamMessage.mockImplementationOnce((id, payload, handlers, abortSignal) => {
      hooks = handlers
      signal = abortSignal
      handlers.start({ conversationId: id, requestId: payload.requestId, executionVersion: 9 })
      started()
      return promise
    })
    const sending = store.send(7, '查商品甲')
    await ready
    return { store, sending, release, hooks, signal }
  }

  const response = { assistantMessage: { id: 25, content: '已核对' }, pendingTasks: [stock] }

  it('A17 ignores delayed results and duplicate cancels only after confirmation', async () => {
    const { store, sending, release, hooks, signal } = await start()
    const id = store.activeRound.requestId
    aiApi.cancelRound.mockResolvedValueOnce({ status: 'CANCELLED' })
    await Promise.all([store.cancel(), store.cancel()])
    expect(aiApi.cancelRound).toHaveBeenCalledTimes(1)
    expect(aiApi.cancelRound).toHaveBeenCalledWith(12, id, 9)
    expect(signal.aborted).toBe(true)
    hooks.phase({ code: 'VERIFYING' })
    hooks.result(response)
    release.resolve(response)
    await sending
    expect(store.messages.at(-1).content).toBe('本次请求已取消。')
    expect(store.messages.some(m => m.retryable)).toBe(false)
    expect(store.sending).toBe(false)
  })

  it('A10 fetches a committed receipt using the same id if the stream fails during cancellation', async () => {
    const { store, release, sending } = await start()
    aiApi.cancelRound.mockResolvedValueOnce({ status: 'COMMITTED' })
    aiApi.sendMessage.mockResolvedValueOnce(response)
    const cancel = store.cancel()
    release.reject(new Error('lost stream'))
    await Promise.all([sending, cancel])
    expect(aiApi.sendMessage).toHaveBeenCalledWith(12, aiApi.streamMessage.mock.calls[0][1])
    expect(store.messages.filter(m => m.content === '已核对')).toHaveLength(1)
    expect(store.messages.some(m => m.error || m.content.includes('取消'))).toBe(false)
  })

  it('never reports an unconfirmed cancellation', async () => {
    const { store, release, sending, signal } = await start()
    aiApi.cancelRound.mockResolvedValueOnce({ status: 'STALE' })
    await expect(store.cancel()).rejects.toThrow('未能确认取消')
    expect(signal.aborted).toBe(false)
    release.resolve(response)
    await sending
    expect(store.messages.at(-1).content).toBe('已核对')
  })

  it('detaches a switched stream and ignores stale failures, phases and results', async () => {
    const { store, release, sending, hooks, signal } = await start()
    await store.selectConversation(7, 13)
    expect(signal.aborted).toBe(true)
    hooks.result(response)
    hooks.phase({ code: 'VERIFYING' })
    release.reject(new Error('old session'))
    await sending
    expect(store.conversationId).toBe(13)
    expect(store.messages).toHaveLength(1)
    expect(store.pendingTasks).toEqual([])
    expect(aiApi.cancelRound).not.toHaveBeenCalled()
  })

  it('discards without generating and resumes by id only, preserving it on retry', async () => {
    const { store, release, sending } = await start()
    release.resolve({ ...response, pendingTasks: [stock, refund] })
    await sending
    aiApi.dismissTask.mockResolvedValueOnce([stock])
    await Promise.all([store.handleTask(7, refund.id, false), store.handleTask(7, refund.id, false)])
    expect(aiApi.dismissTask).toHaveBeenCalledTimes(1)
    expect(store.pendingTasks).toEqual([stock])
    aiApi.streamMessage.mockRejectedValueOnce(new Error('timeout'))
    const resume = store.handleTask(7, stock.id, true)
    await store.handleTask(7, stock.id, true)
    await expect(resume).rejects.toThrow('timeout')
    const payload = aiApi.streamMessage.mock.calls[1][1]
    expect(payload).toEqual({ taskId: stock.id, requestId: expect.any(String) })
    aiApi.streamMessage.mockResolvedValueOnce({ ...response, pendingTasks: [] })
    await store.retry(7, store.messages.at(-1))
    expect(aiApi.streamMessage.mock.calls[2][1]).toEqual(payload)
    expect(store.pendingTasks).toEqual([])
  })

  it('does not replay a detached failed request into another conversation', async () => {
    const { store, release, sending } = await start()
    release.reject(new Error('timeout'))
    await expect(sending).rejects.toThrow('timeout')
    const failed = store.messages.at(-1)
    await store.selectConversation(7, 13)
    await store.retry(7, failed)
    expect(aiApi.streamMessage).toHaveBeenCalledTimes(1)
    expect(store.messages).toHaveLength(1)
  })
})
