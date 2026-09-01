<template>
  <div class="app-shell">
    <header class="site-header">
      <div class="content-width header-content">
        <router-link to="/" class="brand">
          <span class="brand-mark">药</span>
          <span>智药速达</span>
        </router-link>
        <nav class="nav-links">
          <router-link to="/">首页</router-link>
          <button type="button" @click="openProtectedModule('购物车')">购物车</button>
          <button type="button" @click="openProtectedModule('我的订单')">我的订单</button>
        </nav>
        <el-button
          v-if="!session.isLoggedIn"
          type="primary"
          plain
          round
          @click="session.requireLogin()"
        >
          登录 / 注册
        </el-button>
        <el-dropdown v-else trigger="click" @command="handleUserCommand">
          <button type="button" class="user-menu-button">
            <span class="user-avatar">{{ session.user.nickname?.slice(0, 1) || '用' }}</span>
            <span>{{ session.user.nickname || maskedPhone }}</span>
            <span>⌄</span>
          </button>
          <template #dropdown>
            <el-dropdown-menu>
              <el-dropdown-item command="logout">退出登录</el-dropdown-item>
            </el-dropdown-menu>
          </template>
        </el-dropdown>
      </div>
    </header>
    <main>
      <router-view />
    </main>

    <el-dialog
      v-model="session.loginDialogVisible"
      title="手机号快捷登录"
      width="440px"
      destroy-on-close
      class="login-dialog"
    >
      <div class="login-intro">
        <span class="login-logo">药</span>
        <div>
          <strong>登录智药速达</strong>
          <p>未注册手机号验证成功后将自动创建账号</p>
        </div>
      </div>
      <el-form label-position="top" @submit.prevent>
        <el-form-item label="手机号">
          <el-input
            v-model="loginForm.phone"
            maxlength="11"
            placeholder="请输入 11 位手机号"
            inputmode="numeric"
          />
        </el-form-item>
        <el-form-item label="验证码">
          <div class="code-input-row">
            <el-input
              v-model="loginForm.code"
              maxlength="6"
              placeholder="请输入 6 位验证码"
              inputmode="numeric"
              @keyup.enter="login"
            />
            <el-button :disabled="countdown > 0" :loading="sendingCode" @click="sendCode">
              {{ countdown > 0 ? `${countdown} 秒后重发` : '获取验证码' }}
            </el-button>
          </div>
        </el-form-item>
        <el-button type="primary" class="login-submit" :loading="loggingIn" @click="login">
          登录 / 注册
        </el-button>
      </el-form>
      <p class="login-agreement">登录即表示你已阅读并同意用户服务协议与隐私政策</p>
    </el-dialog>
  </div>
</template>

<script setup>
import { computed, onBeforeUnmount, onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { authApi } from '@/api/auth'
import { useSessionStore } from '@/stores/session'

const session = useSessionStore()
const sendingCode = ref(false)
const loggingIn = ref(false)
const countdown = ref(0)
const loginForm = reactive({ phone: '', code: '' })
let countdownTimer = null

const maskedPhone = computed(() => {
  const phone = session.user?.phone || ''
  return phone.length === 11 ? `${phone.slice(0, 3)}****${phone.slice(7)}` : phone
})

onMounted(() => session.restore())
onBeforeUnmount(stopCountdown)

function openProtectedModule(moduleName) {
  if (!session.isLoggedIn) {
    session.requireLogin(moduleName)
    return
  }
  ElMessage.info(`${moduleName}页面将在下一阶段接入`)
}

async function sendCode() {
  if (!/^1[3-9]\d{9}$/.test(loginForm.phone)) {
    ElMessage.error('请输入正确的 11 位手机号')
    return
  }
  sendingCode.value = true
  try {
    const response = await authApi.sendSmsCode(loginForm.phone)
    startCountdown(response.data.resendAfter || 60)
    if (response.data.debugCode) {
      loginForm.code = response.data.debugCode
      ElMessage.success(`本地开发验证码：${response.data.debugCode}`)
    } else {
      ElMessage.success('验证码已发送')
    }
  } catch (error) {
    ElMessage.error(error.message)
  } finally {
    sendingCode.value = false
  }
}

async function login() {
  if (!/^1[3-9]\d{9}$/.test(loginForm.phone)) {
    ElMessage.error('请输入正确的 11 位手机号')
    return
  }
  if (!/^\d{6}$/.test(loginForm.code)) {
    ElMessage.error('请输入 6 位验证码')
    return
  }
  loggingIn.value = true
  try {
    const response = await authApi.loginBySms(loginForm.phone, loginForm.code)
    session.setSession(response.data)
    session.loginDialogVisible = false
    loginForm.code = ''
    stopCountdown()
    ElMessage.success('登录成功')
  } catch (error) {
    ElMessage.error(error.message)
  } finally {
    loggingIn.value = false
  }
}

async function handleUserCommand(command) {
  if (command !== 'logout') return
  try {
    await authApi.logout()
  } catch {
    // Token 即使已经失效，本地登录状态也应清理。
  }
  session.clearSession()
  ElMessage.success('已退出登录')
}

function startCountdown(seconds) {
  stopCountdown()
  countdown.value = seconds
  countdownTimer = window.setInterval(() => {
    countdown.value -= 1
    if (countdown.value <= 0) stopCountdown()
  }, 1000)
}

function stopCountdown() {
  if (countdownTimer) window.clearInterval(countdownTimer)
  countdownTimer = null
  countdown.value = 0
}
</script>
