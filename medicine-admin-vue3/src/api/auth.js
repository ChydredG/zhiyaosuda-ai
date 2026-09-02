import http from './http'

export const authApi = {
  login(payload) {
    return http.post('/admin/auth/login', payload)
  },
  me() {
    return http.get('/admin/auth/me')
  },
  logout() {
    return http.post('/admin/auth/logout')
  }
}
