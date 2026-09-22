import http from './http'

async function data(promise) {
  const response = await promise
  return response.data
}

export const riderApi = {
  // 查询骑手，可用 status=AVAILABLE 获取可指派列表。
  list(params) { return data(http.get('/admin/riders', { params })) },
  // 新骑手由后端自动生成编号并设为空闲。
  create(payload) { return data(http.post('/admin/riders', payload)) },
  // 配送中的骑手不能修改资料。
  update(id, payload) { return data(http.put(`/admin/riders/${id}`, payload)) },
  // 只允许手动设置空闲、离线或禁用。
  updateStatus(id, status) { return data(http.put(`/admin/riders/${id}/status`, { status })) }
}
