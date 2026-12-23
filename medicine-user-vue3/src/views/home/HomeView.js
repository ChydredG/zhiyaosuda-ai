import { computed, nextTick, onBeforeUnmount, onMounted, ref, watch } from 'vue'
import { ElMessage } from 'element-plus'
import { useRoute, useRouter } from 'vue-router'
import { catalogApi } from '@/api/catalog'
import AiDrugRecommendationCard from '@/components/ai/AiDrugRecommendationCard.vue'
import ReceptionPanel from '@/components/ai/ReceptionPanel.vue'
import { entryVisible } from '@/components/ai/entryVisible'
import DrugDetailDialog from '@/components/drug/DrugDetailDialog.vue'
import { useAiChatStore } from '@/stores/ai'
import { useSessionStore } from '@/stores/session'
import { renderMarkdown } from '@/utils/markdown'

export default {
  name: 'HomeView',
  directives: { entryVisible },
  components: { AiDrugRecommendationCard, DrugDetailDialog, ReceptionPanel },
  setup() {
    const session = useSessionStore()
    const aiChat = useAiChatStore()
    const route = useRoute()
    const router = useRouter()
    const loading = ref(false)
    const categories = ref([])
    const products = ref([])
    const total = ref(0)
    const currentPage = ref(1)
    const pageSize = 12
    const keyword = ref('')
    const sortMode = ref('default')
    const selectedCategoryId = ref(null)
    const expandedCategoryIds = ref(new Set())
    const chatOpen = ref(false)
    const conversationPanelOpen = ref(false)
    const chatInput = ref('')
    const chatInputRef = ref(null)
    const chatMessagesRef = ref(null)
    const detailDialogOpen = ref(false)
    const detailSpuId = ref(null)
    const detailSkuId = ref(null)

    let searchTimer = null
    let requestSequence = 0

    const activeCategories = computed(() => categories.value)
    const selectedCategory = computed(() => activeCategories.value.find(item => item.id === selectedCategoryId.value))
    const messages = computed(() => aiChat.messages)
    const chatConversations = computed(() => aiChat.conversations)
    const currentConversationId = computed(() => aiChat.conversationId)
    const reception = ref(null)
    const paused = ref(false)
    const channels = ref([])
    function displayedRole(action) {
      if (action?.kind !== 'CONTACT') return null
      const role = { 平台客服: 'SUPPORT', 药师: 'PHARMACIST', 医师: 'CLINICIAN' }[action.label]
      return action.href || (!paused.value && channels.value.includes(role)) ? role : null
    }
    const orderRead = ref(false)
    function receptionChanged(state) {
      paused.value = ['HUMAN_SERVING', 'COMPLETED'].includes(state.ticket?.state)
      if (paused.value) aiChat.pendingTasks = []
      channels.value = state.channels || []
      orderRead.value = state.orderRead === true
    }
    watch([currentConversationId, chatOpen], () => receptionChanged({}), { flush: 'sync' })
    const currentConversationTitle = computed(() => {
      if (!currentConversationId.value) return '新对话'
      const conversation = chatConversations.value.find(item => item.id === currentConversationId.value)
      return conversation?.title || `会话 #${currentConversationId.value}`
    })
    const chatLoading = computed(() => aiChat.loadingHistory)
    const openingService = ref(false)
    const conversationLoading = computed(() => aiChat.loadingConversations || openingService.value)
    async function startService() {
      if (aiChat.sending || aiChat.loadingHistory || conversationLoading.value) return
      openingService.value = true
      try {
        await aiChat.ensureConversation(session.user.id)
      } catch (error) {
        ElMessage.error(error.message || '服务会话创建失败，请重试')
      } finally {
        openingService.value = false
      }
    }
    const chatSending = computed(() => aiChat.sending)
    const chatStreamingStatus = computed(() => aiChat.streamingStatus)
    const pendingTasks = computed(() => aiChat.pendingTasks)
    const canCancel = computed(() => aiChat.activeRound?.version && !aiChat.activeRound.received)
    const cancelling = computed(() => aiChat.cancelling)

    const categoryRows = computed(() => {
      const sorted = [...activeCategories.value].sort((a, b) => a.sort - b.sort || a.id - b.id)
      const categoryMap = new Map(sorted.map(item => [item.id, item]))
      const childrenByParentId = new Map()
      sorted.forEach(category => {
        const children = childrenByParentId.get(category.parentId) || []
        children.push(category)
        childrenByParentId.set(category.parentId, children)
      })

      const result = []
      const visitedIds = new Set()
      const appendCategory = (category, depth) => {
        if (visitedIds.has(category.id)) return
        visitedIds.add(category.id)
        const children = childrenByParentId.get(category.id) || []
        result.push({ ...category, depth, hasChildren: children.length > 0 })
        if (expandedCategoryIds.value.has(category.id)) {
          children.forEach(child => appendCategory(child, depth + 1))
        }
      }
      sorted.filter(item => !item.parentId || !categoryMap.has(item.parentId)).forEach(item => {
        appendCategory(item, 0)
      })
      return result
    })

    onMounted(async () => {
      await loadCatalog()
      if (route.query.ai === 'open') {
        await openAiChat()
        await router.replace({ path: '/', query: { ...route.query, ai: undefined } })
      }
    })
    onBeforeUnmount(() => {
      window.clearTimeout(searchTimer)
      document.documentElement.classList.remove('ai-chat-open')
      document.body.classList.remove('ai-chat-open')
    })

    watch(keyword, () => {
      window.clearTimeout(searchTimer)
      searchTimer = window.setTimeout(() => {
        currentPage.value = 1
        loadProducts()
      }, 350)
    })

    watch(() => session.user?.id, userId => {
      // 登录用户发生变化时，立即清空内存中的上一位用户对话。
      if (!userId || userId !== aiChat.currentUserId) {
        aiChat.reset()
        closeAiChat()
      }
    })

    watch(() => aiChat.messages.length, scrollChatToBottom)
    watch(() => aiChat.messages.at(-1)?.content, scrollChatToBottom)

    watch(chatOpen, open => {
      document.documentElement.classList.toggle('ai-chat-open', open)
      document.body.classList.toggle('ai-chat-open', open)
      if (!open) conversationPanelOpen.value = false
    })

    async function loadCatalog() {
      loading.value = true
      try {
        categories.value = await catalogApi.categories()
        await loadProducts()
      } catch (error) {
        ElMessage.error(error.message || '药品数据加载失败')
      } finally {
        loading.value = false
      }
    }

    async function loadProducts() {
      const sequence = ++requestSequence
      loading.value = true
      try {
        const page = await catalogApi.pageDrugs({
          categoryId: selectedCategoryId.value || undefined,
          keyword: keyword.value.trim() || undefined,
          sort: sortMode.value,
          current: currentPage.value,
          size: pageSize
        })
        if (sequence !== requestSequence) return
        products.value = page?.records || []
        total.value = Number(page?.total || 0)
      } catch (error) {
        if (sequence === requestSequence) ElMessage.error(error.message || '药品数据加载失败')
      } finally {
        if (sequence === requestSequence) loading.value = false
      }
    }

    function selectCategory(categoryId) {
      if (selectedCategoryId.value === categoryId) return
      selectedCategoryId.value = categoryId
      currentPage.value = 1
      loadProducts()
    }

    function selectCategoryRow(category) {
      if (category.hasChildren) toggleCategory(category.id)
      selectCategory(category.id)
    }

    function toggleCategory(categoryId) {
      const nextIds = new Set(expandedCategoryIds.value)
      if (nextIds.has(categoryId)) {
        nextIds.delete(categoryId)
      } else {
        nextIds.add(categoryId)
      }
      expandedCategoryIds.value = nextIds
    }

    function isCategoryExpanded(categoryId) {
      return expandedCategoryIds.value.has(categoryId)
    }

    function changeSort() {
      currentPage.value = 1
      loadProducts()
    }

    function changePage(page) {
      currentPage.value = page
      loadProducts()
      window.scrollTo({ top: 0, behavior: 'smooth' })
    }

    function price(product) {
      const sku = product.preferredSku
      return sku ? Number(sku.salePrice).toFixed(2) : '--'
    }

    function ingredientSummary(value) {
      const ingredients = normalizeIngredients(value)
      if (!ingredients.length) return '请查看药品说明书了解适用症状'
      return `主要成分：${ingredients.map(item => item.name).join('、')}`
    }

    function normalizeIngredients(value) {
      if (typeof value === 'string') {
        try { value = JSON.parse(value) } catch { return value.trim() ? [{ name: value.trim() }] : [] }
      }
      if (!Array.isArray(value)) return []
      return value
        .map(item => ({ name: String(typeof item === 'string' ? item : item?.name || '').trim() }))
        .filter(item => item.name)
    }

    function openDetail(product) {
      openDrugDialog(product?.id)
    }

    function openDrugDialog(spuId, skuId = null) {
      if (!spuId) return
      detailSpuId.value = spuId
      detailSkuId.value = skuId
      detailDialogOpen.value = true
    }

    async function openAiChat() {
      if (!session.isLoggedIn) {
        session.requireLogin('AI 用药助手')
        return
      }
      conversationPanelOpen.value = false
      chatOpen.value = true
      try {
        await aiChat.initialize(session.user.id)
      } catch (error) {
        ElMessage.error(error.message || '历史会话加载失败，将在发送时创建新会话')
      }
      scrollChatToBottom()
    }

    function closeAiChat() {
      conversationPanelOpen.value = false
      chatOpen.value = false
    }

    function toggleConversationPanel() {
      conversationPanelOpen.value = !conversationPanelOpen.value
    }

    async function changeConversation(conversationId) {
      if (!conversationId || aiChat.loadingHistory || aiChat.cancelling) return
      try {
        await aiChat.selectConversation(session.user.id, Number(conversationId))
        conversationPanelOpen.value = false
      } catch (error) {
        ElMessage.error(error.message || '会话切换失败')
      }
      scrollChatToBottom()
    }

    async function createConversation() {
      if (aiChat.sending || aiChat.loadingHistory || aiChat.loadingConversations) return
      try {
        await aiChat.startNewConversation(session.user.id)
        conversationPanelOpen.value = false
      } catch (error) {
        ElMessage.error(error.message || '新对话初始化失败')
      }
      scrollChatToBottom()
    }

    async function sendMessage() {
      const content = chatInput.value.trim()
      if (!content || aiChat.sending || aiChat.loadingHistory || conversationLoading.value) return
      chatInput.value = ''
      try {
        await aiChat.send(session.user.id, content)
      } catch (error) {
        ElMessage.error(error.message || 'AI 服务暂时不可用')
      }
      scrollChatToBottom()
    }

    function handleChatKeydown(event) {
      if (event.isComposing || event.key !== 'Enter' || event.shiftKey) return
      event.preventDefault()
      sendMessage()
    }

    async function retryMessage(message) {
      if (aiChat.sending || aiChat.loadingHistory) return
      try {
        await aiChat.retry(session.user.id, message)
      } catch (error) {
        ElMessage.error(error.message || 'AI 服务暂时不可用')
      }
      scrollChatToBottom()
    }

    async function handleTask(task, resume) {
      try {
        await aiChat.handleTask(session.user.id, task.id, resume)
      } catch (error) {
        ElMessage.error(error.message || '未能处理该事项，请刷新会话。')
      }
      scrollChatToBottom()
    }

    async function cancelRound() {
      try {
        await aiChat.cancel()
      } catch {
        ElMessage.warning('未能确认取消，请等待回复或刷新会话。')
      }
    }

    function chooseService(label) {
      const request = `我想找${label}`
      const draft = chatInput.value.trim().replace(/^我想找(平台客服|药师|医师)(，|$)/, '')
      const next = draft ? `${request}，${draft}` : request
      if (next.length > 2000) return ElMessage.warning('请先缩短消息，再选择服务。')
      chatInput.value = next
      nextTick(() => chatInputRef.value?.focus())
    }

    function openRecommendation(recommendation) {
      if (!recommendation?.spuId) return
      openDrugDialog(recommendation.spuId, recommendation.skuId)
    }

    function messageHtml(message) {
      if (message?.streaming) {
        return String(message.content || '')
          .replace(/&/g, '&amp;')
          .replace(/</g, '&lt;')
          .replace(/>/g, '&gt;')
          .replace(/"/g, '&quot;')
          .replace(/'/g, '&#039;')
          .replace(/\n/g, '<br>')
      }
      return renderMarkdown(message?.content)
    }

    function scrollChatToBottom() {
      nextTick(() => {
        const element = chatMessagesRef.value
        if (element) element.scrollTop = element.scrollHeight
      })
    }

    return {
      reception, paused, channels, orderRead, receptionChanged, startService, displayedRole,
      activeCategories, categoryRows, changeConversation, changePage, changeSort, chatConversations,
      chatInput, chatInputRef, chatOpen, chatLoading, chatMessagesRef, chatSending, closeAiChat,
      chatStreamingStatus, chooseService, pendingTasks, handleTask, canCancel, cancelling, cancelRound,
      conversationLoading, conversationPanelOpen, createConversation, currentConversationId,
      currentConversationTitle, currentPage, handleChatKeydown, ingredientSummary,
      detailDialogOpen, detailSkuId, detailSpuId, isCategoryExpanded, keyword, loading, messages, openAiChat, openDetail,
      messageHtml, openRecommendation, price, products, selectCategory, selectCategoryRow, selectedCategory,
      selectedCategoryId, sendMessage, retryMessage, sortMode, toggleConversationPanel, total
    }
  }
}
