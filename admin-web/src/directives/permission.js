import { useUserStore } from '@/stores/user'

/**
 * 按钮级权限指令：v-permi="'system:user:add'"
 * 无权限的元素直接移除（与后端 @PreAuthorize('system:user:add') 同一权限码双端拦截）。
 */
export default function permissionDirective(app) {
  app.directive('permi', {
    mounted(el, binding) {
      const store = useUserStore()
      const perm = binding.value
      if (perm && !store.hasPerm(perm)) {
        el.parentNode?.removeChild(el)
      }
    }
  })
}