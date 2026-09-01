<template>
  <section class="content-width catalog-page">
    <div class="catalog-heading">
      <div>
        <span class="eyebrow">OTC 在线药房</span>
        <h1>常用药品，一站选购</h1>
        <p>仅展示非处方药。购买前请仔细阅读说明书，并按说明使用。</p>
      </div>
      <el-input v-model="keyword" clearable class="drug-search" placeholder="搜索药品名称、品牌或适用症">
        <template #prefix>⌕</template>
      </el-input>
    </div>

    <div class="catalog-layout">
      <aside class="category-sidebar">
        <div class="sidebar-title">
          <strong>药品分类</strong>
          <span>{{ activeCategories.length }} 个分类</span>
        </div>
        <button
          type="button"
          class="category-option"
          :class="{ active: selectedCategoryId === null }"
          @click="selectedCategoryId = null"
        >
          <span class="category-icon">全</span>
          <span class="category-label">
            <strong>全部药品</strong>
            <small>{{ saleProducts.length }} 件商品</small>
          </span>
          <span>›</span>
        </button>
        <button
          v-for="category in categoryRows"
          :key="category.id"
          type="button"
          class="category-option"
          :class="{ active: selectedCategoryId === category.id }"
          :style="{ paddingLeft: `${16 + category.depth * 18}px` }"
          @click="selectedCategoryId = category.id"
        >
          <span class="category-icon">{{ category.name.slice(0, 1) }}</span>
          <span class="category-label">
            <strong>{{ category.name }}</strong>
            <small>{{ categoryProductCount(category.id) }} 件商品</small>
          </span>
          <span>›</span>
        </button>
      </aside>

      <main v-loading="loading" class="product-area">
        <div class="product-toolbar">
          <div>
            <h2>{{ selectedCategory?.name || '全部在售药品' }}</h2>
            <span>共找到 {{ filteredProducts.length }} 件商品</span>
          </div>
          <el-select v-model="sortMode" class="sort-select">
            <el-option label="综合排序" value="default" />
            <el-option label="价格从低到高" value="priceAsc" />
            <el-option label="销量优先" value="salesDesc" />
          </el-select>
        </div>

        <div v-if="filteredProducts.length" class="product-grid">
          <article v-for="product in filteredProducts" :key="product.id" class="product-card">
            <div class="product-image-wrap">
              <el-image
                v-if="coverUrl(product.id)"
                :src="coverUrl(product.id)"
                :preview-src-list="[coverUrl(product.id)]"
                preview-teleported
                fit="contain"
                class="product-image"
              >
                <template #error><div class="product-image-empty">暂无图片</div></template>
              </el-image>
              <div v-else class="product-image-empty">暂无图片</div>
              <span class="otc-badge">{{ product.otcType === 'OTC_A' ? 'OTC 甲类' : 'OTC 乙类' }}</span>
            </div>
            <div class="product-info">
              <h3>{{ product.tradeName || product.genericName }}</h3>
              <p class="generic-name">{{ product.genericName }} · {{ product.dosageForm }}</p>
              <p class="indication">{{ product.indications || ingredientSummary(product.activeIngredients) }}</p>
              <div class="specification">{{ preferredSku(product.id)?.specification || '暂无可售规格' }}</div>
              <div class="product-bottom">
                <div class="price-block">
                  <span v-if="preferredSku(product.id)">¥</span>
                  <strong>{{ price(product.id) }}</strong>
                  <small>/{{ preferredSku(product.id)?.packageUnit || '盒' }}</small>
                </div>
                <el-button
                  type="primary"
                  round
                  :disabled="!preferredSku(product.id)"
                  @click="addToCart"
                >加入购物车</el-button>
              </div>
            </div>
          </article>
        </div>
        <el-empty v-else :description="loading ? '正在加载药品' : '当前分类暂无在售药品'" />
      </main>
    </div>

    <transition name="chat-panel">
      <section v-if="chatOpen" class="ai-chat-card">
        <header>
          <div class="ai-avatar">AI</div>
          <div>
            <strong>智药助手</strong>
            <span>帮你整理需求并筛选 OTC 药品</span>
          </div>
          <button type="button" aria-label="关闭聊天框" @click="chatOpen = false">×</button>
        </header>
        <div class="chat-messages">
          <div
            v-for="(message, index) in messages"
            :key="index"
            class="chat-message"
            :class="message.role"
          >{{ message.content }}</div>
        </div>
        <div class="chat-notice">AI 建议仅供参考，不能替代医生或药师。</div>
        <div class="chat-composer">
          <el-input
            v-model="chatInput"
            maxlength="300"
            placeholder="描述你的症状或用药需求…"
            @keyup.enter="sendMessage"
          />
          <el-button type="primary" circle aria-label="发送消息" @click="sendMessage">➤</el-button>
        </div>
      </section>
    </transition>
    <button
      v-if="!chatOpen"
      type="button"
      class="ai-floating-button"
      aria-label="打开 AI 用药助手"
      @click="openAiChat"
    >
      <span>AI</span>
      <small>问药</small>
    </button>
  </section>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { catalogApi } from '@/api/catalog'
