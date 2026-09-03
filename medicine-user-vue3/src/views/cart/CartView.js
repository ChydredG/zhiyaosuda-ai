import { onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { useCartStore } from '@/stores/cart'
import { useSessionStore } from '@/stores/session'

export default {
  name: 'CartView',
  setup() {
    const router = useRouter()
    const session = useSessionStore()
    const cart = useCartStore()
    const loading = ref(false)
    const clearing = ref(false)
    const busyId = ref(null)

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

    function checkout() {
      ElMessage.info('订单确认将在下一阶段接入')
    }

    function money(value) {
      return Number(value || 0).toFixed(2)
    }

    return { busyId, cart, checkout, clearInvalid, clearing, loading, money, openDrug, removeItem, updateQuantity, updateSelected }
  }
}
