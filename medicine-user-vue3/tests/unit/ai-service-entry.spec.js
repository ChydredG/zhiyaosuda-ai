import { createPinia, setActivePinia } from 'pinia'
import { aiApi } from '@/api/ai'
import { useAiChatStore } from '@/stores/ai'
import { serviceAction } from '@/components/ai/serviceAction'

jest.mock('@/api/ai', () => ({
  aiApi: { listMessages: jest.fn(), streamMessage: jest.fn() }
}))

const contact = { version: 1, kind: 'CONTACT', target: 'SUPPORT', available: true, url: 'https://support.example.test/chat' }
function reply(action, status = 'INFO') {
  return {
    role: 'ASSISTANT', id: 2, safetyStatus: status, content: '请联系平台客服。',
    structuredContent: { needHumanHandoff: false, riskLevel: 'CAUTION', recommendations: [],
      missingQuestions: status === 'ASK' ? ['请选择服务对象'] : [], serviceAction: action }
  }
}

it('uses the same approved entry on receipt, history and replay without duplicating a result', async () => {
  setActivePinia(createPinia())
  const store = useAiChatStore()
  store.initialized = true
  store.currentUserId = 7
  store.conversationId = 13
  const assistantMessage = reply(contact)
  aiApi.streamMessage.mockImplementationOnce(async (id, payload, handlers) => {
    handlers.result({ assistantMessage })
    handlers.result({ assistantMessage })
    return { assistantMessage }
  })
  await store.send(7, '退款太慢了，我要转人工')
  expect(store.messages).toHaveLength(3)
  const received = store.messages.at(-1)
  expect(received.needHumanHandoff).toBe(false)
  expect(received.serviceAction).toEqual({ kind: 'CONTACT', label: '平台客服', href: contact.url })
  aiApi.listMessages.mockResolvedValueOnce({ records: [assistantMessage, reply(undefined)] })
  await store.loadConversationMessages(7, 13)
  expect(store.messages[1].serviceAction).toEqual(received.serviceAction)
  expect(store.messages[2].serviceAction).toBeNull()
})

it('shows a choice only for ASK and no active link for offline clinicians', () => {
  const choice = { version: 1, kind: 'CHOOSE' }
  expect(serviceAction(reply(choice, 'ASK')).labels).toEqual(['平台客服', '药师', '医师'])
  expect(serviceAction(reply(choice))).toBeNull()
  const offline = { ...contact, target: 'CLINICIAN', available: false }
  expect(serviceAction(reply(offline))).toEqual({ kind: 'CONTACT', label: '医师' })
})

it.each(['CART', 'ORDERS'])('uses local %s navigation and ignores arbitrary URLs', target => {
  const nav = serviceAction(reply({ ...contact, kind: 'NAVIGATE', target }))
  expect(nav.to).toBe('/' + target.toLowerCase())
  expect(nav.href).toBeUndefined()
})

it.each([
  { version: 2 }, { kind: 'CONNECTED' }, { target: 'ANY' }, { target: 'constructor' },
  { available: 'true' }, { url: 'javascript:alert(1)' }, { url: 'http://example.test' },
  { url: 'https://name@example.test' }, { url: '//example.test' }
])('rejects invalid actions %j', patch => {
  expect(serviceAction(reply({ ...contact, ...patch }))).toBeNull()
})

it('rejects unreviewed or contradictory contacts', () => {
  for (const status of ['PASS', 'VERIFIED', 'BLOCKED', 'LEGACY', 'ASK']) {
    expect(serviceAction(reply(contact, status))).toBeNull()
  }
  for (const patch of [{ riskLevel: 'HIGH' }, { needHumanHandoff: true }, { recommendations: [{}] }]) {
    const message = reply(contact)
    Object.assign(message.structuredContent, patch)
    expect(serviceAction(message)).toBeNull()
  }
})
