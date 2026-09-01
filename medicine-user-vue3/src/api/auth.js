import http from './http'

export const authApi = {
  sendSmsCode(phone) {
    return http.post('/user/auth/sms-code', { phone })
  },
  loginBySms(phone, code) {
    return http.post('/user/auth/sms-login', { phone, code })
  },
  me() {
    return http.get('/user/auth/me')
  },
  logout() {
    return http.post('/user/auth/logout')
  }
}
