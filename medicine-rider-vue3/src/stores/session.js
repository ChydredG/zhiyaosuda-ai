import { defineStore } from 'pinia'

const TOKEN_KEY = 'medicine_rider_token'
const RIDER_KEY = 'medicine_rider_profile'

export const useRiderSessionStore = defineStore('rider-session', {
  state: () => ({
    token: localStorage.getItem(TOKEN_KEY) || '',
    rider: JSON.parse(localStorage.getItem(RIDER_KEY) || 'null'),
    demoMode: process.env.VUE_APP_RIDER_DEMO === 'true'
  }),
  getters: {
    isLoggedIn: state => Boolean(state.token)
  },
  actions: {
    setSession(data) {
      this.token = data.token
      this.rider = data.rider
      localStorage.setItem(TOKEN_KEY, data.token)
      localStorage.setItem(RIDER_KEY, JSON.stringify(data.rider))
    },
    updateRider(rider) {
      this.rider = rider
      localStorage.setItem(RIDER_KEY, JSON.stringify(rider))
    },
    clear() {
      this.token = ''
      this.rider = null
      localStorage.removeItem(TOKEN_KEY)
      localStorage.removeItem(RIDER_KEY)
    }
  }
})
