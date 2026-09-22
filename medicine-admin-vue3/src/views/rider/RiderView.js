import { onMounted, reactive, ref } from 'vue'
import dayjs from 'dayjs'
import { ElMessage } from 'element-plus'
import { riderApi } from '@/api/rider'

// 骑手状态对应的中文文案和标签颜色。
const STATUS_META = {
  AVAILABLE: { label: '可接单', type: 'success' },
  DELIVERING: { label: '配送中', type: 'primary' },
  OFFLINE: { label: '已下线', type: 'info' },
  DISABLED: { label: '已禁用', type: 'danger' }
}

export default {
  name: 'RiderView',
  setup() {
    const loading = ref(false)
    const saving = ref(false)
    const riders = ref([])
    const keyword = ref('')
    const status = ref('')
    const current = ref(1)
    const pageSize = 20
    const total = ref(0)
    const dialogVisible = ref(false)
    const formRef = ref(null)
    const form = reactive({ id: null, name: '', phone: '' })
    const statusOptions = Object.entries(STATUS_META).map(([value, meta]) => ({ value, label: meta.label }))
    const manualStatuses = statusOptions.filter(item => item.value !== 'DELIVERING')
    const rules = {
      name: [{ required: true, message: '请输入骑手姓名', trigger: 'blur' }],
      phone: [{ required: true, pattern: /^1[3-9]\d{9}$/, message: '请输入正确的手机号', trigger: 'blur' }]
    }

    onMounted(loadRiders)

    async function loadRiders(page = current.value) {
      // 分页和筛选参数直接传给后端，保证数据量增大后仍可用。
      current.value = page
      loading.value = true
      try {
        const result = await riderApi.list({ current: page, size: pageSize, keyword: keyword.value || undefined, status: status.value || undefined })
        riders.value = result?.records || []
        total.value = Number(result?.total || 0)
      } catch (error) {
        ElMessage.error(error.message || '骑手加载失败')
      } finally {
        loading.value = false
      }
    }

    function openDialog(rider) {
      // 同一个表单兼容新增和编辑；有 id 表示编辑已有骑手。
      Object.assign(form, rider ? { id: rider.id, name: rider.name, phone: rider.phone } : { id: null, name: '', phone: '' })
      dialogVisible.value = true
    }

    async function save() {
      // 前端先做格式校验，后端仍会执行手机号唯一性和忙碌状态校验。
      if (!await formRef.value?.validate().catch(() => false)) return
      saving.value = true
      try {
        const payload = { name: form.name.trim(), phone: form.phone }
        if (form.id) await riderApi.update(form.id, payload)
        else await riderApi.create(payload)
        dialogVisible.value = false
        await loadRiders(form.id ? current.value : 1)
        ElMessage.success(form.id ? '骑手资料已更新' : '骑手已创建')
      } catch (error) {
        ElMessage.error(error.message || '保存失败')
      } finally {
        saving.value = false
      }
    }

    async function changeStatus(rider, value) {
      // 页面不提供 DELIVERING 选项，该状态由订单指派和完成动作自动维护。
      try {
        const updated = await riderApi.updateStatus(rider.id, value)
        riders.value = riders.value.map(item => item.id === rider.id ? updated : item)
        ElMessage.success('骑手状态已更新')
      } catch (error) {
        ElMessage.error(error.message || '状态更新失败')
      }
    }

    function statusLabel(value) { return STATUS_META[value]?.label || value }
    function statusType(value) { return STATUS_META[value]?.type || 'info' }
    function formatTime(value) { return value ? dayjs(value).format('YYYY-MM-DD HH:mm') : '--' }

    return {
      changeStatus, current, dialogVisible, form, formRef, formatTime, keyword, loadRiders, loading,
      manualStatuses, openDialog, pageSize, riders, rules, save, saving, status, statusLabel,
      statusOptions, statusType, total
    }
  }
}
