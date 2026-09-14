import { computed, ref, watch } from 'vue'
import { catalogApi } from '@/api/catalog'

const detailCache = new Map()

function cachedDrugDetail(spuId) {
  const key = String(spuId)
  if (!detailCache.has(key)) {
    const request = catalogApi.drugDetail(spuId).catch(error => {
      detailCache.delete(key)
      throw error
    })
    detailCache.set(key, request)
  }
  return detailCache.get(key)
}

export default {
  name: 'AiDrugRecommendationCard',
  props: {
    recommendation: { type: Object, required: true }
  },
  emits: ['select'],
  setup(props) {
    const loading = ref(false)
    const failed = ref(false)
    const detail = ref(null)
    let requestSequence = 0

    const selectedSku = computed(() => {
      const skus = detail.value?.skus || []
      return skus.find(sku => Number(sku.id) === Number(props.recommendation.skuId)) ||
        skus.find(sku => sku.inStock) || skus[0] || null
    })
    const drugName = computed(() => detail.value?.spu?.tradeName || detail.value?.spu?.genericName || (loading.value ? '正在加载药品…' : '推荐药品'))
    const coverImage = computed(() => {
      const images = detail.value?.images || []
      const skuMain = images.find(image => Number(image.skuId) === Number(selectedSku.value?.id) && image.imageType === 'MAIN')
      const spuMain = images.find(image => !image.skuId && image.imageType === 'MAIN')
      return (skuMain || spuMain || images[0])?.contentUrl || ''
    })

    watch(
      () => props.recommendation.spuId,
      spuId => loadDetail(spuId),
      { immediate: true }
    )

    async function loadDetail(spuId) {
      if (!spuId) return
      const sequence = ++requestSequence
      loading.value = true
      failed.value = false
      try {
        const result = await cachedDrugDetail(spuId)
        if (sequence === requestSequence) detail.value = result
      } catch {
        if (sequence === requestSequence) failed.value = true
      } finally {
        if (sequence === requestSequence) loading.value = false
      }
    }

    function money(value) {
      return Number(value || 0).toFixed(2)
    }

    return { coverImage, drugName, failed, loading, money, selectedSku }
  }
}
