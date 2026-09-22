import http from './http'

async function request(config) {
  const response = await http(config)
  return response.data
}

export const orderApi = {
  // 仅计算实时金额，不创建订单或锁库存。
  preview() {
    return request({ method: 'post', url: '/user/orders/preview' })
  },
  // 确认订单；data 中的 idempotencyKey 用于安全重试。
  create(data) {
    return request({ method: 'post', url: '/user/orders', data })
  },
  // 查询当前登录用户自己的订单。
  list(params = {}) {
    return request({ method: 'get', url: '/user/orders', params })
  },
  // 查询订单详情，后端会再次校验订单归属。
  detail(orderId) {
    return request({ method: 'get', url: `/user/orders/${orderId}` })
  },
  // 配送前全额模拟退款。
  refund(orderId, reason) {
    return request({ method: 'post', url: `/user/orders/${orderId}/refund`, data: { reason } })
  }
}
