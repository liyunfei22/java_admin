<script setup>
import { reactive, ref, onMounted } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import { ElMessage } from 'element-plus'
import { getCaptcha } from '@/api/auth'
import { useUserStore } from '@/stores/user'
import { markDynamicLoaded, setupDynamicRoutes } from '@/router'

const router = useRouter()
const route = useRoute()
const store = useUserStore()

const form = reactive({ username: '', password: '', captchaKey: '', captchaCode: '' })
const captchaImg = ref('')
const loading = ref(false)
const rules = {
  username: [{ required: true, message: '请输入用户名', trigger: 'blur' }],
  password: [{ required: true, message: '请输入密码', trigger: 'blur' }],
  captchaCode: [{ required: true, message: '请输入验证码', trigger: 'blur' }]
}
const formRef = ref()

async function loadCaptcha() {
  const data = await getCaptcha()
  form.captchaKey = data.uuid
  captchaImg.value = data.img
}

async function handleLogin() {
  await formRef.value.validate()
  loading.value = true
  try {
    await store.login(form)
    await store.loadUserInfo()
    // 铺动态路由后进入目标页（守卫里 dynamicLoaded 标记避免重复铺设）
    setupDynamicRoutes(store.menus)
    markDynamicLoaded(true)
    ElMessage.success('登录成功')
    router.push(route.query.redirect || '/')
  } finally {
    loading.value = false
  }
}

onMounted(loadCaptcha)
</script>

<template>
  <div class="login-bg">
    <el-card class="login-card">
      <h2 class="title">java-admin 管理平台</h2>
      <el-form ref="formRef" :model="form" :rules="rules" size="large" @keyup.enter="handleLogin">
        <el-form-item prop="username">
          <el-input v-model="form.username" placeholder="用户名" :prefix-icon="'User'" />
        </el-form-item>
        <el-form-item prop="password">
          <el-input v-model="form.password" type="password" placeholder="密码" show-password :prefix-icon="'Lock'" />
        </el-form-item>
        <el-form-item prop="captchaCode">
          <div class="captcha-row">
            <el-input v-model="form.captchaCode" placeholder="验证码" :prefix-icon="'CircleCheck'" />
            <img v-if="captchaImg" :src="`data:image/png;base64,${captchaImg}`" alt="验证码"
                 class="captcha-img" title="点击刷新" @click="loadCaptcha" />
          </div>
        </el-form-item>
        <el-button type="primary" class="submit" :loading="loading" @click="handleLogin">登 录</el-button>
      </el-form>
      <p class="hint">默认账号 admin / admin123（超管）</p>
    </el-card>
  </div>
</template>

<style scoped>
.login-bg {
  height: 100vh;
  display: flex;
  align-items: center;
  justify-content: center;
  background: linear-gradient(135deg, #1f3a5f 0%, #3a7bd5 100%);
}
.login-card { width: 380px; padding: 12px 8px; }
.title { text-align: center; color: #303133; margin: 8px 0 24px; }
.captcha-row { display: flex; gap: 10px; width: 100%; }
.captcha-img { height: 40px; width: 110px; border-radius: 4px; cursor: pointer; border: 1px solid #dcdfe6; }
.submit { width: 100%; }
.hint { text-align: center; color: #909399; font-size: 12px; margin-top: 12px; }
</style>