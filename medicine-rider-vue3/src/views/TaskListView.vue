<template>
  <section class="app-width task-page">
    <header class="task-heading">
      <div><span>今日配送</span><h1>配送任务</h1><p>按时取药并核对收货信息，配送过程中注意药品安全。</p></div>
      <div class="today-summary"><strong>{{ activeCount }}</strong><small>进行中任务</small></div>
    </header>

    <div class="status-tabs">
      <button v-for="tab in tabs" :key="tab.value" type="button" :class="{ active: status === tab.value }" @click="status = tab.value">
        {{ tab.label }}<span>{{ countFor(tab.value) }}</span>
      </button>
    </div>

    <div v-loading="loading" class="task-content">
      <article v-for="order in filteredOrders" :key="order.id" class="task-card">
        <header><div><span class="status-mark" :class="order.status">{{ statusText(order.status) }}</span><small>订单 {{ order.orderNo }}</small></div><strong>{{ order.expectedTime }}</strong></header>
        <div class="route-line">
          <div class="route-point store"><i></i><div><small>取货</small><strong>{{ order.storeName }}</strong><p>{{ order.storeAddress }}</p></div></div>
          <div class="route-point customer"><i></i><div><small>送达</small><strong>{{ order.consignee }} {{ maskPhone(order.phone) }}</strong><p>{{ order.address }}</p></div></div>
        </div>
        <footer>
          <div><strong>{{ order.distance }}</strong><span>预计配送费 ¥{{ money(order.deliveryFee) }}</span></div>
          <el-button type="primary" @click="$router.push(`/orders/${order.id}`)">{{ actionText(order.status) }}</el-button>
        </footer>
      </article>
      <el-empty v-if="!loading && !filteredOrders.length" description="当前没有配送任务" />
    </div>
  </section>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { riderApi } from '@/api/rider'
import { readDemoOrders } from '@/mock/orders'
import { useRiderSessionStore } from '@/stores/session'

const session = useRiderSessionStore()
const loading = ref(false)
const orders = ref([])
const status = ref('ACTIVE')
const tabs = [
  { label: '进行中', value: 'ACTIVE' },
  { label: '待接单', value: 'WAITING_ACCEPT' },
  { label: '待取货', value: 'WAITING_PICKUP' },
  { label: '配送中', value: 'DELIVERING' },
  { label: '已完成', value: 'COMPLETED' }
]
const filteredOrders = computed(() => status.value === 'ACTIVE' ? orders.value.filter(item => item.status !== 'COMPLETED') : orders.value.filter(item => item.status === status.value))
const activeCount = computed(() => orders.value.filter(item => item.status !== 'COMPLETED').length)

onMounted(loadOrders)
async function loadOrders() {
  loading.value = true
  try {
    orders.value = session.demoMode ? readDemoOrders() : (await riderApi.orders()).data || []
  } catch (error) {
    ElMessage.error(error.message)
  } finally {
    loading.value = false
  }
}
function countFor(value) { return value === 'ACTIVE' ? activeCount.value : orders.value.filter(item => item.status === value).length }
function statusText(value) { return ({ WAITING_ACCEPT: '待接单', WAITING_PICKUP: '待取货', DELIVERING: '配送中', COMPLETED: '已完成', EXCEPTION: '异常' })[value] || value }
function actionText(value) { return value === 'WAITING_ACCEPT' ? '处理指派' : value === 'WAITING_PICKUP' ? '去取货' : value === 'DELIVERING' ? '继续配送' : '查看详情' }
function maskPhone(phone = '') { return phone.replace(/(\d{3})\d{4}(\d{4})/, '$1****$2') }
function money(value) { return Number(value || 0).toFixed(2) }
</script>

