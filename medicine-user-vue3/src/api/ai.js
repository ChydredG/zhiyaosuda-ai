import http from './http'

// 项目中的 Axios 响应拦截器会先解析统一 Result，
// 因此这里的 response.data 就是 Java Result<T> 中真正的 data。
async function request(config) {
  const response = await http(config)
  return response.data
}

async function responseError(response) {
  try {
    const body = await response.json()
    return new Error(body?.message || `请求失败（${response.status}）`)
  } catch {
    return new Error(`请求失败（${response.status}）`)
  }
}

export async function consumeSseStream(body, handlers = {}) {
  const reader = body.getReader()
  const decoder = new TextDecoder()
  let buffer = ''
  let result

  const dispatch = frame => {
    let event = 'message'
    const dataLines = []
    frame.split(/\r?\n/).forEach(line => {
      if (line.startsWith('event:')) event = line.slice(6).trim()
      if (line.startsWith('data:')) dataLines.push(line.slice(5).trimStart())
    })
    if (!dataLines.length) return

    if (!['start', 'phase', 'result', 'done', 'error'].includes(event)) return
    const data = JSON.parse(dataLines.join('\n'))
    if (event === 'result') result = data
    handlers[event]?.(data)
    if (event === 'error') {
      const error = new Error(data.message || 'AI 服务暂时不可用')
      error.errorCode = data.code
      error.retryable = data.retryable !== false
      throw error
    }
  }

  let streamFinished = false
  while (!streamFinished) {
    const { value, done } = await reader.read()
    streamFinished = done
    if (streamFinished) break
    buffer += decoder.decode(value, { stream: true })
    const frames = buffer.split(/\r?\n\r?\n/)
    buffer = frames.pop() || ''
    frames.forEach(dispatch)
  }

  buffer += decoder.decode()
  if (buffer.trim()) dispatch(buffer)
  if (!result) throw new Error('AI 流式响应提前结束，请重试')
  return result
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

  async streamMessage(conversationId, payload, handlers = {}, signal) {
    const token = localStorage.getItem('medicine_user_token')
    const headers = {
      Accept: 'text/event-stream',
      'Content-Type': 'application/json'
    }
    if (token) headers.Authorization = `Bearer ${token}`

    const response = await fetch(
      `/api/user/agent/conversations/${conversationId}/messages/stream`,
      {
        method: 'POST',
        headers,
        body: JSON.stringify(payload),
        signal
      }
    )
    if (!response.ok) throw await responseError(response)
    if (!response.body) throw new Error('当前浏览器不支持 AI 流式响应')
    return consumeSseStream(response.body, handlers)
  },

  cancelRound(conversationId, requestId, executionVersion) {
    return request({
      method: 'post',
      url: `/user/agent/conversations/${conversationId}/messages/cancel`,
      data: { requestId, executionVersion }
    })
  },

  dismissTask(conversationId, taskId) {
    return request({
      method: 'delete',
      url: `/user/agent/conversations/${conversationId}/tasks/${encodeURIComponent(taskId)}`
    })
  },

  closeConversation(conversationId) {
    return request({ method: 'put', url: `/user/agent/conversations/${conversationId}/close` })
  },

  deleteConversation(conversationId) {
    return request({ method: 'delete', url: `/user/agent/conversations/${conversationId}` })
  }
}
