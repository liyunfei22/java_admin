import { createRouter, createWebHistory } from 'vue-router'
import { useUserStore } from '@/stores/user'

/**
 * 路由设计（前后端 RBAC 配合的落点）：
 * - 静态路由：/login、/（主布局 + 首页）、404 —— 人人可见
 * - 动态路由：登录后按后端 /system/user/me/routes 返回的菜单树 addRoute
 *   目录 → 重定向到首个子菜单；菜单页 → 按 component 字段解析视图组件懒加载
 * - beforeEach 守卫：未登录 → /login；已登录但动态路由未铺 → 拉取后重进
 * 权限码按钮级可见性由 v-permi 指令控制（菜单之外的细粒度）。
 */
const router = createRouter({
  history: createWebHistory(),
  routes: [
    { path: '/login', name: 'Login', component: () => import('@/views/login/index.vue') },
    {
      path: '/',
      component: () => import('@/layout/index.vue'),
      redirect: '/dashboard',
      children: [
        { path: 'dashboard', name: 'Dashboard', component: () => import('@/views/dashboard/index.vue') }
      ]
    },
    { path: '/:pathMatch(.*)*', name: 'NotFound', component: () => import('@/views/error/404.vue') }
  ]
})

// component 字段（如 system/user/index）→ 视图模块 的懒加载映射表
const viewModules = import.meta.glob('/src/views/**/*.vue')
const resolveView = (component) => {
  if (!component) return null
  const key = `/src/views/${component}.vue`
  return viewModules[key] || null
}

/** 铺动态路由：递归菜单树，目录→redirect、菜单→组件、按钮跳过 */
export function setupDynamicRoutes(menus, parentPath = '') {
  let added = 0
  for (const menu of menus) {
    const fullPath = menu.path ? `${parentPath}/${menu.path}`.replace(/\/+/g, '/') : parentPath
    if (menu.menuType === 1) { // 目录
      router.addRoute('root', {
        path: fullPath,
        redirect: '',
        meta: { title: menu.menuName, menuId: menu.id }
      })
      added += setupDynamicRoutes(menu.children || [], fullPath)
    } else if (menu.menuType === 2) { // 菜单页
      const component = resolveView(menu.component)
      if (!component) continue
      router.addRoute('root', {
        path: fullPath,
        name: `menu-${menu.id}`,
        component,
        meta: { title: menu.menuName, menuId: menu.id }
      })
      added++
    }
  }
  return added
}

let dynamicLoaded = false
router.beforeEach(async (to) => {
  const store = useUserStore()
  if (to.path === '/login') return true
  if (!store.isLoggedIn) return { path: '/login', query: { redirect: to.fullPath } }

  if (!dynamicLoaded && store.menus.length) {
    setupDynamicRoutes(store.menus)
    dynamicLoaded = true
    return { ...to, replace: true } // 路由表已变，重进一次
  }
  return true
})

export function markDynamicLoaded(loaded = true) {
  dynamicLoaded = loaded
}

export default router