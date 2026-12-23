import { mount, flushPromises } from '@vue/test-utils'
import http from '@/api/http'
import ReceptionPanel from '@/components/ai/ReceptionPanel.vue'
import { serviceAction } from '@/components/ai/serviceAction'

jest.mock('@/api/http', () => ({ get: jest.fn(), post: jest.fn() }))
const base = { orderRead: true, directory: true, channels: ['SUPPORT', 'PHARMACIST'], topics: ['订单状态', '退款进度'] }
const receipt = (state, key) => ({ data: { ...base, ticket: { id: 9, target: 'SUPPORT', state, requestId: key, messages: [] } } })
let panel, changed
const button = text => panel.findAll('button').find(b => b.text().includes(text))
beforeEach(async () => {
  jest.resetAllMocks()
  Object.defineProperty(window, 'crypto', { configurable: true, value: { getRandomValues: a => a.fill(12) } })
  http.get.mockResolvedValue({ data: base })
  changed = jest.fn()
  panel = mount(ReceptionPanel, { props: { conversation: 13, onChange: changed }, global: { stubs: { RouterLink: true } } })
  await flushPromises()
})
afterEach(() => panel.unmount())

it('H01 H07 H08 only an explicit click submits to the selected recipient', async () => {
  await button('人工服务').trigger('click')
  expect(panel.text()).toContain('医师暂未开通')
  expect(panel.findAll('a')).toHaveLength(0)
  await panel.findAll('button').filter(b => b.text() === '申请接待')[1].trigger('click')
  await panel.get('input').setValue(true)
  await panel.get('textarea').setValue('药师专属摘要')
  await button('仅查看渠道').trigger('click')
  expect(http.post).not.toHaveBeenCalled()
  await button('申请接待').trigger('click')
  expect(panel.text()).not.toContain('药师专属摘要')
  expect(panel.get('input').element.checked).toBe(false)
  http.post.mockResolvedValue(receipt('QUEUING','test'))
  await panel.get('form').trigger('submit')
  await flushPromises()
  expect(http.post).toHaveBeenCalledWith('/user/agent/conversations/13/reception', {
    action: 'SUBMIT', purpose: 'TRADE_HELP', target: 'SUPPORT', confirmed: true,
    share: false, text: '', requestId: expect.any(String), ticketId: null
  })
  expect(panel.text()).toContain('排队中')
  expect(panel.text()).not.toContain('已接入')
})

it('H02 a missing receipt triggers lookup and reuses its key before accepting a human event', async () => {
  panel.vm.choose('SUPPORT')
  await flushPromises()
  http.post.mockRejectedValueOnce(new Error('timeout'))
  const form = panel.get('form')
  await Promise.all([form.trigger('submit'), form.trigger('submit')])
  await flushPromises()
  expect(http.post).toHaveBeenCalledTimes(1)
  const key = http.post.mock.calls[0][1].requestId
  expect(http.get).toHaveBeenCalledTimes(2)
  http.post.mockResolvedValueOnce(receipt('QUEUING',key))
  await panel.get('form').trigger('submit')
  await flushPromises()
  expect(http.post.mock.calls[1][1].requestId).toBe(key)
  expect(panel.text()).not.toContain('已接入')
  http.post.mockResolvedValueOnce(receipt('HUMAN_SERVING',key))
  await button('取消排队').trigger('click')
  await flushPromises()
  expect(panel.text()).toContain('已接入平台客服')
  expect(panel.emitted('change').at(-1)[0].ticket.state).toBe('HUMAN_SERVING')
})

it.each(['R15','R19','R22','R38','R41'])('%s requires a choice and handles verified, missing and expired records', async id => {
  const ask = ['R38','R41'].includes(id)
  const action = serviceAction({ role: 'ASSISTANT', safetyStatus: ask ? 'ASK' : 'INFO',
    structuredContent: { riskLevel: 'CAUTION', needHumanHandoff: false, recommendations: [],
      missingQuestions: ask ? ['哪一笔'] : [], serviceAction: { version: 1, kind: 'NAVIGATE', target: 'ORDERS' } } })
  expect(action.to).toBe('/orders')
  const items = [{ id: 43, suffix: '1234', status: 'COMPLETED', updated: '2026-05-01 15:08:12' }, { id: 44, suffix: '3322' }]
  http.get.mockResolvedValueOnce({ data: items })
  await button('查本人订单').trigger('click')
  await flushPromises()
  expect(panel.get('select').element.value).toBe('')
  http.get.mockResolvedValueOnce({ data: [{ ...items[0], delivery: 'COMPLETED', refunded: true }] })
  await panel.get('select').setValue('43')
  await flushPromises()
  expect(panel.text()).toContain('已送达')
  expect(panel.text()).toContain('平台已记录退款')
  expect(panel.text()).not.toContain('已到账')
  http.get.mockResolvedValueOnce({ data: [items[1]] })
  await panel.get('select').setValue('44')
  await flushPromises()
  expect(panel.text()).toContain('暂无配送进度')
  expect(panel.text()).toContain('暂无可核实的退款记录')
  http.get.mockRejectedValueOnce(new Error())
  await panel.get('select').setValue('43')
  await flushPromises()
  expect(panel.text()).toContain('已失效')
  expect(panel.text()).not.toContain('已送达')
  expect(http.post).not.toHaveBeenCalled()
})

it('ignores a previous conversation response after unmount', async () => {
  let resolve
  http.post.mockImplementation(() => new Promise(r => { resolve = r }))
  panel.vm.choose('SUPPORT')
  await flushPromises()
  await panel.get('form').trigger('submit')
  panel.unmount()
  resolve(receipt('HUMAN_SERVING','old'))
  await flushPromises()
  expect(changed).toHaveBeenCalledTimes(1)
})

it('allows inspection before a first AI message and requests a session without submitting', async () => {
  panel.unmount()
  panel = mount(ReceptionPanel, { props: { conversation: 0 }, global: { stubs: { RouterLink: true } } })
  await flushPromises()
  expect(http.get).toHaveBeenLastCalledWith('/user/agent/reception')
  await button('人工服务').trigger('click')
  await button('新建会话后可申请').trigger('click')
  expect(panel.emitted('start')).toHaveLength(1)
  expect(http.post).not.toHaveBeenCalled()
})
