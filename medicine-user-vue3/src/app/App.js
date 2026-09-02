import { computed, onBeforeUnmount, onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { authApi } from '@/api/auth'
import { useSessionStore } from '@/stores/session'

export default {
  name: 'UserApp',
  setup() {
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

    return {
      countdown,
      handleUserCommand,
      loggingIn,
      login,
      loginForm,
      maskedPhone,
      openProtectedModule,
      sendCode,
      sendingCode,
      session
    }
  }
}
