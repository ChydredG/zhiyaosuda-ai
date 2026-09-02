import axios from 'axios'

const http = axios.create({
  baseURL: '/api',
  timeout: 15000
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
    const requestError = new Error(error.response?.data?.message || error.message || '请求失败')
    requestError.status = error.response?.status
    requestError.errorCode = error.response?.data?.errorCode
    return Promise.reject(requestError)
  }
)

http.interceptors.request.use(config => {
  const token = localStorage.getItem('medicine_user_token')
  if (token) config.headers.Authorization = `Bearer ${token}`
  return config
})

export default http
