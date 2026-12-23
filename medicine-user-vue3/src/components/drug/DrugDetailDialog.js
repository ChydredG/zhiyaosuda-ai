import { computed, ref, watch } from 'vue'
import { verifiedSku } from '@/components/ai/verifiedSku'
import { ElMessage } from 'element-plus'
import { catalogApi } from '@/api/catalog'
import { useCartStore } from '@/stores/cart'
import { useSessionStore } from '@/stores/session'

export default {
  name: 'DrugDetailDialog',
  props: {
    modelValue: { type: Boolean, default: false },
    spuId: { type: [Number, String], default: null },
    initialSkuId: { type: [Number, String], default: null }
  },
  emits: ['update:modelValue'],
  setup(props) {
    const session = useSessionStore()
    const cart = useCartStore()
    const loading = ref(false)
    const drug = ref(null)
    const selectedSkuId = ref(null)
    const currentImage = ref('')
    const quantity = ref(1)
    let requestSequence = 0

    const invalidRecommendation = computed(() => props.initialSkuId != null && !!drug.value &&
      !verifiedSku(drug.value, props.spuId, props.initialSkuId))
    const selectedSku = computed(() => (drug.value?.skus || []).find(sku => Number(sku.id) === Number(selectedSkuId.value)) || null)
    const visibleImages = computed(() => {
      if (!drug.value) return []
      return (drug.value.images || []).filter(image => !image.skuId || Number(image.skuId) === Number(selectedSkuId.value))
    })
    const visibleImageUrls = computed(() => visibleImages.value.map(image => image.contentUrl))
    const purchaseMinimum = computed(() => skuPurchaseMinimum(selectedSku.value))
    const purchaseLimit = computed(() => skuPurchaseLimit(selectedSku.value))
    const canPurchase = computed(() => Boolean(
      !invalidRecommendation.value && selectedSku.value?.inStock && Number(selectedSku.value.availableStock) >= purchaseMinimum.value
    ))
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

    watch(
      () => [props.modelValue, props.spuId, props.initialSkuId],
      ([open, spuId]) => {
        if (open && spuId) loadDetail(spuId)
      },
      { immediate: true }
    )

    async function loadDetail(spuId) {
      const sequence = ++requestSequence
      loading.value = true
      selectedSkuId.value = null
      drug.value = null
      try {
        const detail = await catalogApi.drugDetail(spuId)
        if (sequence !== requestSequence) return
        drug.value = detail
        const skus = detail?.skus || []
        const preferred = props.initialSkuId != null
          ? verifiedSku(detail, spuId, props.initialSkuId)
          : skus.find(sku => sku.inStock) || skus[0]
        selectedSkuId.value = preferred?.id || null
        quantity.value = skuPurchaseMinimum(preferred)
        syncCurrentImage()
      } catch (error) {
        if (sequence === requestSequence) {
          drug.value = null
          ElMessage.error(error.message || '药品详情加载失败')
        }
      } finally {
        if (sequence === requestSequence) loading.value = false
      }
    }

    function selectSku(sku) {
      if (invalidRecommendation.value) return
      selectedSkuId.value = sku.id
      quantity.value = Math.max(
        skuPurchaseMinimum(sku),
        Math.min(quantity.value, skuPurchaseLimit(sku))
      )
      syncCurrentImage()
    }

    function skuPurchaseMinimum(sku) {
      return Math.max(1, Number(sku?.minPurchaseQuantity) || 1)
    }

    function skuPurchaseLimit(sku) {
      const minimum = skuPurchaseMinimum(sku)
      const configuredMaximum = Math.max(minimum, Number(sku?.maxPurchaseQuantity) || 99)
      const availableStock = Math.max(0, Number(sku?.availableStock) || 0)
      return Math.max(minimum, Math.min(configuredMaximum, availableStock))
    }

    function syncCurrentImage() {
      const images = drug.value?.images || []
      const skuMain = images.find(image => Number(image.skuId) === Number(selectedSkuId.value) && image.imageType === 'MAIN')
      const spuMain = images.find(image => !image.skuId && image.imageType === 'MAIN')
      const firstVisible = images.find(image => !image.skuId || Number(image.skuId) === Number(selectedSkuId.value))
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
      if (!canPurchase.value) {
        ElMessage.warning('当前规格暂时不可购买')
        return
      }
      try {
        await cart.add(selectedSku.value.id, quantity.value)
        ElMessage.success('已加入购物车')
      } catch (error) {
        ElMessage.error(error.message || '加入购物车失败')
      }
    }

    function resetDialog() {
      requestSequence++
      drug.value = null
      selectedSkuId.value = null
      currentImage.value = ''
      quantity.value = 1
      loading.value = false
    }

    return {
      addToCart, canPurchase, invalidRecommendation, currentImage, drug, ingredientText, instructionSections, loading, money,
      purchaseLimit, purchaseMinimum, quantity, resetDialog, selectedSku, selectedSkuId, selectSku,
      visibleImages, visibleImageUrls
    }
  }
}
