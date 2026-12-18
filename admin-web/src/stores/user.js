import { defineStore } from 'pinia'
import * as authApi from '@/api/auth'
import { getMe, getRoutes } from '@/api/system'

/**
 * 用户会话状态（前端状态管理第一课）：
 * - 双 token 持久化到 localStorage（刷新页面不掉登录）；刷新走旋转式接口
 * - menus/perms 是动态路由与按钮权限的数据源，与后端 @PreAuthorize/v-permi 同一套权限码
 */
export const useUserStore = defineStore('user', {
  state: () => ({
    accessToken: localStorage.getItem('access_token') || '',
    refreshToken: localStorage.getItem('refresh_token') || '',
    user: {},
    roles: [],
    perms: [],
    menus: []
  }),

  getters: {
    isLoggedIn: (s) => !!s.accessToken,
    /** 按钮级权限判断（v-permi 指令的数据源） */
    hasPerm: (s) => (perm) => s.perms.includes('*') || s.perms.includes(perm)
  },

  actions: {
    setTokens({ accessToken, refreshToken }) {
      this.accessToken = accessToken
      this.refreshToken = refreshToken
      localStorage.setItem('access_token', accessToken)
      localStorage.setItem('refresh_token', refreshToken)
    },

    /** 登录成功后拉取用户信息 + 动态路由数据 */
    async loadUserInfo() {
      const [me, routes] = await Promise.all([getMe(), getRoutes()])
      this.user = me.user
      this.roles = me.roles
      this.perms = routes.perms
      this.menus = routes.menus
    },

    /** 旋转刷新（由 axios 401 拦截器单飞调用） */
    async refresh() {
      const data = await authApi.refresh(this.refreshToken)
      this.setTokens(data)
      return data.accessToken
    },

    async logout() {
      try {
        await authApi.logout()
      } catch {
        // 登出接口失败不阻断本地清理
      }
      this.reset()
    },

    reset() {
      this.accessToken = ''
      this.refreshToken = ''
      this.user = {}
      this.roles = []
      this.perms = []
      this.menus = []
      localStorage.removeItem('access_token')
      localStorage.removeItem('refresh_token')
    }
  }
})