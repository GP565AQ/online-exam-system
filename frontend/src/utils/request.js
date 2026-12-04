import axios from 'axios'
import { ElMessage } from 'element-plus'
import router from '../router'

const request = axios.create({
  baseURL: '/api',
  timeout: 30000
})

request.interceptors.request.use(config => {
  const token = localStorage.getItem('token')
  if (token) config.headers.Authorization = `Bearer ${token}`
  return config
})

request.interceptors.response.use(
  response => {
    const res = response.data
    if (res.code === 200) return res.data
    ElMessage.error(res.message || '请求失败')
    if (res.code === 401) {
      localStorage.clear()
      router.push('/login')
    }
    return Promise.reject(new Error(res.message))
  },
  error => {
    if (error.response?.status === 403) {
      ElMessage.error('无权限访问该资源')
    } else {
      ElMessage.error(error.message || '网络错误')
    }
    return Promise.reject(error)
  }
)

export default request
