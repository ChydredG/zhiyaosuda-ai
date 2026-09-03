import http from './http'

async function request(config) {
  const response = await http(config)
  return response.data
}

export const addressApi = {
  list() {
    return request({ method: 'get', url: '/user/addresses' })
  },
  create(data) {
    return request({ method: 'post', url: '/user/addresses', data })
  },
  update(id, data) {
    return request({ method: 'put', url: `/user/addresses/${id}`, data })
  },
  remove(id) {
    return request({ method: 'delete', url: `/user/addresses/${id}` })
  },
  setDefault(id) {
    return request({ method: 'put', url: `/user/addresses/${id}/default` })
  }
}
