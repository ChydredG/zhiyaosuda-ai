import http from './http'

export const dashboardApi = {
  overview() {
    return http.get('/admin/dashboard/overview').then(result => result.data)
  }
}
