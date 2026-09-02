import axios from 'axios'

const http = axios.create({
  baseURL: '/api',
  timeout: 15000
})

const TOKEN_KEY = 'medicine_admin_token'

http.interceptors.request.use(config => {
  const token = localStorage.getItem(TOKEN_KEY)
  if (token) config.headers.Authorization = `Bearer ${token}`
  return config
})

http.interceptors.response.use(
  response => {
    const result = response.data
    if (result && typeof result.code !== 'undefined' && result.code !== 1) {
      const requestError = new Error(result.message || '请求失败')
      requestError.errorCode = result.errorCode
      return Promise.reject(requestError)
    }
    return result
  },
  error => {
    const requestError = new Error(error.response?.data?.message || error.message || '网络请求失败')
    requestError.status = error.response?.status
    requestError.errorCode = error.response?.data?.errorCode
    if (requestError.status === 401) {
      localStorage.removeItem(TOKEN_KEY)
      window.dispatchEvent(new CustomEvent('admin-auth-expired'))
    }
    return Promise.reject(requestError)
  }
)

export default http
