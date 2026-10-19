<template>
  <section class="app-width profile-page">
    <div class="profile-card"><span class="avatar">{{ session.rider?.name?.slice(0, 1) || '骑' }}</span><div><h1>{{ session.rider?.name || '骑手' }}</h1><p>{{ maskPhone(session.rider?.phone) }} · 已认证骑手</p></div><b>{{ workText }}</b></div>
    <div class="stats"><article><strong>{{ stats.completedToday }}</strong><span>今日完成</span></article><article><strong>{{ stats.activeTaskCount }}</strong><span>进行中任务</span></article><article><strong>{{ stats.exceptionTaskCount }}</strong><span>异常任务</span></article></div>
    <div class="settings"><button type="button" @click="toggleWorkStatus">{{ session.rider?.workStatus === 'OFFLINE' ? '开始接单' : '暂停接单' }}<span>›</span></button></div>
    <el-button class="logout" size="large" @click="logout">退出登录</el-button>
  </section>
</template>

<script setup>
import { computed, onMounted, reactive } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { useRiderSessionStore } from '@/stores/session'
import { riderApi } from '@/api/rider'
const session = useRiderSessionStore()
const router = useRouter()
const stats = reactive({ completedToday: 0, activeTaskCount: 0, exceptionTaskCount: 0 })
function maskPhone(phone = '') { return phone.replace(/(\d{3})\d{4}(\d{4})/, '$1****$2') }
const workText = computed(() => ({ AVAILABLE: '可接单', BUSY: '配送中', OFFLINE: '已离线' })[session.rider?.workStatus] || '未知状态')
async function toggleWorkStatus() {
  const workStatus = session.rider?.workStatus === 'OFFLINE' ? 'AVAILABLE' : 'OFFLINE'
  if (session.demoMode) session.updateRider({ ...session.rider, workStatus })
  else {
    try { session.updateRider((await riderApi.updateWorkStatus(workStatus)).data); ElMessage.success('工作状态已更新') }
    catch (error) { ElMessage.error(error.message || '状态更新失败') }
  }
}
async function logout() {
  if (!session.demoMode) await riderApi.logout().catch(() => {})
  session.clear()
  router.replace('/login')
}
onMounted(async () => {
  if (session.demoMode) return
  try { Object.assign(stats, (await riderApi.stats()).data || {}) }
  catch (error) { ElMessage.error(error.message || '任务统计加载失败') }
})
</script>

<style scoped lang="scss">
.profile-page { padding: 28px 0 70px; }.profile-card { display: flex; align-items: center; gap: 16px; padding: 28px; color: #fff; background: linear-gradient(120deg, #155e4b, #209273); border-radius: 17px; }.avatar { display: grid; width: 62px; height: 62px; font-size: 24px; font-weight: 800; place-items: center; background: rgb(255 255 255 / 18%); border-radius: 50%; }.profile-card div { flex: 1; }.profile-card h1 { margin: 0 0 6px; }.profile-card p { margin: 0; font-size: 13px; opacity: .75; }.profile-card b { padding: 6px 10px; font-size: 12px; background: rgb(255 255 255 / 15%); border-radius: 12px; }.stats { display: grid; margin: 14px 0; grid-template-columns: repeat(3, 1fr); background: #fff; border: 1px solid #e1e9e6; border-radius: 14px; }.stats article { display: flex; align-items: center; flex-direction: column; gap: 5px; padding: 22px; border-right: 1px solid #edf1ef; }.stats article:last-child { border: 0; }.stats strong { color: #176b54; font-size: 21px; }.stats span { color: #81908a; font-size: 12px; }.settings { overflow: hidden; background: #fff; border: 1px solid #e1e9e6; border-radius: 14px; }.settings button { display: flex; align-items: center; justify-content: space-between; width: 100%; min-height: 54px; padding: 0 20px; color: #3b5149; background: #fff; border: 0; border-bottom: 1px solid #edf1ef; cursor: pointer; }.settings button:last-child { border: 0; }.settings span { color: #9aa6a1; font-size: 20px; }.logout { width: 100%; margin-top: 14px; }
@media (max-width: 720px) { .profile-page { padding: 12px 0 24px; }.profile-card { padding: 20px 16px; }.avatar { width: 54px; height: 54px; }.stats article { padding: 18px 5px; }.stats strong { font-size: 18px; } }
</style>
