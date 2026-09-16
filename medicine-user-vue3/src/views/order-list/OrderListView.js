import { onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import dayjs from 'dayjs'
import { ElMessage } from 'element-plus'
import { orderApi } from '@/api/order'
import { useSessionStore } from '@/stores/session'

export default {
  name: 'OrderListView',
  setup() {
    const router = useRouter()
    const session = useSessionStore()
    const loading = ref(false)
    const orders = ref([])
    const status = ref('')
    const statusOptions = [
      { label: '待处理', value: 'PENDING_PROCESSING' },
      { label: '配送中', value: 'DELIVERING' },
      { label: '已完成', value: 'COMPLETED' },
      { label: '已退款', value: 'REFUNDED' }
    ]

    onMounted(loadOrders)

    async function loadOrders() {
      if (!session.token) {
        session.requireLogin('/orders')
        router.replace('/')
        return
      }
      loading.value = true
      try {
        orders.value = await orderApi.list(status.value)
      } catch (error) {
        ElMessage.error(error.message || '订单加载失败')
      } finally {
        loading.value = false
      }
    }

    function statusLabel(value) {
      return { PENDING_PROCESSING: '待处理', PREPARING: '备货中', DELIVERING: '配送中', COMPLETED: '已完成', CANCELLED: '已取消', REFUNDED: '已退款' }[value] || value
    }
    function statusType(value) {
      return { COMPLETED: 'success', REFUNDED: 'info', CANCELLED: 'info', DELIVERING: 'warning' }[value] || 'primary'
    }
    function deliveryLabel(value) {
      return { WAITING_ACCEPT: '等待骑手接单', WAITING_PICKUP: '待骑手取货', DELIVERING: '骑手配送中', COMPLETED: '已送达', EXCEPTION: '配送异常' }[value] || value
    }
    function payLabel(value) { return value === 'REFUNDED' ? '已退款' : '已付款' }
    function formatTime(value) { return value ? dayjs(value).format('YYYY-MM-DD HH:mm') : '--' }
    function money(value) { return Number(value || 0).toFixed(2) }
    function maskPhone(phone) { return phone?.length === 11 ? `${phone.slice(0, 3)}****${phone.slice(7)}` : phone }

    return { deliveryLabel, formatTime, loadOrders, loading, maskPhone, money, orders, payLabel, status, statusLabel, statusOptions, statusType }
  }
}
