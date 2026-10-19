import { computed, onMounted, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { dashboardApi } from '@/api/dashboard'

export default {
  name: 'DashboardView',
  setup() {
    const loading = ref(false)
    const overview = ref({})
    const cards = computed(() => [
      { label: '今日订单', value: overview.value.todayOrderCount || 0 },
      { label: '今日销售额', value: `￥${Number(overview.value.todaySalesAmount || 0).toFixed(2)}` },
      { label: '在售药品', value: overview.value.onSaleDrugCount || 0 },
      { label: 'AI 会话', value: overview.value.aiConversationCount || 0 }
    ])

    async function load() {
      loading.value = true
      try { overview.value = await dashboardApi.overview() }
      catch (error) { ElMessage.error(error.message || '工作台数据加载失败') }
      finally { loading.value = false }
    }
    onMounted(load)

    return { cards, loading, overview }
  }
}
