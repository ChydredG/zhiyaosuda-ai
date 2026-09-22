import { onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { useCartStore } from '@/stores/cart'
import { useSessionStore } from '@/stores/session'
import { addressApi } from '@/api/address'
import { orderApi } from '@/api/order'

export default {
  name: 'CartView',
  setup() {
    const router = useRouter()
    const session = useSessionStore()
    const cart = useCartStore()
    const loading = ref(false)
    const clearing = ref(false)
    const busyId = ref(null)
    const checkoutVisible = ref(false)
    const checkoutLoading = ref(false)
    const submitting = ref(false)
    const addresses = ref([])
    const preview = ref(null)
    const checkoutForm = reactive({ addressId: null, remark: '', idempotencyKey: '' })

    onMounted(loadCart)

    async function loadCart() {
      if (!session.token) {
        session.requireLogin('/cart')
        router.replace('/')
        return
      }
      loading.value = true
      try {
        await cart.load()
      } catch (error) {
        ElMessage.error(error.message || '购物车加载失败')
      } finally {
        loading.value = false
      }
    }

    async function updateQuantity(item, quantity) {
      if (!quantity || quantity === item.quantity) return
      await withItemBusy(item.id, () => cart.updateQuantity(item.id, quantity), '购买数量修改失败')
    }

    async function updateSelected(item, selected) {
      await withItemBusy(item.id, () => cart.updateSelected(item.id, selected), '选中状态修改失败')
    }

    async function removeItem(item) {
      try {
        await ElMessageBox.confirm(`确定从购物车删除“${item.drugName}”吗？`, '删除商品', { type: 'warning' })
      } catch {
        return
      }
      await withItemBusy(item.id, () => cart.remove(item.id), '商品删除失败')
    }

    async function clearInvalid() {
      clearing.value = true
      try {
        await cart.clearInvalid()
        ElMessage.success('失效商品已清除')
      } catch (error) {
        ElMessage.error(error.message || '清除失败')
      } finally {
        clearing.value = false
      }
    }

    async function withItemBusy(itemId, action, fallbackMessage) {
      busyId.value = itemId
      try {
        await action()
      } catch (error) {
        ElMessage.error(error.message || fallbackMessage)
        await cart.load().catch(() => {})
      } finally {
        busyId.value = null
      }
    }

    function openDrug(item) {
      if (item.spuId) router.push(`/drugs/${item.spuId}`)
    }

    async function checkout() {
      checkoutVisible.value = true
      checkoutLoading.value = true
      preview.value = null
      checkoutForm.idempotencyKey = createRequestId()
      try {
        const [addressData, previewData] = await Promise.all([addressApi.list(), orderApi.preview()])
        addresses.value = addressData
        preview.value = previewData
        checkoutForm.addressId = addressData.find(item => item.isDefault === 1)?.id || addressData[0]?.id || null
      } catch (error) {
        ElMessage.error(error.message || '结算信息加载失败')
        checkoutVisible.value = false
      } finally {
        checkoutLoading.value = false
      }
    }

    async function submitOrder() {
      if (!checkoutForm.addressId || !preview.value) return
      submitting.value = true
      try {
        const order = await orderApi.submit({ ...checkoutForm })
        checkoutVisible.value = false
        await cart.load()
        ElMessage.success(`订单 ${order.orderNo} 已创建并完成付款`)
        router.push('/orders')
      } catch (error) {
        ElMessage.error(error.message || '订单提交失败')
      } finally {
        submitting.value = false
      }
    }

    function createRequestId() {
      return window.crypto?.randomUUID?.() || `${Date.now()}-${Math.random().toString(16).slice(2)}`
    }

    function maskPhone(phone) {
      return phone?.length === 11 ? `${phone.slice(0, 3)}****${phone.slice(7)}` : phone
    }

    function fullAddress(address) {
      return `${address.provinceName}${address.cityName}${address.districtName}${address.detail}`
    }

    function money(value) {
      return Number(value || 0).toFixed(2)
    }

    return { addresses, busyId, cart, checkout, checkoutForm, checkoutLoading, checkoutVisible,
      clearInvalid, clearing, fullAddress, loading, maskPhone, money, openDrug, preview, removeItem,
      submitOrder, submitting, updateQuantity, updateSelected }
  }
}
