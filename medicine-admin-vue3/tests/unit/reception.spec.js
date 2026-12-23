import { mount, flushPromises } from '@vue/test-utils'
import http from '@/api/http'
import ReceptionView from '@/views/ReceptionView.vue'

jest.mock('@/api/http', () => ({ get: jest.fn(), post: jest.fn() }))
const queue = { data: { target: 'PHARMACIST', accepting: false, tickets: [{ id: 31, state: 'QUEUING' }] } }
const mine = { data: { target: 'PHARMACIST', accepting: false, tickets: [{ id: 31, state: 'HUMAN_SERVING' }] } }
const ticket = { data: { id: 31, state: 'HUMAN_SERVING', summary: '用户已同意分享', messages: [] } }
let view
beforeEach(() => {
  jest.resetAllMocks()
  Object.defineProperty(window, 'crypto', { configurable: true, value: { getRandomValues: a => a.fill(123) } })
})
afterEach(() => view.unmount())

it('requires a verified account and never treats denial as an empty work queue', async () => {
  http.get.mockRejectedValueOnce(Object.assign(new Error('权限未开通'), { status: 400 }))
  view = mount(ReceptionView)
  await flushPromises()
  expect(view.text()).toContain('权限未开通')
  expect(view.find('aside').exists()).toBe(false)
})

it('allows draining existing jobs and recovers a lost claim receipt without resubmission', async () => {
  http.get.mockResolvedValueOnce(queue).mockResolvedValueOnce(mine).mockResolvedValueOnce(ticket)
  http.post.mockRejectedValueOnce(new Error('lost'))
  view = mount(ReceptionView)
  await flushPromises()
  expect(view.text()).toContain('药师接待')
  expect(view.text()).toContain('仅处理存量')
  expect(view.text()).not.toContain('用户已同意分享')
  await view.get('.ticket').trigger('click')
  await flushPromises()
  expect(view.text()).toContain('用户已同意分享')
  expect(http.post).toHaveBeenCalledTimes(1)
  http.post.mockResolvedValueOnce(ticket)
  http.get.mockResolvedValueOnce(mine).mockResolvedValueOnce(ticket)
  await view.get('textarea').setValue('您好')
  await view.get('form').trigger('submit')
  await flushPromises()
  expect(http.post).toHaveBeenLastCalledWith('/admin/agent/reception/31',
    expect.objectContaining({ ticketId: 31, text: '您好', action: 'MESSAGE' }))
  http.post.mockResolvedValueOnce({ data: { state: 'COMPLETED' } })
  http.get.mockResolvedValueOnce({ data: { ...mine.data, tickets: [] } })
  await view.get('form button[type=button]').trigger('click')
  await flushPromises()
  expect(view.find('textarea').exists()).toBe(false)
})
