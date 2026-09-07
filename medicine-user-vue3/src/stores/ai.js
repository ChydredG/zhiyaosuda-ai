import { defineStore } from 'pinia'
import { aiApi } from '@/api/ai'

const WELCOME_MESSAGE = {
  localId: 'welcome',
  role: 'assistant',
  content: '你好，我是智药助手。可以描述你的用药需求，我会先帮你整理信息。'
}

function storageKey(userId) {
  // 每个用户使用独立 Key，避免同一浏览器切换账号后读取他人的会话 ID。
  return `medicine_ai_conversation_${userId}`
}

function createRequestId() {
  if (window.crypto?.randomUUID) return window.crypto.randomUUID()
  return `ai-${Date.now()}-${Math.random().toString(16).slice(2)}`
}

function normalizeMessage(message) {
  const structured = message?.structuredContent || {}
  return {
    id: message?.id,
    localId: message?.localId || `message-${message?.id || createRequestId()}`,
    role: String(message?.role || 'ASSISTANT').toLowerCase(),
    content: message?.content || structured.answer || 'AI 暂未返回可展示内容。',
    recommendations: Array.isArray(structured.recommendations) ? structured.recommendations : [],
    missingQuestions: Array.isArray(structured.missingQuestions) ? structured.missingQuestions : [],
    safetyStatus: message?.safetyStatus,
    error: Boolean(message?.error),
    createTime: message?.createTime
  }
}

export const useAiChatStore = defineStore('aiChat', {
  state: () => ({
    currentUserId: null,
    conversationId: null,
    messages: [{ ...WELCOME_MESSAGE }],
    initialized: false,
    loadingHistory: false,
    sending: false
  }),

  actions: {
    reset() {
      this.currentUserId = null
      this.conversationId = null
      this.messages = [{ ...WELCOME_MESSAGE }]
      this.initialized = false
      this.loadingHistory = false
      this.sending = false
    },

    async initialize(userId) {
      if (!userId) return
      if (this.initialized && this.currentUserId === userId) return

      this.reset()
      this.currentUserId = userId
      const savedId = localStorage.getItem(storageKey(userId))
      if (!savedId) {
        this.initialized = true
        return
      }

      this.loadingHistory = true
      try {
        const page = await aiApi.listMessages(savedId, { size: 50 })
        const history = (page?.records || [])
          .filter(item => ['USER', 'ASSISTANT'].includes(String(item.role).toUpperCase()))
          .map(normalizeMessage)
        this.conversationId = Number(savedId)
        this.messages = [{ ...WELCOME_MESSAGE }, ...history]
      } catch (error) {
        // 会话被删除或过期时丢弃本地 ID，下次发送会自动创建新会话。
        localStorage.removeItem(storageKey(userId))
        this.conversationId = null
        throw error
      } finally {
        this.initialized = true
        this.loadingHistory = false
      }
    },

    async ensureConversation(userId) {
      if (!this.initialized || this.currentUserId !== userId) await this.initialize(userId)
      if (this.conversationId) return this.conversationId

      const conversation = await aiApi.createConversation()
      this.conversationId = conversation.id
      localStorage.setItem(storageKey(userId), String(conversation.id))
      return this.conversationId
    },

    async send(userId, content) {
      const message = content.trim()
      if (!message || this.sending) return

      const requestId = createRequestId()
      this.messages.push({
        localId: `user-${requestId}`,
        role: 'user',
        content: message
      })
      this.sending = true

      try {
        const conversationId = await this.ensureConversation(userId)
        const response = await aiApi.sendMessage(conversationId, { requestId, message })
        const assistantMessage = response?.assistantMessage
        if (!assistantMessage) throw new Error('Java 后端未返回 assistantMessage')
        this.messages.push(normalizeMessage(assistantMessage))
        return response
      } catch (error) {
        this.messages.push(normalizeMessage({
          localId: `error-${requestId}`,
          role: 'ASSISTANT',
          content: error.message || 'AI 服务暂时不可用，请稍后重试。',
          error: true
        }))
        throw error
      } finally {
        this.sending = false
      }
    }
  }
})
