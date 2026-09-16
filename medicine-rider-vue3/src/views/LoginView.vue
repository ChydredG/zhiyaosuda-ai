<template>
  <main class="login-page">
    <section class="login-card">
      <div class="login-brand"><span>骑</span><div><h1>智药配送</h1><p>骑手工作台</p></div></div>
      <h2>骑手登录</h2>
      <p class="login-tip">使用管理员为你登记的手机号登录。</p>
      <el-form label-position="top" @submit.prevent>
        <el-form-item label="手机号"><el-input v-model="phone" maxlength="11" inputmode="numeric" placeholder="请输入手机号" /></el-form-item>
        <el-form-item label="验证码"><div class="code-row"><el-input v-model="code" maxlength="6" inputmode="numeric" placeholder="6 位验证码" /><el-button @click="sendCode">获取验证码</el-button></div></el-form-item>
        <el-button type="primary" size="large" class="login-button" :loading="loading" @click="login">登录</el-button>
      </el-form>
      <p v-if="session.demoMode" class="demo-tip">开发演示模式：输入任意正确格式的手机号和 6 位验证码即可进入。</p>
    </section>
  </main>
</template>

<script setup>
import { ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { riderApi } from '@/api/rider'
import { useRiderSessionStore } from '@/stores/session'

const phone = ref('13800138000')
const code = ref('123456')
const loading = ref(false)
const route = useRoute()
const router = useRouter()
const session = useRiderSessionStore()

async function sendCode() {
  if (!/^1[3-9]\d{9}$/.test(phone.value)) return ElMessage.warning('请输入正确手机号')
  if (session.demoMode) return ElMessage.success('演示验证码为 123456')
  try {
    const response = await riderApi.sendSmsCode(phone.value)
    if (response.data?.debugCode) code.value = response.data.debugCode
    ElMessage.success('验证码已发送')
  } catch (error) {
    ElMessage.error(error.message)
  }
}

async function login() {
  if (!/^1[3-9]\d{9}$/.test(phone.value) || !/^\d{6}$/.test(code.value)) return ElMessage.warning('请填写正确的手机号和验证码')
  loading.value = true
  try {
    const data = session.demoMode
      ? { token: 'rider-demo-token', rider: { id: 1, name: '张师傅', phone: phone.value, status: 'AVAILABLE' } }
      : (await riderApi.login({ phone: phone.value, code: code.value })).data
    session.setSession(data)
    await router.replace(String(route.query.redirect || '/'))
  } catch (error) {
    ElMessage.error(error.message)
  } finally {
    loading.value = false
  }
}
</script>

<style scoped lang="scss">
.login-page { display: grid; min-height: 100dvh; padding: 24px; place-items: center; background: radial-gradient(circle at top left, #dff4ec, transparent 42%), #f5f8f7; }
.login-card { width: min(430px, 100%); padding: 34px; background: #fff; border: 1px solid #dfe9e5; border-radius: 20px; box-shadow: 0 24px 70px rgb(24 79 61 / 13%); }
.login-brand { display: flex; align-items: center; gap: 12px; margin-bottom: 34px; color: #166b54; }
.login-brand > span { display: grid; width: 48px; height: 48px; color: #fff; font-size: 21px; font-weight: 800; place-items: center; background: linear-gradient(145deg, #20a77c, #125b48); border-radius: 14px; }
.login-brand h1, .login-brand p { margin: 0; }.login-brand h1 { font-size: 22px; }.login-brand p, .login-tip { color: #7a8984; font-size: 13px; }
.login-card h2 { margin: 0 0 5px; }.login-tip { margin: 0 0 22px; }.code-row { display: grid; width: 100%; grid-template-columns: 1fr 116px; gap: 8px; }.login-button { width: 100%; }.demo-tip { margin: 18px 0 0; color: #9a7438; font-size: 11px; line-height: 1.6; text-align: center; }
@media (max-width: 520px) { .login-page { align-items: start; padding: 0; background: #fff; }.login-card { padding: max(36px, env(safe-area-inset-top)) 22px 24px; border: 0; border-radius: 0; box-shadow: none; }.login-brand { margin-bottom: 46px; } }
</style>
