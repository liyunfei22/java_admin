<script setup>
import { useUserStore } from '@/stores/user'
const store = useUserStore()
</script>

<template>
  <el-card>
    <h2>欢迎回来，{{ store.user.nickname || store.user.username }}</h2>
    <p>当前角色：{{ store.roles.join('、') }}</p>
    <p>权限码数量：{{ store.perms.length }}</p>
    <el-alert type="info" :closable="false" show-icon
              title="左侧菜单由后端动态下发（/system/user/me/routes），不同角色的可见菜单不同" />
  </el-card>
</template>