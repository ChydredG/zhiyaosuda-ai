import http from './http'

// 项目中的 Axios 响应拦截器会先解析统一 Result，
// 因此这里的 response.data 就是 Java Result<T> 中真正的 data。
async function request(config) {
  const response = await http(config)
  return response.data
}

export const aiApi = {
  createConversation(title = '') {
    return request({
      method: 'post',
      url: '/user/agent/conversations',
      data: title ? { title } : {}
    })
  },

  listConversations(params = {}) {
    return request({ method: 'get', url: '/user/agent/conversations', params })
  },

  getConversation(conversationId) {
    return request({ method: 'get', url: `/user/agent/conversations/${conversationId}` })
  },

  listMessages(conversationId, params = {}) {
    return request({
      method: 'get',
      url: `/user/agent/conversations/${conversationId}/messages`,
      params
    })
  },

  sendMessage(conversationId, payload, signal) {
    return request({
      method: 'post',
      url: `/user/agent/conversations/${conversationId}/messages`,
      data: payload,
      // AI 完整回答可能超过全局 15 秒超时，因此单独放宽到 60 秒。
      timeout: 60000,
      signal
    })
  },

  closeConversation(conversationId) {
    return request({ method: 'put', url: `/user/agent/conversations/${conversationId}/close` })
  },

  deleteConversation(conversationId) {
    return request({ method: 'delete', url: `/user/agent/conversations/${conversationId}` })
  }
}
