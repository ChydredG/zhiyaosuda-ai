import axios from 'axios'

const http = axios.create({
  baseURL: '/api',
  timeout: 15000
})

http.interceptors.response.use(
  response => {
    const result = response.data
    if (result && typeof result.code !== 'undefined' && result.code !== 1) {
      return Promise.reject(new Error(result.message || '请求失败'))
    }
    return result
  },
  error => {
    const message = error.response?.data?.message || error.message || '网络请求失败'
    return Promise.reject(new Error(message))
  }
)

export default http
