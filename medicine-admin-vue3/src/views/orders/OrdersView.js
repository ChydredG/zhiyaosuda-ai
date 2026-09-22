import { onMounted, ref } from 'vue'
import dayjs from 'dayjs'
import { ElMessage, ElMessageBox } from 'element-plus'
import { adminOrderApi } from '@/api/order'
import { riderApi } from '@/api/rider'

// 订单状态统一映射，避免模板中重复判断文案和颜色。
const STATUS_META = {
  PENDING_PROCESSING: { label: '待处理', type: 'warning' },
  PREPARING: { label: '备货中', type: 'primary' },
  DELIVERING: { label: '配送中', type: 'primary' },
  COMPLETED: { label: '已完成', type: 'success' },
  REFUNDED: { label: '已退款', type: 'info' }
}

export default {
  name: 'OrdersView',
  setup() {
    const loading = ref(false)
    const busyId = ref(null)
    const orders = ref([])
    const keyword = ref('')
    const status = ref('')
    const current = ref(1)
    const pageSize = 10
    const total = ref(0)
    const assignVisible = ref(false)
    const assigning = ref(false)
    const assigningOrder = ref(null)
    const selectedRiderId = ref(null)
    const availableRiders = ref([])
    const statusOptions = Object.entries(STATUS_META).map(([value, meta]) => ({ value, label: meta.label }))

    onMounted(loadOrders)

    async function loadOrders(page = current.value) {
      current.value = page
      loading.value = true
      try {
        const result = await adminOrderApi.list({ current: page, size: pageSize, keyword: keyword.value || undefined, status: status.value || undefined })
        orders.value = result?.records || []
        total.value = Number(result?.total || 0)
      } catch (error) {
        ElMessage.error(error.message || '订单加载失败')
      } finally {
        loading.value = false
      }
    }

    async function action(order, request, success) {
      // 所有单订单动作共用忙碌状态、列表替换和错误提示逻辑。
      busyId.value = order.id
      try {
        const updated = await request()
        replaceOrder(updated)
        ElMessage.success(success)
      } catch (error) {
        ElMessage.error(error.message || '操作失败')
      } finally {
        busyId.value = null
      }
    }

    function prepare(order) {
      return action(order, () => adminOrderApi.prepare(order.id), '订单已开始备货')
    }

    async function openAssign(order) {
      assigningOrder.value = order
      selectedRiderId.value = null
      assignVisible.value = true
      try {
        // 只加载空闲骑手；服务端指派时还会加锁并再次校验。
        const page = await riderApi.list({ current: 1, size: 100, status: 'AVAILABLE' })
        availableRiders.value = page?.records || []
      } catch (error) {
        ElMessage.error(error.message || '可用骑手加载失败')
      }
    }

    async function assign() {
      if (!assigningOrder.value || !selectedRiderId.value) return
      assigning.value = true
      try {
        const updated = await adminOrderApi.assignRider(assigningOrder.value.id, selectedRiderId.value)
        replaceOrder(updated)
        assignVisible.value = false
        ElMessage.success('骑手已指派，订单进入配送中')
      } catch (error) {
        ElMessage.error(error.message || '骑手指派失败')
      } finally {
        assigning.value = false
      }
    }

    async function complete(order) {
      // 完成动作会正式扣减库存并让骑手恢复可接单，因此需要二次确认。
      try {
        await ElMessageBox.confirm('确认骑手已送达该订单？', '完成配送', { type: 'warning' })
      } catch { return }
      return action(order, () => adminOrderApi.complete(order.id), '订单已完成，骑手恢复可接单')
    }

    async function refund(order) {
      // 当前后台退款与用户退款规则一致：配送前全额退款。
      let reason
      try {
        const result = await ElMessageBox.prompt('退款将立即完成并释放锁定库存。', '订单退款', {
          inputPlaceholder: '请输入退款原因',
          inputValidator: value => Boolean(value?.trim()) || '请输入退款原因',
          type: 'warning'
        })
        reason = result.value
      } catch { return }
      return action(order, () => adminOrderApi.refund(order.id, reason), '订单已退款')
    }

    function replaceOrder(order) {
      orders.value = orders.value.map(item => item.id === order.id ? order : item)
    }
    function canRefund(order) { return order.payStatus === 'PAID' && ['PENDING_PROCESSING', 'PREPARING'].includes(order.status) }
    function statusLabel(value) { return STATUS_META[value]?.label || value }
    function statusType(value) { return STATUS_META[value]?.type || 'info' }
    function money(value) { return Number(value || 0).toFixed(2) }
    function formatTime(value) { return value ? dayjs(value).format('YYYY-MM-DD HH:mm') : '--' }

    return {
      assign, assigning, assignVisible, availableRiders, busyId, canRefund, complete, current, formatTime,
      keyword, loadOrders, loading, money, openAssign, orders, pageSize, prepare, refund, selectedRiderId,
      status, statusLabel, statusOptions, statusType, total
    }
  }
}
