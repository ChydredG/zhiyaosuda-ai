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
    const checkoutForm = reactive({ addressId: null, userRemark: '', idempotencyKey: '' })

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
      // 每次打开结算框都重新读取地址和订单预览，避免使用过期价格或库存。
      checkoutVisible.value = true
      checkoutLoading.value = true
      addresses.value = []
      preview.value = null
      checkoutForm.addressId = null
      checkoutForm.userRemark = ''
      checkoutForm.idempotencyKey = createIdempotencyKey()
      try {
        const [addressList, orderPreview] = await Promise.all([addressApi.list(), orderApi.preview()])
        addresses.value = addressList || []
        preview.value = orderPreview
        const defaultAddress = addresses.value.find(item => item.isDefault === 1) || addresses.value[0]
        checkoutForm.addressId = defaultAddress?.id || null
      } catch (error) {
        checkoutVisible.value = false
        ElMessage.error(error.message || '订单预览失败')
      } finally {
        checkoutLoading.value = false
      }
    }

    async function confirmOrder() {
      if (!checkoutForm.addressId) {
        ElMessage.warning('请先选择或新增收货地址')
        return
      }
      submitting.value = true
      try {
        // 创建接口成功即代表模拟付款成功，不需要再跳转第三方收银台。
        await orderApi.create({ ...checkoutForm })
        checkoutVisible.value = false
        await cart.load()
        ElMessage.success('订单已提交，模拟付款成功')
        await router.push('/orders')
      } catch (error) {
        ElMessage.error(error.message || '订单提交失败')
      } finally {
        submitting.value = false
      }
    }

    function createIdempotencyKey() {
      // 同一次提交失败重试时 checkoutForm 会继续保留这个值，后端据此返回原订单。
      if (window.crypto?.randomUUID) return window.crypto.randomUUID()
      return `order-${Date.now()}-${Math.random().toString(16).slice(2)}`
    }

    function money(value) {
      return Number(value || 0).toFixed(2)
    }

    return {
      addresses, busyId, cart, checkout, checkoutForm, checkoutLoading, checkoutVisible, clearInvalid,
      clearing, confirmOrder, loading, money, openDrug, preview, removeItem, submitting, updateQuantity, updateSelected
    }
  }
}
