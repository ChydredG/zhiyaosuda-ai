import { defineStore } from 'pinia'

export const useSessionStore = defineStore('adminSession', {
  state: () => ({
    token: '',
    employee: null
  }),
  actions: {
    setSession(token, employee) {
      this.token = token
      this.employee = employee
    },
    clearSession() {
      this.token = ''
      this.employee = null
    }
  }
})
