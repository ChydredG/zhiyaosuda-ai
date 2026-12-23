import { defineStore } from 'pinia'
import { aiApi } from '@/api/ai'
import { serviceAction } from '@/components/ai/serviceAction'
import { citation } from '@/components/ai/reference'

const WELCOME_MESSAGE = {
  localId: 'welcome',
  role: 'assistant',
  content: '你好，我是智药助手。可以描述你的用药需求，我会先帮你整理信息。'
}

function welcomeMessage() {
  return { ...WELCOME_MESSAGE }
}

function storageKey(userId) {
  // 每个用户使用独立 Key，避免同一浏览器切换账号后读取他人的会话 ID。
  return `medicine_ai_conversation_${userId}`
}

function createRequestId() {
  if (window.crypto?.randomUUID) return window.crypto.randomUUID()
  return `ai-${Date.now()}-${Math.random().toString(16).slice(2)}`
}

function pendingTasks(items) {
  if (!Array.isArray(items)) return []
  return items.filter(item => /^[a-f0-9]{32}$/.test(item?.id) &&
    typeof item?.label === 'string' && item.label.length > 0 && item.label.length < 24)
    .slice(0, 3).map(({ id, label }) => ({ id, label }))
}

function normalizeMessage(message) {
  const structured = message?.structuredContent || {}
  return {
    id: message?.id,
    localId: message?.localId || `message-${message?.id || createRequestId()}`,
    requestId: message?.requestId,
    role: String(message?.role || 'ASSISTANT').toLowerCase(),
    content: message?.content || structured.answer || 'AI 暂未返回可展示内容。',
    recommendations: message?.safetyStatus === 'VERIFIED' && structured.riskLevel === 'SELF_CARE' &&
      !structured.needHumanHandoff && !structured.missingQuestions?.length && Array.isArray(structured.recommendations)
      ? structured.recommendations.filter(item => item?.spuId && item?.skuId) : [],
    riskLevel: structured.riskLevel,
    needHumanHandoff: structured.needHumanHandoff === true,
    missingQuestions: Array.isArray(structured.missingQuestions) ? structured.missingQuestions : [],
    safetyStatus: message?.safetyStatus,
    serviceAction: serviceAction(message),
    citation: citation(message),
    error: Boolean(message?.error),
    retryable: Boolean(message?.retryable),
    originalContent: message?.originalContent,
    taskId: message?.taskId,
    createTime: message?.createTime
  }
}

