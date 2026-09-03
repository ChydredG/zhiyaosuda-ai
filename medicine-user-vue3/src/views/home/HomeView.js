import { computed, onBeforeUnmount, onMounted, ref, watch } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { catalogApi } from '@/api/catalog'
import { useCartStore } from '@/stores/cart'
import { useSessionStore } from '@/stores/session'

export default {
  name: 'HomeView',
  setup() {
    const session = useSessionStore()
    const cart = useCartStore()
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
    const chatInput = ref('')
    const messages = ref([
      { role: 'assistant', content: '你好，我是智药助手。可以告诉我你现在有哪些不舒服吗？' }
    ])

    let searchTimer = null
    let requestSequence = 0

    const activeCategories = computed(() => categories.value)
    const selectedCategory = computed(() => activeCategories.value.find(item => item.id === selectedCategoryId.value))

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

    onMounted(loadCatalog)
    onBeforeUnmount(() => window.clearTimeout(searchTimer))

    watch(keyword, () => {
      window.clearTimeout(searchTimer)
      searchTimer = window.setTimeout(() => {
        currentPage.value = 1
        loadProducts()
      }, 350)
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

    async function addToCart(product) {
      if (!session.isLoggedIn) {
        session.requireLogin('/cart')
        return
      }
      if (!product.inStock) {
        ElMessage.warning('当前药品暂时缺货')
        return
      }
      try {
        await cart.add(product.preferredSku.id, 1)
        ElMessage.success('已加入购物车')
      } catch (error) {
        ElMessage.error(error.message || '加入购物车失败')
      }
    }

    function openDetail(product) {
      router.push({ name: 'drug-detail', params: { id: product.id } })
    }

    function openAiChat() {
      if (!session.isLoggedIn) {
        session.requireLogin('AI 用药助手')
        return
      }
      chatOpen.value = true
    }

    function sendMessage() {
      const content = chatInput.value.trim()
      if (!content) return
      messages.value.push({ role: 'user', content })
      messages.value.push({
        role: 'assistant',
        content: '我已经收到你的描述。Agent 接口接入后，我会继续询问年龄、症状时长和过敏史，再给出安全的 OTC 药品建议。'
      })
      chatInput.value = ''
    }

    return {
      activeCategories, addToCart, categoryRows, changePage, changeSort, chatInput, chatOpen,
      currentPage, ingredientSummary, isCategoryExpanded, keyword, loading, messages, openAiChat,
      openDetail, price, products, selectCategory, selectCategoryRow, selectedCategory,
      selectedCategoryId, sendMessage, sortMode, total
    }
  }
}
