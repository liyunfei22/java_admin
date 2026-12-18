<script setup>
import { computed } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessageBox } from 'element-plus'
import { useUserStore } from '@/stores/user'

const router = useRouter()
const store = useUserStore()

const menus = computed(() => store.menus)
const displayName = computed(() => store.user.nickname || store.user.username || '-')

async function handleLogout() {
  await ElMessageBox.confirm('确定退出登录吗？', '提示', { type: 'warning' })
  await store.logout()
  router.push('/login')
}
</script>

<template>
  <el-container class="layout">
    <!-- 侧边栏：动态菜单树（与后端返回的菜单结构一致） -->
    <el-aside width="220px" class="aside">
      <div class="logo">java-admin</div>
      <el-menu router :default-active="$route.path" background-color="#001529"
               text-color="#a6adb4" active-text-color="#ffffff">
        <template v-for="menu in menus" :key="menu.id">
          <el-sub-menu v-if="menu.children?.length" :index="`/${menu.path}`">
            <template #title>
              <el-icon v-if="menu.icon"><component :is="menu.icon" /></el-icon>
              <span>{{ menu.menuName }}</span>
            </template>
            <el-menu-item v-for="child in menu.children" :key="child.id"
                          :index="`/${menu.path}/${child.path}`.replace(/\/+/g, '/')">
              <el-icon v-if="child.icon"><component :is="child.icon" /></el-icon>
              <span>{{ child.menuName }}</span>
            </el-menu-item>
          </el-sub-menu>
          <el-menu-item v-else :index="`/${menu.path}`">
            <el-icon v-if="menu.icon"><component :is="menu.icon" /></el-icon>
            <span>{{ menu.menuName }}</span>
          </el-menu-item>
        </template>
      </el-menu>
    </el-aside>

    <el-container>
      <el-header class="header">
        <div />
        <el-dropdown>
          <span class="user-chip">
            <el-icon><User /></el-icon>
            {{ displayName }}
            <el-tag v-for="role in store.roles" :key="role" size="small" class="role-tag">{{ role }}</el-tag>
          </span>
          <template #dropdown>
            <el-dropdown-menu>
              <el-dropdown-item @click="handleLogout">退出登录</el-dropdown-item>
            </el-dropdown-menu>
          </template>
        </el-dropdown>
      </el-header>
      <el-main class="main">
        <router-view />
      </el-main>
    </el-container>
  </el-container>
</template>

<style scoped>
.layout { height: 100vh; }
.aside { background: #001529; }
.logo { height: 60px; line-height: 60px; text-align: center; color: #fff; font-weight: 600; letter-spacing: 2px; }
.aside :deep(.el-menu) { border-right: none; }
.header { display: flex; align-items: center; justify-content: space-between; border-bottom: 1px solid #e4e7ed; }
.user-chip { display: inline-flex; align-items: center; gap: 6px; cursor: pointer; color: #303133; }
.role-tag { margin-left: 4px; }
.main { background: #f5f7fa; }
</style>