export const useAiChatStore = defineStore('aiChat', {
  state: () => ({
    currentUserId: null,
    conversationId: null,
    conversations: [],
    messages: [welcomeMessage()],
    initialized: false,
    loadingConversations: false,
    loadingHistory: false,
    sending: false,
    pendingTasks: [],
    activeRound: null,
    cancelling: false,
    epoch: 0,
    streamingStatus: ''
  }),

  actions: {
    reset() {
      this.detach()
      this.currentUserId = null
      this.conversationId = null
      this.conversations = []
      this.messages = [welcomeMessage()]
      this.initialized = false
      this.loadingConversations = false
      this.loadingHistory = false
      this.sending = false
      this.streamingStatus = ''
    },

    detach() {
      // 切换账号或页面只中断本地接收，不能据此声称服务端已取消。
      this.epoch++
      this.activeRound?.controller.abort()
      this.activeRound = null
      this.pendingTasks = []
      this.sending = false
      this.cancelling = false
      this.streamingStatus = ''
    },

    async initialize(userId) {
      if (!userId) return
      if (this.initialized && this.currentUserId === userId) {
        // 重新打开对话时，旧版次不能在复核完成前重新显示。
        if (this.conversationId && !this.sending && !this.loadingHistory && this.messages.some(m => m.citation)) {
          this.messages = this.messages.map(m => m.citation
            ? { ...m, citation: null, content: '资料需要重新核实，请稍后再查。' } : m)
          await this.loadConversationMessages(userId, this.conversationId)
        }
        return
      }

      this.reset()
      this.currentUserId = userId
      this.loadingConversations = true
      try {
        const page = await aiApi.listConversations({ current: 1, size: 50 })
        if (this.currentUserId !== userId) return
        this.conversations = (page?.records || [])
          .filter(item => String(item.status).toUpperCase() === 'ACTIVE')

        const savedId = Number(localStorage.getItem(storageKey(userId)))
        const selected = this.conversations.find(item => Number(item.id) === savedId) || this.conversations[0]

        if (selected) {
          await this.loadConversationMessages(userId, selected.id)
        } else {
          localStorage.removeItem(storageKey(userId))
        }
      } catch (error) {
        if (this.currentUserId !== userId) return
        // 列表或历史加载失败时丢弃本地选择，下次发送可以重新创建会话。
        localStorage.removeItem(storageKey(userId))
        this.conversationId = null
        throw error
      } finally {
        if (this.currentUserId === userId) {
          this.initialized = true
          this.loadingConversations = false
        }
      }
    },

    async loadConversationMessages(userId, conversationId) {
      this.detach()
      const epoch = this.epoch
      this.loadingHistory = true
      try {
        const page = await aiApi.listMessages(conversationId, { size: 50 })
        if (epoch !== this.epoch) return
        const history = (page?.records || [])
          .filter(item => ['USER', 'ASSISTANT'].includes(String(item.role).toUpperCase()))
          .map(normalizeMessage)
        this.conversationId = Number(conversationId)
        this.messages = [welcomeMessage(), ...history]
        this.pendingTasks = pendingTasks(page?.pendingTasks)
        localStorage.setItem(storageKey(userId), String(conversationId))
      } finally {
        if (epoch === this.epoch) this.loadingHistory = false
      }
    },

    async selectConversation(userId, conversationId) {
      if (Number(conversationId) === Number(this.conversationId)) return
      const exists = this.conversations.some(item => Number(item.id) === Number(conversationId))
      if (!exists) throw new Error('选择的会话不存在或已经关闭')
      await this.loadConversationMessages(userId, conversationId)
    },

    async createNewConversation(userId, resetMessages = true) {
      if (!this.initialized || this.currentUserId !== userId) await this.initialize(userId)

      const epoch = this.epoch
      const conversation = await aiApi.createConversation()
      if (epoch !== this.epoch || this.currentUserId !== userId) return
      this.conversations = [conversation, ...this.conversations.filter(item => item.id !== conversation.id)]
      this.conversationId = Number(conversation.id)
      if (resetMessages) this.messages = [welcomeMessage()]
      localStorage.setItem(storageKey(userId), String(conversation.id))
      return this.conversationId
    },

    async startNewConversation(userId) {
      if (!this.initialized || this.currentUserId !== userId) await this.initialize(userId)
      this.detach()
      this.conversationId = null
      this.messages = [welcomeMessage()]
      localStorage.removeItem(storageKey(userId))
    },

    async ensureConversation(userId) {
      if (!this.initialized || this.currentUserId !== userId) await this.initialize(userId)
      if (this.conversationId) return this.conversationId
      // 自动创建发生在用户已经点击发送之后，保留当前本地用户消息。
      return this.createNewConversation(userId, false)
    },

    async send(userId, content) {
      const message = content.trim()
      if (!message || this.sending) return

      const requestId = createRequestId()
      return this.executeRequest(userId, requestId, message, true)
    },

    async retry(userId, failedMessage) {
      if (userId !== this.currentUserId || this.loadingHistory || !this.messages.includes(failedMessage)) return
      const requestId = failedMessage?.requestId
      const message = failedMessage?.originalContent?.trim()
      if (!requestId || !message || this.sending || !failedMessage.retryable) return

      // 删除上一条本地错误提示；重试失败时 executeRequest 会重新添加。
      this.messages = this.messages.filter(item => item.localId !== failedMessage.localId)
      return this.executeRequest(userId, requestId, message, false, failedMessage.taskId)
    },

    async handleTask(userId, id, resume) {
      const task = this.pendingTasks.find(item => item.id === id)
      if (!task || !this.conversationId || this.currentUserId !== userId || this.sending || this.loadingHistory) return
      if (resume) return this.executeRequest(userId, createRequestId(), '继续' + task.label, true, id)
      const epoch = this.epoch
      this.sending = true
      try {
        const tasks = await aiApi.dismissTask(this.conversationId, id)
        if (epoch === this.epoch) this.pendingTasks = pendingTasks(tasks)
      } finally {
        if (epoch === this.epoch) this.sending = false
      }
    },

    async cancel() {
      const active = this.activeRound
      if (!active?.version || this.cancelling || active.received) return
      this.cancelling = true
      let finish
      active.confirmation = new Promise(resolve => { finish = resolve })
      this.streamingStatus = '正在确认取消…'
      try {
        const ack = await aiApi.cancelRound(active.conversationId, active.requestId, active.version)
        if (active !== this.activeRound || active.received) return
        if (ack?.status === 'CANCELLED') {
          active.cancelled = true
          active.controller.abort()
          this.messages.push(normalizeMessage({ content: '本次请求已取消。' }))
          this.activeRound = null
          this.sending = false
          this.streamingStatus = ''
        } else if (ack?.status === 'COMMITTED') {
          // 已经提交但原流回执可能丢失，沿用同一个请求号读取原结果。
          this.streamingStatus = '正在取回已完成的回复…'
          const response = await aiApi.sendMessage(active.conversationId, active.payload)
          if (active === this.activeRound && !active.received) {
            this.publish(active, response)
            active.controller.abort()
          }
        } else {
          throw new Error('未能确认取消，请等待回复或刷新会话。')
        }
      } finally {
        finish()
        if (!this.activeRound || active === this.activeRound) {
          this.cancelling = false
          if (active === this.activeRound && !active.received) this.streamingStatus = '正在等待回复…'
        }
      }
    },

    publish(active, data) {
      if (active !== this.activeRound || active.received || active.cancelled ||
          active.conversationId !== this.conversationId) return
      if (!data?.assistantMessage || (data.requestId && data.requestId !== active.requestId) ||
          (data.conversationId && Number(data.conversationId) !== active.conversationId)) {
        throw new Error('回复与当前请求不匹配')
      }
      active.received = true
      if (data.conversationTitle) {
        this.conversations = this.conversations.map(conversation => (
          Number(conversation.id) === active.conversationId
            ? { ...conversation, title: data.conversationTitle }
            : conversation
        ))
      }
      this.pendingTasks = pendingTasks(data.pendingTasks)
      this.streamingStatus = ''
      this.messages.push(normalizeMessage(data.assistantMessage))
    },

    async executeRequest(userId, requestId, message, appendUserMessage, taskId) {
      if (!this.initialized || this.currentUserId !== userId) await this.initialize(userId)
      if (this.sending || userId !== this.currentUserId) return
      const epoch = this.epoch
      if (appendUserMessage) {
        this.messages.push({
          localId: `user-${requestId}`,
          requestId,
          role: 'user',
          content: message
        })
      }
      this.sending = true
      this.streamingStatus = '正在连接 AI 服务…'
      const payload = taskId ? { requestId, taskId } : { requestId, message }
      this.activeRound = { requestId, payload, controller: new AbortController(), version: null }
      const active = this.activeRound
      try {
        const conversationId = await this.ensureConversation(userId)
        if (epoch !== this.epoch || !conversationId) return
        active.conversationId = conversationId
        const response = await aiApi.streamMessage(
          conversationId,
          payload,
          {
            start: data => {
              if (active !== this.activeRound || data?.requestId !== requestId ||
                  Number(data.conversationId) !== conversationId || active.version) return
              if (Number.isSafeInteger(data.executionVersion) && data.executionVersion > 0) {
                active.version = data.executionVersion
              }
            },
            phase: data => {
              if (active !== this.activeRound || this.cancelling || active.received) return
              this.streamingStatus = data?.code === 'VERIFYING' ? '正在核对回复…' : '正在分析咨询内容…'
            },
            result: data => this.publish(active, data)
          },
          active.controller.signal
        )
        this.publish(active, response)
        return response
      } catch (error) {
        if (active.confirmation) await active.confirmation
        if (active !== this.activeRound || active.received) return
        if (error.errorCode === 'ROUND_CANCELLED') {
          this.messages.push(normalizeMessage({ content: '本次请求已取消。' }))
          return
        }
        this.messages.push(normalizeMessage({
          localId: `error-${requestId}`,
          requestId,
          role: 'ASSISTANT',
          content: error.message || 'AI 服务暂时不可用，请稍后重试。',
          error: true,
          retryable: error.retryable !== false,
          originalContent: message,
          taskId
        }))
        throw error
      } finally {
        if (active === this.activeRound) {
          this.activeRound = null
          this.cancelling = false
          this.sending = false
          this.streamingStatus = ''
        }
      }
    }
  }
})