import { useSessionStore } from '@/stores/session'

const session = useSessionStore()

const loading = ref(false)
const categories = ref([])
const spus = ref([])
const skus = ref([])
const relations = ref([])
const images = ref([])
const keyword = ref('')
const sortMode = ref('default')
const selectedCategoryId = ref(null)
const chatOpen = ref(false)
const chatInput = ref('')
const messages = ref([
  { role: 'assistant', content: '你好，我是智药助手。可以告诉我你现在有哪些不舒服吗？' }
])

const activeCategories = computed(() => categories.value.filter(item => item.status === 1))
const selectedCategory = computed(() => activeCategories.value.find(item => item.id === selectedCategoryId.value))
const saleProducts = computed(() => spus.value.filter(item => item.status === 'ON_SALE'))

const categoryRows = computed(() => {
  const result = []
  const categoryMap = new Map(activeCategories.value.map(item => [item.id, item]))
  const sorted = [...activeCategories.value].sort((a, b) => a.sort - b.sort || a.id - b.id)
  const appendChildren = (parentId, depth) => {
    sorted.filter(item => item.parentId === parentId).forEach(item => {
      result.push({ ...item, depth })
      appendChildren(item.id, depth + 1)
    })
  }
  sorted.filter(item => !item.parentId || !categoryMap.has(item.parentId)).forEach(item => {
    result.push({ ...item, depth: 0 })
    appendChildren(item.id, 1)
  })
  return result
})

const coverUrls = computed(() => {
  const result = new Map()
  const priority = image => (!image.skuId && image.imageType === 'MAIN' ? 0 : !image.skuId ? 1 : image.imageType === 'MAIN' ? 2 : 3)
  ;[...images.value]
    .sort((a, b) => priority(a) - priority(b) || a.sort - b.sort || a.id - b.id)
    .forEach(image => {
      if (!result.has(image.spuId)) result.set(image.spuId, image.contentUrl)
    })
  return result
})

const filteredProducts = computed(() => {
  const search = keyword.value.trim().toLowerCase()
  const categoryIds = selectedCategoryId.value === null ? null : descendantCategoryIds(selectedCategoryId.value)
  let products = saleProducts.value.filter(product => {
    const belongsToCategory = !categoryIds || relations.value.some(relation =>
      relation.spuId === product.id && categoryIds.has(relation.categoryId))
    const text = `${product.genericName} ${product.tradeName || ''} ${product.brandName || ''} ${product.indications || ''} ${product.searchKeywords || ''}`.toLowerCase()
    return belongsToCategory && (!search || text.includes(search))
  })
  if (sortMode.value === 'priceAsc') {
    products = [...products].sort((a, b) => numericPrice(a.id) - numericPrice(b.id))
  } else if (sortMode.value === 'salesDesc') {
    products = [...products].sort((a, b) => Number(b.salesCount || 0) - Number(a.salesCount || 0))
  } else {
    products = [...products].sort((a, b) => a.sort - b.sort || b.id - a.id)
  }
  return products
})

onMounted(loadCatalog)

async function loadCatalog() {
  loading.value = true
  try {
    const [categoryData, spuData, skuData, relationData, imageData] = await Promise.all([
      catalogApi.listAll('categories'),
      catalogApi.listAll('spus'),
      catalogApi.listAll('skus'),
      catalogApi.listAll('relations'),
      catalogApi.listAll('images')
    ])
    categories.value = categoryData
    spus.value = spuData
    skus.value = skuData
    relations.value = relationData
    images.value = imageData
  } catch (error) {
    ElMessage.error(error.response?.data?.message || '药品数据加载失败')
  } finally {
    loading.value = false
  }
}

function descendantCategoryIds(categoryId) {
  const result = new Set([categoryId])
  let changed = true
  while (changed) {
    changed = false
    activeCategories.value.forEach(category => {
      if (result.has(category.parentId) && !result.has(category.id)) {
        result.add(category.id)
        changed = true
      }
    })
  }
  return result
}