<style scoped lang="scss">
.task-page { padding: 28px 0 70px; }.task-heading { display: flex; align-items: center; justify-content: space-between; gap: 24px; margin-bottom: 18px; padding: 28px 32px; color: #fff; background: linear-gradient(120deg, #135b48, #1d8a6b); border-radius: 18px; }.task-heading span { font-size: 12px; letter-spacing: 2px; opacity: .8; }.task-heading h1 { margin: 5px 0; font-size: 30px; }.task-heading p { margin: 0; opacity: .78; }.today-summary { display: flex; align-items: center; flex-direction: column; min-width: 130px; padding: 16px; background: rgb(255 255 255 / 13%); border-radius: 14px; }.today-summary strong { font-size: 32px; }.today-summary small { opacity: .78; }.status-tabs { display: flex; gap: 8px; margin-bottom: 14px; padding: 7px; background: #fff; border: 1px solid #e1e9e6; border-radius: 13px; }.status-tabs button { min-height: 40px; padding: 0 18px; color: #63736d; background: transparent; border: 0; border-radius: 9px; cursor: pointer; }.status-tabs button.active { color: #12634d; font-weight: 700; background: #e6f4ef; }.status-tabs span { margin-left: 6px; padding: 2px 6px; font-size: 10px; background: rgb(0 0 0 / 5%); border-radius: 9px; }.task-content { display: grid; grid-template-columns: repeat(2, minmax(0, 1fr)); gap: 14px; }.task-card { padding: 20px; background: #fff; border: 1px solid #e1e9e6; border-radius: 14px; }.task-card > header, .task-card > footer, .task-card > header > div { display: flex; align-items: center; justify-content: space-between; gap: 10px; }.task-card > header small { color: #8b9793; }.task-card > header > strong { color: #cf5b40; font-size: 13px; }.status-mark { padding: 5px 8px; color: #a36818; font-size: 11px; font-weight: 700; background: #fff2d9; border-radius: 6px; }.status-mark.DELIVERING { color: #176e55; background: #e1f5ed; }.status-mark.COMPLETED { color: #7c8984; background: #eff2f1; }.route-line { margin: 19px 0; }.route-point { position: relative; display: grid; grid-template-columns: 18px 1fr; gap: 9px; padding-bottom: 17px; }.route-point:first-child::after { position: absolute; top: 15px; bottom: 0; left: 6px; width: 1px; content: ''; border-left: 1px dashed #a9bbb4; }.route-point i { position: relative; z-index: 1; width: 13px; height: 13px; margin-top: 4px; background: #ee944d; border: 3px solid #fff3e9; border-radius: 50%; }.route-point.customer i { background: #1c9873; border-color: #e3f5ee; }.route-point small { display: block; margin-bottom: 3px; color: #8a9792; }.route-point strong { color: #30473f; }.route-point p { margin: 4px 0 0; color: #74837e; font-size: 12px; line-height: 1.5; }.task-card > footer { padding-top: 15px; border-top: 1px solid #edf1ef; }.task-card > footer > div { display: flex; flex-direction: column; gap: 4px; }.task-card > footer span { color: #84918c; font-size: 11px; }
@media (max-width: 760px) { .task-page { padding: 12px 0 24px; }.task-heading { margin-bottom: 10px; padding: 18px 16px; border-radius: 14px; }.task-heading h1 { font-size: 23px; }.task-heading p { display: none; }.today-summary { min-width: 88px; padding: 10px; }.today-summary strong { font-size: 25px; }.status-tabs { display: flex; gap: 3px; margin-right: -12px; margin-left: -12px; padding: 6px 8px; overflow-x: auto; border-right: 0; border-left: 0; border-radius: 0; }.status-tabs button { flex: 0 0 76px; min-width: 0; padding: 0 3px; font-size: 12px; white-space: nowrap; }.status-tabs span { margin-left: 2px; padding: 1px 4px; }.task-content { grid-template-columns: 1fr; gap: 10px; }.task-card { padding: 15px; }.task-card > header { align-items: flex-start; }.task-card > header > div { align-items: flex-start; flex-direction: column; gap: 5px; }.route-line { margin: 16px 0; }.task-card > footer .el-button { min-height: 40px; } }
</style>
