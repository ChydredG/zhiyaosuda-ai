import http from './http'

export const inventoryApi = {
  lowStock(params) {
    return http.get('/admin/inventory/low-stock', { params }).then(result => result.data)
  },
  changes(params) {
    return http.get('/admin/inventory/changes/page', { params }).then(result => result.data)
  },
  adjust(data) {
    return http.post('/admin/inventory/adjust', data).then(result => result.data)
  }
}
