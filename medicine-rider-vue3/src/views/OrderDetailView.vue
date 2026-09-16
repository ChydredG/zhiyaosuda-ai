<template>
  <section v-loading="loading" class="app-width detail-page">
    <button type="button" class="back-button" @click="$router.back()">‹ 返回任务</button>
    <template v-if="order">
      <header class="detail-heading">
        <div><span>{{ statusText(order.status) }}</span><h1>{{ headingText }}</h1><p>订单号 {{ order.orderNo }}</p></div>
        <strong>{{ order.expectedTime }}</strong>
      </header>

      <div class="detail-layout">
        <main>
          <section class="info-card route-card">
            <h2>配送路线</h2>
            <article><i class="store"></i><div><small>取货门店</small><strong>{{ order.storeName }}</strong><p>{{ order.storeAddress }}</p></div><button type="button" @click="openMap(order.storeAddress)">导航</button></article>
            <article><i></i><div><small>收货地址</small><strong>{{ order.consignee }} · {{ maskPhone(order.phone) }}</strong><p>{{ order.address }}</p></div><button type="button" @click="openMap(order.address)">导航</button></article>
          </section>
          <section class="info-card"><h2>药品信息</h2><div v-for="item in order.items" :key="item.name" class="drug-row"><div><strong>{{ item.name }}</strong><span>{{ item.specification }}</span></div><b>×{{ item.quantity }}</b></div></section>
          <section v-if="order.remark" class="info-card remark-card"><h2>配送备注</h2><p>{{ order.remark }}</p></section>
        </main>

        <aside class="action-card">
          <h2>本单操作</h2>
          <div class="order-fact"><span>配送距离</span><strong>{{ order.distance }}</strong></div>
          <div class="order-fact"><span>预计配送费</span><strong>¥{{ money(order.deliveryFee) }}</strong></div>
          <el-button v-if="order.status === 'WAITING_PICKUP'" type="primary" size="large" :loading="updating" @click="advance('pickup')">确认已取货</el-button>
          <el-button v-else-if="order.status === 'DELIVERING'" type="primary" size="large" :loading="updating" @click="advance('complete')">确认已送达</el-button>
          <el-button plain size="large" @click="callCustomer">联系收货人</el-button>
          <el-button v-if="order.status !== 'COMPLETED'" plain type="warning" @click="reportException">上报异常</el-button>
          <p>操作前请核对订单、药品数量及收货人信息。</p>
        </aside>
      </div>
    </template>
    <el-empty v-else-if="!loading" description="配送任务不存在" />
  </section>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { useRoute } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { riderApi } from '@/api/rider'
import { readDemoOrders, saveDemoOrders } from '@/mock/orders'
import { useRiderSessionStore } from '@/stores/session'

const route = useRoute()
const session = useRiderSessionStore()
const order = ref(null)
const loading = ref(false)
const updating = ref(false)
const headingText = computed(() => order.value?.status === 'WAITING_PICKUP' ? '请前往门店取药' : order.value?.status === 'DELIVERING' ? '请尽快送达用户' : '配送任务已完成')

