import { onMounted, reactive, ref } from 'vue'
import dayjs from 'dayjs'
import { ElMessage } from 'element-plus'
import { inventoryApi } from '@/api/inventory'

export default {
  name: 'InventoryView',
  setup() {
    const loading = ref(false)
    const saving = ref(false)
    const activeTab = ref('warning')
    const adjustVisible = ref(false)
    const warningPage = reactive({ records: [], total: 0 })
    const changePage = reactive({ records: [], total: 0 })
    const warningQuery = reactive({ current: 1, size: 20 })
    const changeQuery = reactive({ current: 1, size: 20 })
    const form = reactive({ skuId: null, operation: 'IN', quantity: 1, reason: '' })

    async function loadWarnings() { loading.value = true; try { Object.assign(warningPage, await inventoryApi.lowStock(warningQuery)) } catch (e) { ElMessage.error(e.message) } finally { loading.value = false } }
    async function loadChanges() { loading.value = true; try { Object.assign(changePage, await inventoryApi.changes(changeQuery)) } catch (e) { ElMessage.error(e.message) } finally { loading.value = false } }
    function load() { return activeTab.value === 'warning' ? loadWarnings() : loadChanges() }
    function openAdjust(row) { Object.assign(form, { skuId: row?.skuId || null, operation: 'IN', quantity: 1, reason: '' }); adjustVisible.value = true }
    async function submitAdjust() {
      if (!form.skuId || !form.quantity || !form.reason.trim()) { ElMessage.warning('请完整填写 SKU、数量和调整原因'); return }
      saving.value = true
      try { await inventoryApi.adjust({ ...form, reason: form.reason.trim() }); adjustVisible.value = false; ElMessage.success('库存调整成功，已记录流水'); await loadWarnings(); if (activeTab.value === 'changes') await loadChanges() }
      catch (e) { ElMessage.error(e.message || '库存调整失败') }
      finally { saving.value = false }
    }
    const typeLabel = value => ({ SALE_OUT: '销售出库', REFUND_IN: '退款入库', CANCEL_IN: '取消回库', MANUAL_IN: '人工入库', MANUAL_OUT: '人工出库' }[value] || value)
    const formatTime = value => value ? dayjs(value).format('YYYY-MM-DD HH:mm:ss') : '--'
    onMounted(loadWarnings)
    return { activeTab, adjustVisible, changePage, changeQuery, form, formatTime, load, loadChanges, loadWarnings, loading, openAdjust, saving, submitAdjust, typeLabel, warningPage, warningQuery }
  }
}
