import http from './http'

export const orderApi = {
  page(params) {
    return http.get('/admin/orders/page', { params }).then(result => result.data)
  },
  refund(id, reason) {
    return http.post(`/admin/orders/${id}/refund`, { reason }).then(result => result.data)
  },
  prepare(id) {
    return http.post(`/admin/orders/${id}/prepare`).then(result => result.data)
  },
  assignRider(id, riderId) {
    return http.post(`/admin/orders/${id}/assign-rider`, { riderId }).then(result => result.data)
  }
}
