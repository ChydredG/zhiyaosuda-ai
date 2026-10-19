import http from './http'

export const riderApi = {
  sendSmsCode(phone) {
    return http.post('/auth/sms-code', { phone })
  },
  login(payload) {
    return http.post('/auth/login', payload)
  },
  profile() {
    return http.get('/profile')
  },
  stats() {
    return http.get('/profile/stats')
  },
  updateWorkStatus(workStatus) {
    return http.put('/profile/work-status', { workStatus })
  },
  logout() {
    return http.post('/auth/logout')
  },
  orders(status) {
    return http.get('/orders', { params: { status } })
  },
  orderDetail(id) {
    return http.get(`/orders/${id}`)
  },
  updateOrder(id, action, payload = {}) {
    return http.post(`/orders/${id}/${action}`, payload)
  }
}
