import axios from 'axios'
import { ElMessage } from 'element-plus'
import { useUserStore } from '@/stores/user'
import router from '@/router'
import NProgress from 'nprogress'
import 'nprogress/nprogress.css'

// 配置 NProgress
NProgress.configure({ showSpinner: false })

// 创建 axios 实例
const request = axios.create({
  baseURL: '/api',
  timeout: 15000,
  headers: { 'Content-Type': 'application/json' },
})

// ---------------------- 请求拦截器 ----------------------
request.interceptors.request.use(
  (config) => {
    NProgress.start()
    // 从 store 获取 token，附加到请求头
    const userStore = useUserStore()
    if (userStore.token) {
      config.headers['Authorization'] = `Bearer ${userStore.token}`
    }
    return config
  },
  (error) => {
    NProgress.done()
    return Promise.reject(error)
  }
)

// ---------------------- 响应拦截器 ----------------------
request.interceptors.response.use(
  (response) => {
    NProgress.done()

    // blob 类型（文件下载）直接返回原始数据，跳过 JSON 解析
    if (response.config.responseType === 'blob') {
      return response.data
    }

    const res = response.data

    // 后端统一返回 Result 结构：{ code, message, data }
    if (res.code === 200) {
      return res.data
    }

    // 401 未认证 → 跳转登录
    if (res.code === 401) {
      const userStore = useUserStore()
      userStore.logout()
      router.push({ name: 'Login' })
      ElMessage.error('登录已过期，请重新登录')
      return Promise.reject(new Error(res.message))
    }

    // 403 无权限
    if (res.code === 403) {
      ElMessage.error('权限不足，无法访问')
      return Promise.reject(new Error(res.message))
    }

    // 其他业务错误
    ElMessage.error(res.message || '操作失败')
    return Promise.reject(new Error(res.message))
  },
  (error) => {
    NProgress.done()
    // 网络错误 / 超时
    if (error.code === 'ECONNABORTED') {
      ElMessage.error('请求超时，请稍后重试')
    } else if (!error.response) {
      ElMessage.error('网络异常，请检查网络连接')
    } else {
      const status = error.response.status
      const msgMap = {
        400: '请求参数错误',
        401: '未登录或登录已过期',
        403: '权限不足',
        404: '请求资源不存在',
        500: '服务器内部错误',
      }
      ElMessage.error(msgMap[status] || `请求失败 (${status})`)
    }
    return Promise.reject(error)
  }
)

export default request
