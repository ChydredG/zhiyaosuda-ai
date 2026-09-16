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
  detail(id) {
    return request({ method: 'get', url: `/user/orders/${id}` })
  }
}
