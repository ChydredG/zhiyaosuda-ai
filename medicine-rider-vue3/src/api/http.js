import axios from 'axios'

const http = axios.create({ baseURL: '/api/rider', timeout: 15000 })

http.interceptors.request.use(config => {
  const token = localStorage.getItem('medicine_rider_token')
  if (token) config.headers.Authorization = `Bearer ${token}`
  return config
})

http.interceptors.response.use(
  response => {
    const result = response.data
    if (result && typeof result.code !== 'undefined' && result.code !== 1) {
      return Promise.reject(new Error(result.message || '请求失败'))
    }
    return result
  },
  error => Promise.reject(new Error(error.response?.data?.message || error.message || '网络请求失败'))
)

export default http
