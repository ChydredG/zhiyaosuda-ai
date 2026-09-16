import http from './http'

export const riderApi = {
  page(params = { current: 1, size: 100 }) {
    return http.get('/admin/riders/page', { params }).then(result => result.data)
  },
  create(data) {
    return http.post('/admin/riders', data).then(result => result.data)
  },
  update(id, data) {
    return http.put(`/admin/riders/${id}`, data).then(result => result.data)
  },
  remove(id) {
    return http.delete(`/admin/riders/${id}`)
  }
}
