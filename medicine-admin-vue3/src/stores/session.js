import { defineStore } from 'pinia'
import { authApi } from '@/api/auth'

const TOKEN_KEY = 'medicine_admin_token'

export const useSessionStore = defineStore('adminSession', {
  state: () => ({
    token: localStorage.getItem(TOKEN_KEY) || '',
    admin: null
  }),
  getters: {
    isLoggedIn: state => Boolean(state.token)
  },
  actions: {
    setSession(data) {
      this.token = data.token
      this.admin = data.admin
      localStorage.setItem(TOKEN_KEY, data.token)
    },
    clearSession() {
      this.token = ''
      this.admin = null
      localStorage.removeItem(TOKEN_KEY)
    },
    async login(credentials) {
      const response = await authApi.login(credentials)
      this.setSession(response.data)
    },
    async restore() {
      if (!this.token) return false
      try {
        const response = await authApi.me()
        this.admin = response.data
        return true
      } catch {
        this.clearSession()
        return false
      }
    }
  }
})
