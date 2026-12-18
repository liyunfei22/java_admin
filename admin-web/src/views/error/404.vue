<template>
  <div class="not-found">
    <h1>404</h1>
    <p>页面不存在或你没有访问权限</p>
    <el-button type="primary" @click="$router.push('/')">返回首页</el-button>
  </div>
</template>

<style scoped>
.not-found { text-align: center; padding-top: 15vh; color: #909399; }
.not-found h1 { font-size: 72px; margin: 0; color: #dcdfe6; }
</style>