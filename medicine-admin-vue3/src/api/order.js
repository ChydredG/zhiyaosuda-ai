import http from './http'

async function data(promise) {
  const response = await promise
  return response.data
}

export const adminOrderApi = {
  // 管理端订单分页及筛选。
  list(params) { return data(http.get('/admin/orders', { params })) },
  // 待处理 → 备货中。
  prepare(orderId) { return data(http.post(`/admin/orders/${orderId}/prepare`)) },
  // 备货中 → 配送中，同时占用骑手。
  assignRider(orderId, riderId) { return data(http.post(`/admin/orders/${orderId}/assign-rider`, { riderId })) },
  // 配送中 → 已完成，同时扣库存并释放骑手。
  complete(orderId) { return data(http.post(`/admin/orders/${orderId}/complete`)) },
  // 配送前全额模拟退款。
  refund(orderId, reason) { return data(http.post(`/admin/orders/${orderId}/refund`, { reason })) }
}
