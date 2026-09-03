import { computed, onMounted, ref } from 'vue'
import { useRoute } from 'vue-router'
import { ElMessage } from 'element-plus'
import { catalogApi } from '@/api/catalog'
import { useCartStore } from '@/stores/cart'
import { useSessionStore } from '@/stores/session'

export default {
  name: 'DrugDetailView',
  setup() {
    const route = useRoute()
    const session = useSessionStore()
    const cart = useCartStore()
    const loading = ref(false)
    const drug = ref(null)
    const selectedSkuId = ref(null)
    const currentImage = ref('')

    const selectedSku = computed(() => drug.value?.skus.find(sku => sku.id === selectedSkuId.value) || null)
    const visibleImages = computed(() => {
      if (!drug.value) return []
      return drug.value.images.filter(image => !image.skuId || image.skuId === selectedSkuId.value)
    })
    const visibleImageUrls = computed(() => visibleImages.value.map(image => image.contentUrl))
    const ingredientText = computed(() => normalizeIngredients(drug.value?.spu?.activeIngredients).join('、') || '请查看药品说明书')
    const instructionSections = computed(() => {
      const spu = drug.value?.spu || {}
      return [
        { title: '适应症', content: spu.indications },
        { title: '用法用量', content: spu.dosage },
        { title: '禁忌', content: spu.contraindications },
        { title: '不良反应', content: spu.adverseReactions },
        { title: '注意事项', content: spu.precautions },
        { title: '药物相互作用', content: spu.interactions },
        { title: '特殊人群', content: spu.specialPopulations },
        { title: '完整说明', content: spu.instructionFullText }
      ]
    })

    onMounted(loadDetail)

    async function loadDetail() {
      loading.value = true
      try {
        drug.value = await catalogApi.drugDetail(route.params.id)
        const preferred = drug.value.skus.find(sku => sku.inStock) || drug.value.skus[0]
        selectedSkuId.value = preferred?.id || null
        syncCurrentImage()
      } catch (error) {
        drug.value = null
        ElMessage.error(error.message || '药品详情加载失败')
      } finally {
        loading.value = false
      }
    }

    function selectSku(sku) {
      selectedSkuId.value = sku.id
      syncCurrentImage()
    }

    function syncCurrentImage() {
      const images = drug.value?.images || []
      const skuMain = images.find(image => image.skuId === selectedSkuId.value && image.imageType === 'MAIN')
      const spuMain = images.find(image => !image.skuId && image.imageType === 'MAIN')
      const firstVisible = images.find(image => !image.skuId || image.skuId === selectedSkuId.value)
      currentImage.value = (skuMain || spuMain || firstVisible)?.contentUrl || ''
    }

    function normalizeIngredients(value) {
      if (typeof value === 'string') {
        try { value = JSON.parse(value) } catch { return value.trim() ? [value.trim()] : [] }
      }
      if (!Array.isArray(value)) return []
      return value.map(item => String(typeof item === 'string' ? item : item?.name || '').trim()).filter(Boolean)
    }

    function money(value) {
      return Number(value || 0).toFixed(2)
    }

    async function addToCart() {
      if (!session.isLoggedIn) {
        session.requireLogin('/cart')
        return
      }
      if (!selectedSku.value?.inStock) {
        ElMessage.warning('当前规格暂时缺货')
        return
      }
      try {
        await cart.add(selectedSku.value.id, 1)
        ElMessage.success('已加入购物车')
      } catch (error) {
        ElMessage.error(error.message || '加入购物车失败')
      }
    }

    return {
      addToCart, currentImage, drug, ingredientText, instructionSections, loading, money,
      selectedSku, selectedSkuId, selectSku, visibleImages, visibleImageUrls
    }
  }
}
