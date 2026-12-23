import { computed, ref, watch } from 'vue'
import { catalogApi } from '@/api/catalog'
import { verifiedSku } from './verifiedSku'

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

    const selectedSku = computed(() => verifiedSku(
      detail.value, props.recommendation.spuId, props.recommendation.skuId
    ))
    const drugName = computed(() => detail.value?.spu?.tradeName || detail.value?.spu?.genericName || (loading.value ? '正在加载药品…' : '推荐药品'))
    const coverImage = computed(() => {
      const images = detail.value?.images || []
      const skuMain = images.find(image => Number(image.skuId) === Number(selectedSku.value?.id) && image.imageType === 'MAIN')
      const spuMain = images.find(image => !image.skuId && image.imageType === 'MAIN')
      return selectedSku.value ? (skuMain || spuMain)?.contentUrl || '' : ''
    })

    watch(
      () => [props.recommendation.spuId, props.recommendation.skuId],
      ([spuId]) => loadDetail(spuId),
      { immediate: true }
    )

    async function loadDetail(spuId) {
      const sequence = ++requestSequence
      detail.value = null
      if (!spuId) return
      loading.value = true
      failed.value = false
      try {
        const result = await catalogApi.drugDetail(spuId)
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
