import { onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { addressApi } from '@/api/address'
import { useSessionStore } from '@/stores/session'

const emptyForm = () => ({
  id: null,
  consignee: '',
  phone: '',
  provinceName: '',
  cityName: '',
  districtName: '',
  detail: '',
  label: '',
  isDefault: 0,
  longitude: null,
  latitude: null
})

export default {
  name: 'AddressView',
  setup() {
    const router = useRouter()
    const session = useSessionStore()
    const addresses = ref([])
    const loading = ref(false)
    const saving = ref(false)
    const busyId = ref(null)
    const dialogVisible = ref(false)
    const formRef = ref()
    const form = reactive(emptyForm())
    const rules = {
      consignee: [{ required: true, message: '请输入收货人', trigger: 'blur' }],
      phone: [{ required: true, pattern: /^1[3-9]\d{9}$/, message: '请输入正确的手机号', trigger: 'blur' }],
      provinceName: [{ required: true, message: '请输入省份', trigger: 'blur' }],
      cityName: [{ required: true, message: '请输入城市', trigger: 'blur' }],
      districtName: [{ required: true, message: '请输入区县', trigger: 'blur' }],
      detail: [{ required: true, message: '请输入详细地址', trigger: 'blur' }]
    }

    onMounted(loadAddresses)

    async function loadAddresses() {
      if (!session.token) {
        session.requireLogin('/addresses')
        router.replace('/')
        return
      }
      loading.value = true
      try {
        addresses.value = await addressApi.list()
      } catch (error) {
        ElMessage.error(error.message || '地址加载失败')
      } finally {
        loading.value = false
      }
    }

    function openDialog(address) {
      Object.assign(form, emptyForm(), address || {})
      dialogVisible.value = true
    }

    async function saveAddress() {
      try {
        await formRef.value.validate()
      } catch {
        return
      }
      saving.value = true
      const payload = { ...form }
      delete payload.id
      try {
        if (form.id) await addressApi.update(form.id, payload)
        else await addressApi.create(payload)
        dialogVisible.value = false
        await loadAddresses()
        ElMessage.success('收货地址已保存')
      } catch (error) {
        ElMessage.error(error.message || '地址保存失败')
      } finally {
        saving.value = false
      }
    }

    async function setDefault(address) {
      busyId.value = address.id
      try {
        await addressApi.setDefault(address.id)
        await loadAddresses()
        ElMessage.success('默认地址已更新')
      } catch (error) {
        ElMessage.error(error.message || '默认地址设置失败')
      } finally {
        busyId.value = null
      }
    }

    async function removeAddress(address) {
      try {
        await ElMessageBox.confirm(`确定删除“${address.consignee}”的收货地址吗？`, '删除地址', { type: 'warning' })
      } catch {
        return
      }
      busyId.value = address.id
      try {
        await addressApi.remove(address.id)
        await loadAddresses()
        ElMessage.success('收货地址已删除')
      } catch (error) {
        ElMessage.error(error.message || '地址删除失败')
      } finally {
        busyId.value = null
      }
    }

    function maskPhone(phone) {
      return phone?.length === 11 ? `${phone.slice(0, 3)}****${phone.slice(7)}` : phone
    }

    return { addresses, busyId, dialogVisible, form, formRef, loading, maskPhone, openDialog, removeAddress, rules, saveAddress, saving, setDefault }
  }
}