onMounted(load)
async function load() {
  loading.value = true
  try {
    order.value = session.demoMode ? readDemoOrders().find(item => String(item.id) === String(route.params.id)) : (await riderApi.orderDetail(route.params.id)).data
  } catch (error) { ElMessage.error(error.message) } finally { loading.value = false }
}
async function advance(action) {
  const nextStatus = action === 'pickup' ? 'DELIVERING' : 'COMPLETED'
  try { await ElMessageBox.confirm(action === 'pickup' ? '确认药品已经核对并取货？' : '确认已经将药品交给收货人？', '确认操作') } catch { return }
  updating.value = true
  try {
    if (session.demoMode) {
      const orders = readDemoOrders().map(item => item.id === order.value.id ? { ...item, status: nextStatus } : item)
      saveDemoOrders(orders)
      order.value.status = nextStatus
    } else {
      order.value = (await riderApi.updateOrder(order.value.id, action)).data
    }
    ElMessage.success(action === 'pickup' ? '已开始配送' : '订单已送达')
  } catch (error) { ElMessage.error(error.message) } finally { updating.value = false }
}
function reportException() { ElMessageBox.prompt('请描述无法正常配送的原因', '上报配送异常', { inputType: 'textarea' }).then(({ value }) => session.demoMode ? ElMessage.success('异常已记录') : riderApi.updateOrder(order.value.id, 'exception', { reason: value }).then(() => ElMessage.success('异常已上报'))).catch(() => {}) }
function callCustomer() { window.location.href = `tel:${order.value.phone}` }
function openMap(address) { window.open(`https://uri.amap.com/search?keyword=${encodeURIComponent(address)}`, '_blank', 'noopener') }
function statusText(value) { return ({ WAITING_PICKUP: '待取货', DELIVERING: '配送中', COMPLETED: '已完成' })[value] || value }
function maskPhone(phone = '') { return phone.replace(/(\d{3})\d{4}(\d{4})/, '$1****$2') }
function money(value) { return Number(value || 0).toFixed(2) }
</script>

<style scoped lang="scss">
.detail-page { padding: 22px 0 70px; }.back-button { min-height: 38px; padding: 0; color: #60726b; background: transparent; border: 0; cursor: pointer; }.detail-heading { display: flex; align-items: center; justify-content: space-between; margin: 8px 0 16px; padding: 25px 28px; color: #fff; background: linear-gradient(120deg, #155e4b, #209273); border-radius: 16px; }.detail-heading span { font-size: 12px; opacity: .8; }.detail-heading h1 { margin: 5px 0; font-size: 27px; }.detail-heading p { margin: 0; font-size: 12px; opacity: .75; }.detail-heading > strong { padding: 10px 13px; background: rgb(255 255 255 / 13%); border-radius: 9px; }.detail-layout { display: grid; grid-template-columns: minmax(0, 1fr) 280px; gap: 16px; align-items: start; }.detail-layout main { display: grid; gap: 12px; }.info-card, .action-card { padding: 21px; background: #fff; border: 1px solid #e1e9e6; border-radius: 14px; }.info-card h2, .action-card h2 { margin: 0 0 16px; font-size: 18px; }.route-card article { display: grid; align-items: center; grid-template-columns: 18px 1fr 54px; gap: 10px; padding: 10px 0; }.route-card i { width: 13px; height: 13px; background: #1c9873; border: 3px solid #e2f4ed; border-radius: 50%; }.route-card i.store { background: #ef9048; border-color: #fff0e3; }.route-card small, .route-card strong, .route-card p { display: block; }.route-card small { color: #899690; }.route-card p { margin: 4px 0 0; color: #697a73; font-size: 12px; }.route-card button { min-height: 38px; color: #176e55; background: #e7f5f0; border: 0; border-radius: 8px; cursor: pointer; }.drug-row, .drug-row > div, .order-fact { display: flex; }.drug-row, .order-fact { align-items: center; justify-content: space-between; padding: 11px 0; border-top: 1px solid #edf1ef; }.drug-row > div { flex-direction: column; gap: 5px; }.drug-row span, .order-fact span { color: #7d8b86; font-size: 12px; }.remark-card p { margin: 0; color: #985e35; line-height: 1.7; }.action-card { position: sticky; top: 80px; display: flex; flex-direction: column; gap: 10px; }.action-card h2 { margin-bottom: 4px; }.action-card .el-button { width: 100%; min-height: 42px; margin: 0; }.action-card p { margin: 4px 0 0; color: #8c9994; font-size: 11px; line-height: 1.6; }
@media (max-width: 760px) { .detail-page { padding: 6px 0 24px; }.detail-heading { align-items: flex-start; margin-top: 2px; padding: 18px 16px; border-radius: 14px; }.detail-heading h1 { font-size: 22px; }.detail-heading > strong { font-size: 12px; }.detail-layout { grid-template-columns: 1fr; gap: 10px; }.info-card, .action-card { padding: 16px; }.action-card { position: static; }.route-card article { grid-template-columns: 18px 1fr 50px; }.action-card .el-button { min-height: 46px; } }
</style>
