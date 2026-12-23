import { createPinia, setActivePinia } from 'pinia'
import { useAiChatStore } from '@/stores/ai'
import { aiApi } from '@/api/ai'
import { citation } from '@/components/ai/reference'
import { entryVisible } from '@/components/ai/entryVisible'
import http from '@/api/http'

jest.mock('@/api/ai', () => ({ aiApi: { streamMessage: jest.fn(), listMessages: jest.fn() } }))
jest.mock('@/api/http', () => ({ post: jest.fn() }))

const ref = { title: '商品甲说明书 · 成分', source: '模拟来源', revision: 3, text: '合成章节', section: 'INGREDIENT' }
const reply = { id: 22, content: '已核实', role: 'ASSISTANT', safetyStatus: 'INFO',
  structuredContent: { riskLevel: 'CAUTION', needHumanHandoff: false, citation: ref } }

it('renders only a complete reference and drops it when history no longer verifies', async () => {
  expect(citation({ ...reply, safetyStatus: 'BLOCKED' })).toBeNull()
  expect(citation({ ...reply, structuredContent: { ...reply.structuredContent, needHumanHandoff: true } })).toBeNull()
  for (const invalid of [{ revision: 0 }, { source: '' }, { section: 'USER' }, { text: ' ' }]) {
    expect(citation({ ...reply, structuredContent: { ...reply.structuredContent, citation: { ...ref, ...invalid } } })).toBeNull()
  }
  setActivePinia(createPinia())
  const store = useAiChatStore()
  store.currentUserId = 7
  store.initialized = true
  store.conversationId = 13
  aiApi.streamMessage.mockResolvedValue({ assistantMessage: reply })
  await store.send(7, '商品甲说明书列了哪些成分？')
  expect(store.messages.at(-1).citation.text).toBe('合成章节')
  aiApi.listMessages.mockResolvedValue({ records: [{ ...reply, content: '暂时无法核实', structuredContent: {} }] })
  await store.initialize(7)
  expect(aiApi.listMessages).toHaveBeenCalledTimes(1)
  expect(store.messages.at(-1).citation).toBeNull()
  expect(JSON.stringify(store.messages)).not.toContain('合成章节')
})

it('counts a visible entry once, without a thread, identity or content', () => {
  const original = window.IntersectionObserver
  const disconnect = jest.fn()
  let callback
  window.IntersectionObserver = jest.fn(cb => {
    callback = cb
    return { observe: jest.fn(), disconnect }
  })
  try {
    const el = document.createElement('button')
    el.innerText = 'TEST_PRIVATE_TEXT'
    http.post.mockResolvedValue({})
    entryVisible.mounted(el, { value: 'TEST_PERSON' })
    expect(window.IntersectionObserver).not.toHaveBeenCalled()
    entryVisible.mounted(el, { value: 'SUPPORT' })
    callback([{ isIntersecting: false }])
    expect(http.post).not.toHaveBeenCalled()
    callback([{ isIntersecting: true }])
    entryVisible.updated(el, { value: 'SUPPORT' })
    expect(window.IntersectionObserver).toHaveBeenCalledTimes(1)
    expect(http.post).toHaveBeenCalledWith('/user/agent/reception/display', { target: 'SUPPORT' })
    entryVisible.unmounted(el)
    callback([{ isIntersecting: true }])
    expect(http.post).toHaveBeenCalledTimes(1)
  } finally {
    window.IntersectionObserver = original
  }
})
