import { computed, onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import dayjs from 'dayjs'
import { ElMessage, ElMessageBox } from 'element-plus'
import { orderApi } from '@/api/order'
import { useSessionStore } from '@/stores/session'

export default {
  name: 'OrderDetailView',
  setup() {
    const route = useRoute()
    const router = useRouter()
    const session = useSessionStore()
    const loading = ref(false)
    const cancelling = ref(false)
    const order = ref(null)
    const canCancel = computed(() => ['PENDING_PROCESSING', 'PREPARING'].includes(order.value?.status) && !order.value?.deliveryStatus)

    onMounted(loadOrder)

    async function loadOrder() {
      if (!session.token) {
        session.requireLogin(route.fullPath)
        router.replace('/')
        return
      }
      loading.value = true
      try { order.value = await orderApi.detail(route.params.id) }
      catch (error) { ElMessage.error(error.message || '订单加载失败') }
      finally { loading.value = false }
    }

    async function cancelOrder() {
      try {
        const { value } = await ElMessageBox.prompt('请简要说明取消原因', '取消订单', {
          confirmButtonText: '确认取消', cancelButtonText: '暂不取消', inputValidator: value => Boolean(value?.trim()) || '请输入取消原因', inputPattern: /^.{1,500}$/s
        })
        cancelling.value = true
        order.value = await orderApi.cancel(order.value.id, value.trim())
        ElMessage.success('订单已取消，模拟款项已原路退回')
      } catch (error) {
        if (error !== 'cancel' && error !== 'close') ElMessage.error(error.message || '取消订单失败')
      } finally { cancelling.value = false }
    }

    function statusLabel(value) { return { PENDING_PROCESSING: '待处理', PREPARING: '备货中', DELIVERING: '配送中', COMPLETED: '已完成', CANCELLED: '已取消', REFUNDED: '已退款' }[value] || value }
    function statusType(value) { return { COMPLETED: 'success', REFUNDED: 'info', CANCELLED: 'info', DELIVERING: 'warning' }[value] || 'primary' }
    function eventLabel(value) { return { PREPARING: '门店开始备货', CANCELLED: '订单已取消', ASSIGNED: '已指派骑手', REASSIGNED: '已重新指派骑手', ACCEPTED: '骑手已接单', REJECTED: '骑手已拒单', PICKED_UP: '骑手已取货', COMPLETED: '订单已送达', EXCEPTION_REPORTED: '配送异常' }[value] || value }
    function formatTime(value) { return value ? dayjs(value).format('YYYY-MM-DD HH:mm') : '--' }
    function money(value) { return Number(value || 0).toFixed(2) }

    return { canCancel, cancelOrder, cancelling, eventLabel, formatTime, loading, money, order, statusLabel, statusType }
  }
}
