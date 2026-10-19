import { onMounted, reactive, ref } from 'vue'
import dayjs from 'dayjs'
import { ElMessage, ElMessageBox } from 'element-plus'
import { orderApi } from '@/api/order'
import { riderApi } from '@/api/rider'

export default {
  name: 'OrderManageView',
  setup() {
    const loading = ref(false); const saving = ref(false); const detailVisible = ref(false); const assignVisible = ref(false)
    const selected = ref(null); const riderId = ref(null); const riders = ref([])
    const page = reactive({ records: [], total: 0 })
    const query = reactive({ current: 1, size: 10, keyword: '', status: '' })
    const statuses = [{ label: '待处理', value: 'PENDING_PROCESSING' }, { label: '备货中', value: 'PREPARING' }, { label: '配送中', value: 'DELIVERING' }, { label: '已完成', value: 'COMPLETED' }, { label: '已取消', value: 'CANCELLED' }, { label: '已退款', value: 'REFUNDED' }]

    async function load() { loading.value = true; try { Object.assign(page, await orderApi.page(query)) } catch (e) { ElMessage.error(e.message) } finally { loading.value = false } }
    function search() { query.current = 1; load() }
    function reset() { Object.assign(query, { current: 1, keyword: '', status: '' }); load() }
    function showDetail(row) { selected.value = row; detailVisible.value = true }
    async function openAssign(row) { selected.value = row; riderId.value = row.riderId; assignVisible.value = true; try { riders.value = (await riderApi.page()).records || [] } catch (e) { ElMessage.error(e.message) } }
    async function assign() { saving.value = true; try { await orderApi.assignRider(selected.value.id, riderId.value); assignVisible.value = false; ElMessage.success('骑手已指派'); await load() } catch (e) { ElMessage.error(e.message) } finally { saving.value = false } }
    async function prepare(row) { try { await orderApi.prepare(row.id); ElMessage.success('订单已进入备货'); await load() } catch (e) { ElMessage.error(e.message || '操作失败') } }
    async function refund(row) { try { const { value } = await ElMessageBox.prompt('请输入退款原因', `退款订单 ${row.orderNo}`, { inputPattern: /\S+/, inputErrorMessage: '退款原因不能为空', confirmButtonText: '确认退款', cancelButtonText: '取消', type: 'warning' }); await orderApi.refund(row.id, value); ElMessage.success('模拟退款已完成'); await load() } catch (e) { if (e !== 'cancel' && e !== 'close') ElMessage.error(e.message || '退款失败') } }
    const statusLabel = value => ({ PENDING_PROCESSING: '待处理', PREPARING: '备货中', DELIVERING: '配送中', COMPLETED: '已完成', CANCELLED: '已取消', REFUNDED: '已退款' }[value] || value)
    const statusType = value => ({ COMPLETED: 'success', REFUNDED: 'info', CANCELLED: 'info', DELIVERING: 'warning' }[value] || 'primary')
    const deliveryLabel = value => ({ WAITING_ACCEPT: '待骑手接单', WAITING_PICKUP: '待取货', DELIVERING: '配送中', COMPLETED: '已送达', EXCEPTION: '异常待处理' }[value] || '未指派')
    const workLabel = value => ({ AVAILABLE: '可接单', BUSY: '配送中', OFFLINE: '离线' }[value] || value)
    const eventLabel = value => ({ PREPARING: '门店开始备货', CANCELLED: '订单已取消', ASSIGNED: '已指派骑手', REASSIGNED: '已改派骑手', ACCEPTED: '骑手已接单', REJECTED: '骑手拒单', PICKED_UP: '骑手已取货', COMPLETED: '已送达', EXCEPTION_REPORTED: '配送异常' }[value] || value)
    const canAssign = row => (row.status === 'PREPARING' && !row.riderId) || (row.deliveryStatus === 'EXCEPTION' && ['PREPARING', 'DELIVERING'].includes(row.status))
    const canRefund = row => row.payStatus === 'PAID' && !row.riderId && !row.deliveryStatus
    const money = value => Number(value || 0).toFixed(2)
    const formatTime = value => value ? dayjs(value).format('YYYY-MM-DD HH:mm') : '--'
    onMounted(load)
    return { assign, assignVisible, canAssign, canRefund, deliveryLabel, detailVisible, eventLabel, formatTime, load, loading, money, openAssign, page, prepare, query, refund, reset, riderId, riders, saving, search, selected, showDetail, statuses, statusLabel, statusType, workLabel }
  }
}