function categoryProductCount(categoryId) {
  const categoryIds = descendantCategoryIds(categoryId)
  return saleProducts.value.filter(product => relations.value.some(relation =>
    relation.spuId === product.id && categoryIds.has(relation.categoryId))).length
}

function preferredSku(spuId) {
  return skus.value
    .filter(item => item.spuId === spuId && item.status === 1 && item.stockQuantity > item.lockedQuantity)
    .sort((a, b) => Number(a.salePrice) - Number(b.salePrice) || a.sort - b.sort)[0]
}

function numericPrice(spuId) {
  return Number(preferredSku(spuId)?.salePrice ?? Number.MAX_SAFE_INTEGER)
}

function price(spuId) {
  const sku = preferredSku(spuId)
  return sku ? Number(sku.salePrice).toFixed(2) : '--'
}

function coverUrl(spuId) {
  return coverUrls.value.get(spuId) || ''
}

function ingredientSummary(value) {
  if (!Array.isArray(value) || !value.length) return '请查看药品说明书了解适用症状'
  return `主要成分：${value.map(item => item.name || item).filter(Boolean).join('、')}`
}

function addToCart() {
  if (!session.isLoggedIn) {
    session.requireLogin('购物车')
    return
  }
  ElMessage.info('购物车接口将在下一阶段接入')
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
</script>

<style scoped>
.catalog-page { padding: 30px 0 70px; }
.catalog-heading { display: flex; align-items: flex-end; justify-content: space-between; gap: 40px; margin-bottom: 26px; padding: 30px 36px; background: linear-gradient(120deg, #e7f7f0 0%, #f8fcfa 58%, #fff 100%); border: 1px solid #d8ece4; border-radius: 18px; }
.catalog-heading h1 { margin: 7px 0 8px; color: #173c31; font-size: 30px; }
.catalog-heading p { margin: 0; color: #6c7d77; }
.eyebrow { color: #16805f; font-size: 13px; font-weight: 700; letter-spacing: 2px; }
.drug-search { width: 360px; }
.drug-search :deep(.el-input__wrapper) { padding: 5px 16px; border-radius: 22px; box-shadow: 0 0 0 1px #d6e5df inset; }
.catalog-layout { display: grid; grid-template-columns: 230px minmax(0, 1fr); gap: 22px; align-items: start; }
.category-sidebar, .product-area { background: #fff; border: 1px solid #e5ece9; border-radius: 14px; }
.category-sidebar { position: sticky; top: 88px; overflow: hidden; }
.sidebar-title { display: flex; align-items: baseline; justify-content: space-between; padding: 20px; border-bottom: 1px solid #edf1ef; }
.sidebar-title strong { color: #193d32; font-size: 17px; }
.sidebar-title span, .product-toolbar span { color: #8b9994; font-size: 12px; }
.category-option { display: flex; align-items: center; width: 100%; gap: 10px; padding: 13px 16px; color: #566861; text-align: left; background: transparent; border: 0; border-bottom: 1px solid #f1f3f2; cursor: pointer; transition: 0.2s ease; }
.category-option:hover, .category-option.active { color: #157557; background: #edf8f3; }
.category-option.active { box-shadow: inset 3px 0 #16805f; }
.category-icon { display: inline-flex; align-items: center; justify-content: center; flex: 0 0 30px; width: 30px; height: 30px; color: #16805f; font-size: 12px; font-weight: 700; background: #dff3ea; border-radius: 9px; }
.category-label { display: flex; flex: 1; flex-direction: column; gap: 3px; min-width: 0; }
.category-label strong { overflow: hidden; font-size: 14px; text-overflow: ellipsis; white-space: nowrap; }
.category-label small { color: #9aa59f; font-size: 11px; }
.product-area { min-height: 580px; padding: 20px; }
.product-toolbar { display: flex; align-items: center; justify-content: space-between; margin-bottom: 18px; padding-bottom: 17px; border-bottom: 1px solid #edf1ef; }
.product-toolbar h2 { margin: 0 0 5px; color: #1d3d34; font-size: 21px; }
.sort-select { width: 145px; }
.product-grid { display: grid; grid-template-columns: repeat(3, minmax(0, 1fr)); gap: 16px; }
.product-card { overflow: hidden; background: #fff; border: 1px solid #e7ecea; border-radius: 12px; transition: transform 0.22s ease, box-shadow 0.22s ease, border-color 0.22s ease; }
.product-card:hover { border-color: #c9e4da; box-shadow: 0 12px 28px rgb(24 93 73 / 10%); transform: translateY(-3px); }
.product-image-wrap { position: relative; height: 190px; padding: 14px; background: linear-gradient(180deg, #fafcfb, #f4f8f6); }
.product-image, .product-image-empty { width: 100%; height: 100%; }
.product-image-empty { display: flex; align-items: center; justify-content: center; color: #9ba8a3; background: #f3f6f5; border-radius: 8px; }
.otc-badge { position: absolute; top: 14px; left: 14px; padding: 5px 8px; color: #137254; font-size: 11px; font-weight: 700; background: rgb(230 247 239 / 94%); border-radius: 6px; }
.product-info { padding: 16px; }
.product-info h3 { margin: 0 0 6px; overflow: hidden; color: #253b34; font-size: 17px; text-overflow: ellipsis; white-space: nowrap; }
.generic-name, .indication { margin: 0; color: #7b8984; font-size: 12px; }
.indication { height: 36px; margin-top: 9px; overflow: hidden; line-height: 18px; }
.specification { display: inline-block; max-width: 100%; margin-top: 12px; padding: 5px 8px; overflow: hidden; color: #64736e; font-size: 11px; text-overflow: ellipsis; white-space: nowrap; background: #f3f6f5; border-radius: 5px; }
.product-bottom { display: flex; align-items: flex-end; justify-content: space-between; gap: 8px; margin-top: 15px; }
.price-block { color: #e55439; white-space: nowrap; }
.price-block strong { font-size: 23px; }
.price-block small { color: #8e9995; }
.ai-floating-button { position: fixed; right: 30px; bottom: 28px; z-index: 20; display: flex; align-items: center; justify-content: center; width: 68px; height: 68px; color: #fff; background: linear-gradient(145deg, #1a9b73, #12694f); border: 5px solid rgb(255 255 255 / 85%); border-radius: 50%; box-shadow: 0 10px 26px rgb(20 105 79 / 32%); cursor: pointer; }
.ai-floating-button span, .ai-floating-button small { position: absolute; }
.ai-floating-button span { top: 13px; font-size: 18px; font-weight: 800; }
.ai-floating-button small { bottom: 10px; font-size: 10px; }
.ai-chat-card { position: fixed; right: 28px; bottom: 26px; z-index: 30; display: flex; flex-direction: column; width: 370px; height: 510px; overflow: hidden; background: #fff; border: 1px solid #dce9e4; border-radius: 18px; box-shadow: 0 18px 54px rgb(29 70 57 / 22%); }
.ai-chat-card header { display: flex; align-items: center; gap: 11px; padding: 16px; color: #fff; background: linear-gradient(120deg, #16805f, #1aa077); }
.ai-avatar { display: flex; align-items: center; justify-content: center; width: 38px; height: 38px; font-weight: 800; background: rgb(255 255 255 / 18%); border-radius: 12px; }
.ai-chat-card header > div:nth-child(2) { display: flex; flex: 1; flex-direction: column; gap: 3px; }
.ai-chat-card header span { font-size: 11px; opacity: 0.82; }
.ai-chat-card header button { color: #fff; font-size: 25px; background: transparent; border: 0; cursor: pointer; }
.chat-messages { flex: 1; padding: 18px; overflow-y: auto; background: #f7faf9; }
.chat-message { width: fit-content; max-width: 82%; margin-bottom: 12px; padding: 10px 12px; color: #4b5f58; font-size: 13px; line-height: 1.6; background: #fff; border-radius: 4px 13px 13px; box-shadow: 0 2px 8px rgb(34 80 66 / 6%); }
.chat-message.user { margin-left: auto; color: #fff; background: #188563; border-radius: 13px 4px 13px 13px; }
.chat-notice { padding: 7px 15px; color: #9b7a3b; font-size: 10px; text-align: center; background: #fff9e9; }
.chat-composer { display: flex; gap: 9px; padding: 13px; border-top: 1px solid #edf1ef; }
.chat-panel-enter-active, .chat-panel-leave-active { transition: opacity 0.22s ease, transform 0.22s ease; }
.chat-panel-enter-from, .chat-panel-leave-to { opacity: 0; transform: translateY(18px) scale(0.92); transform-origin: right bottom; }

@media (max-width: 960px) {
  .catalog-layout { grid-template-columns: 200px minmax(0, 1fr); }
  .product-grid { grid-template-columns: repeat(2, minmax(0, 1fr)); }
  .catalog-heading { align-items: stretch; flex-direction: column; gap: 20px; }
  .drug-search { width: 100%; }
}

@media (max-width: 720px) {
  .catalog-layout { grid-template-columns: 1fr; }
  .category-sidebar { position: static; }
  .product-grid { grid-template-columns: 1fr; }
  .ai-chat-card { right: 12px; bottom: 12px; width: calc(100% - 24px); }
}
</style>
