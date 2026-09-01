import { defineStore } from 'pinia'
import { authApi } from '@/api/auth'

const TOKEN_KEY = 'medicine_user_token'

export const useSessionStore = defineStore('session', {
  state: () => ({
    token: localStorage.getItem(TOKEN_KEY) || '',
    user: null,
    loginDialogVisible: false,
    pendingAction: ''
  }),
  getters: {
    isLoggedIn: state => Boolean(state.token && state.user)
  },
  actions: {
    requireLogin(action = '') {
      this.pendingAction = action
      this.loginDialogVisible = true
    },
    setSession(data) {
      this.token = data.token
      this.user = data.user
      localStorage.setItem(TOKEN_KEY, data.token)
    },
    clearSession() {
      this.token = ''
      this.user = null
      localStorage.removeItem(TOKEN_KEY)
    },
    async restore() {
      if (!this.token) return
      try {
        const response = await authApi.me()
        this.user = response.data
      } catch {
        this.clearSession()
      }
    }
  }
})
