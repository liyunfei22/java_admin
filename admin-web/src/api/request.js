import axios from 'axios'
import { ElMessage } from 'element-plus'
import { useUserStore } from '@/stores/user'
import router from '@/router'

/**
 * axios 统一封装（前端基础设施第一课）：
 * 1) baseURL=/api（vite dev 代理 → 后端；生产由 nginx 反代，前端零改动）
 * 2) 请求拦截：Authorization: Bearer {accessToken}
 * 3) 响应拦截：
 *    - 业务码 code===200 → 直接返回 data（页面拿数据零样板）
 *    - code===401 → 单飞刷新 token 后重放原请求；刷新失败 → 清会话跳登录
 *    - HTTP 401/403 → 同上或提示
 *    - 其他业务码 → ElMessage 提示 + reject
 */
const request = axios.create({ baseURL: '/api', timeout: 15000 })

request.interceptors.request.use((config) => {
  const store = useUserStore()
  if (store.accessToken) {
    config.headers.Authorization = `Bearer ${store.accessToken}`
  }
  return config
})

// 401 单飞刷新：同一时刻多个请求 401，只发一次 refresh，其余排队等结果
let refreshing = null

request.interceptors.response.use(
  async (response) => {
    const data = response.data
    // 二进制流（验证码图片走字符串 base64，无此场景；预留）
    if (response.config.responseType === 'blob') return response
    if (data.code === 200) return data.data
    if (data.code === 401) return handleUnauthorized(response.config, data)
    if (data.code === 403) {
      ElMessage.warning(data.msg || '没有操作权限')
      return Promise.reject(data)
    }
    ElMessage.error(data.msg || '操作失败')
    return Promise.reject(data)
  },
  async (error) => {
    const status = error.response?.status
    if (status === 401) return handleUnauthorized(error.config, error.response.data)
    if (status === 403) {
      ElMessage.warning('没有操作权限')
      return Promise.reject(error)
    }
    ElMessage.error(error.message || '网络异常')
    return Promise.reject(error)
  }
)

async function handleUnauthorized(config, data) {
  const store = useUserStore()
  // 登录/刷新接口自身的 401 不递归
  if (config.url.includes('/auth/login') || config.url.includes('/auth/refresh')) {
    store.reset()
    router.push('/login')
    return Promise.reject(data)
  }
  if (!store.refreshToken) {
    store.reset()
    router.push('/login')
    return Promise.reject(data)
  }
  if (!refreshing) {
    refreshing = store.refresh()
      .then((newToken) => newToken)
      .catch(() => {
        store.reset()
        router.push('/login')
        return null
      })
      .finally(() => { refreshing = null })
  }
  const newToken = await refreshing
  if (!newToken) return Promise.reject(data)
  config.headers.Authorization = `Bearer ${newToken}`
  return request(config) // 重放原请求
}

export default request