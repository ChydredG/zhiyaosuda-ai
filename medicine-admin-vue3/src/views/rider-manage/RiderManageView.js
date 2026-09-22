import { onMounted, reactive, ref } from 'vue'
import dayjs from 'dayjs'
import { ElMessage, ElMessageBox } from 'element-plus'
import { riderApi } from '@/api/rider'

const emptyForm = () => ({ id: null, name: '', phone: '', avatarUrl: '', workStatus: 'OFFLINE', status: 1 })

export default {
  name: 'RiderManageView',
  setup() {
    const loading = ref(false); const saving = ref(false); const dialogVisible = ref(false); const formRef = ref(); const riders = ref([])
    const form = reactive(emptyForm())
    const rules = { name: [{ required: true, message: '请输入骑手姓名', trigger: 'blur' }], phone: [{ required: true, pattern: /^1[3-9]\d{9}$/, message: '请输入正确的手机号', trigger: 'blur' }] }
    async function load() { loading.value = true; try { riders.value = (await riderApi.page()).records || [] } catch (e) { ElMessage.error(e.message) } finally { loading.value = false } }
    function openDialog(row) { Object.assign(form, emptyForm(), row || {}); dialogVisible.value = true }
    async function save() { try { await formRef.value.validate() } catch { return } saving.value = true; const payload = { ...form }; delete payload.id; try { if (form.id) await riderApi.update(form.id, payload); else await riderApi.create(payload); dialogVisible.value = false; ElMessage.success('骑手信息已保存'); await load() } catch (e) { ElMessage.error(e.message) } finally { saving.value = false } }
    async function remove(row) { try { await ElMessageBox.confirm(`确定删除骑手“${row.name}”吗？`, '删除骑手', { type: 'warning' }); await riderApi.remove(row.id); ElMessage.success('骑手已删除'); await load() } catch (e) { if (e !== 'cancel' && e !== 'close') ElMessage.error(e.message || '删除失败') } }
    const workLabel = value => ({ AVAILABLE: '可接单', BUSY: '配送中', OFFLINE: '离线' }[value] || value)
    const workType = value => ({ AVAILABLE: 'success', BUSY: 'warning', OFFLINE: 'info' }[value] || 'info')
    const formatTime = value => value ? dayjs(value).format('YYYY-MM-DD HH:mm') : '尚未登录'
    onMounted(load)
    return { dialogVisible, form, formRef, formatTime, loading, openDialog, remove, riders, rules, save, saving, workLabel, workType }
  }
}
