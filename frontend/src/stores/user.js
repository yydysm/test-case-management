import { defineStore } from 'pinia'
import { ref, computed } from 'vue'
import { loginApi, logoutApi, getUserInfoApi } from '@/api/auth'

export const useUserStore = defineStore('user', () => {
  // -------------------- state --------------------
  const token    = ref(localStorage.getItem('token') || '')
  const userInfo = ref(JSON.parse(localStorage.getItem('userInfo') || 'null'))

  // -------------------- getters --------------------
  const isLoggedIn = computed(() => !!token.value)
  const username   = computed(() => userInfo.value?.username || '')
  const realName   = computed(() => userInfo.value?.realName || '')
  const avatar     = computed(() => userInfo.value?.avatar || '')
  const roles      = computed(() => userInfo.value?.roles || [])
  const isAdmin    = computed(() => roles.value.includes('ADMIN'))

  // -------------------- actions --------------------

  /** 登录 */
  async function login(credentials) {
    const data = await loginApi(credentials)
    token.value    = data.token
    userInfo.value = data.userInfo
    localStorage.setItem('token', data.token)
    localStorage.setItem('userInfo', JSON.stringify(data.userInfo))
    return data
  }

  /** 退出登录 */
  async function logout() {
    try {
      await logoutApi()
    } catch (_) {
      // 忽略退出接口错误
    } finally {
      clearAuth()
    }
  }

  /** 获取用户信息 */
  async function fetchUserInfo() {
    const data = await getUserInfoApi()
    userInfo.value = data
    localStorage.setItem('userInfo', JSON.stringify(data))
    return data
  }

  /** 清除认证信息 */
  function clearAuth() {
    token.value    = ''
    userInfo.value = null
    localStorage.removeItem('token')
    localStorage.removeItem('userInfo')
  }

  return {
    token, userInfo,
    isLoggedIn, username, realName, avatar, roles, isAdmin,
    login, logout, fetchUserInfo, clearAuth,
  }
})
