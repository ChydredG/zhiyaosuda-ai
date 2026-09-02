import { reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { useSessionStore } from '@/stores/session'

export default {
  name: 'LoginView',
  setup() {
    const route = useRoute()
    const router = useRouter()
    const session = useSessionStore()
    const loginFormRef = ref()
    const submitting = ref(false)
    const loginForm = reactive({ username: '', password: '' })
    const loginRules = {
      username: [{ required: true, message: '请输入管理员账户', trigger: 'blur' }],
      password: [{ required: true, message: '请输入密码', trigger: 'blur' }]
    }

    async function submitLogin() {
      if (submitting.value) return
      try {
        await loginFormRef.value.validate()
      } catch {
        return
      }

      submitting.value = true
      try {
        await session.login(loginForm)
        ElMessage.success('登录成功')
        const redirect = typeof route.query.redirect === 'string' && route.query.redirect.startsWith('/')
          && !route.query.redirect.startsWith('//')
          ? route.query.redirect
          : '/'
        await router.replace(redirect)
      } catch (error) {
        ElMessage.error(error.message || '登录失败，请稍后重试')
      } finally {
        submitting.value = false
      }
    }

    return { loginForm, loginFormRef, loginRules, submitLogin, submitting }
  }
}
