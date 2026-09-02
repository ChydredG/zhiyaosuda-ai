import { onBeforeUnmount, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { authApi } from '@/api/auth'
import { useSessionStore } from '@/stores/session'

export default {
  name: 'AdminApp',
  setup() {
    const route = useRoute()
    const router = useRouter()
    const session = useSessionStore()

    onMounted(async () => {
      window.addEventListener('admin-auth-expired', handleAuthExpired)
      if (session.token && !session.admin) {
        const restored = await session.restore()
        if (!restored && route.name !== 'login') {
          await router.replace({ name: 'login', query: { redirect: route.fullPath } })
        }
      }
    })

    onBeforeUnmount(() => {
      window.removeEventListener('admin-auth-expired', handleAuthExpired)
    })

    async function handleCommand(command) {
      if (command !== 'logout') return
      try {
        await authApi.logout()
      } catch {
        // 即使服务端会话已经失效，也应清除本地登录状态。
      }
      session.clearSession()
      await router.replace({ name: 'login' })
      ElMessage.success('已退出管理端')
    }

    function handleAuthExpired() {
      session.clearSession()
      if (route.name !== 'login') {
        router.replace({ name: 'login', query: { redirect: route.fullPath } })
      }
    }

    return { handleCommand, session }
  }
}
