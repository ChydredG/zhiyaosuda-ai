import { onMounted, ref } from 'vue'
import dayjs from 'dayjs'
import { ElMessage, ElMessageBox } from 'element-plus'
import { useRouter } from 'vue-router'
import { orderApi } from '@/api/order'
import { useSessionStore } from '@/stores/session'

// 后端状态到用户可读文案和 Element Plus 标签样式的映射。
const STATUS_META = {
  PENDING_PROCESSING: { label: '待处理', type: 'warning' },
  PREPARING: { label: '备货中', type: 'primary' },
  DELIVERING: { label: '配送中', type: 'primary' },
  COMPLETED: { label: '已完成', type: 'success' },
  REFUNDED: { label: '已退款', type: 'info' }
}

export default {
  name: 'OrderView',
  setup() {
    const router = useRouter()
    const session = useSessionStore()
    const loading = ref(false)
    const busyId = ref(null)
    const orders = ref([])
    const status = ref('')
    const currentPage = ref(1)
    const pageSize = 10
    const total = ref(0)
    const statusOptions = Object.entries(STATUS_META).map(([value, meta]) => ({ value, label: meta.label }))

    onMounted(() => {
      if (!session.isLoggedIn) {
        session.requireLogin('/orders')
        router.replace('/')
        return
      }
      loadOrders()
    })

    async function loadOrders(page = currentPage.value) {
      // 状态筛选和分页都交给后端，前端只负责展示当前用户的数据。
      currentPage.value = page
      loading.value = true
      try {
        const result = await orderApi.list({ current: page, size: pageSize, status: status.value || undefined })
        orders.value = result?.records || []
        total.value = Number(result?.total || 0)
      } catch (error) {
        ElMessage.error(error.message || '订单加载失败')
      } finally {
        loading.value = false
      }
    }

    async function refund(order) {
      // 当前仅在配送前显示退款入口，后端仍会进行最终状态校验。
      let reason
      try {
        const result = await ElMessageBox.prompt('退款会立即完成并释放锁定库存。', '申请退款', {
          inputPlaceholder: '请输入退款原因',
          inputValidator: value => Boolean(value?.trim()) || '请输入退款原因',
          confirmButtonText: '确认退款',
          type: 'warning'
        })
        reason = result.value
      } catch {
        return
      }
      busyId.value = order.id
      try {
        const updated = await orderApi.refund(order.id, reason)
        orders.value = orders.value.map(item => item.id === order.id ? updated : item)
        ElMessage.success('退款已完成')
      } catch (error) {
        ElMessage.error(error.message || '退款失败')
      } finally {
        busyId.value = null
      }
    }

    function canRefund(order) {
      // 已付款且尚未开始配送时才允许自动全额退款。
      return order.payStatus === 'PAID' && ['PENDING_PROCESSING', 'PREPARING'].includes(order.status)
    }

    function statusLabel(value) {
      return STATUS_META[value]?.label || value
    }

    function statusType(value) {
      return STATUS_META[value]?.type || 'info'
    }

    function paymentLabel(value) {
      return value === 'REFUNDED' ? '已退款' : '已付款'
    }

    function totalQuantity(order) {
      return (order.items || []).reduce((sum, item) => sum + Number(item.quantity || 0), 0)
    }

    function money(value) {
      return Number(value || 0).toFixed(2)
    }

    function formatTime(value) {
      return value ? dayjs(value).format('YYYY-MM-DD HH:mm') : '--'
    }

    return {
      busyId, canRefund, currentPage, formatTime, loadOrders, loading, money, orders, pageSize,
      paymentLabel, refund, status, statusLabel, statusOptions, statusType, total, totalQuantity
    }
  }
}
