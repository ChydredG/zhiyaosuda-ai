import http from './http'

async function request(config) {
  const response = await http(config)
  return response.data
}

export const orderApi = {
  preview() {
    return request({ method: 'get', url: '/user/orders/preview' })
  },
  submit(data) {
    return request({ method: 'post', url: '/user/orders', data })
  },
  list(status) {
    return request({ method: 'get', url: '/user/orders', params: status ? { status } : {} })
  },
  page(params) {
    return request({ method: 'get', url: '/user/orders/page', params })
  },
  detail(id) {
    return request({ method: 'get', url: `/user/orders/${id}` })
  },
  cancel(id, reason) {
    return request({ method: 'post', url: `/user/orders/${id}/cancel`, data: { reason } })
  }
}
