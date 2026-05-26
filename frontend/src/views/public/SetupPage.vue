<script setup lang="ts">
import { ref, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { useAuthStore } from '../../stores/auth'
import { NCard, NInput, NButton, NSpace, useMessage } from 'naive-ui'

const router = useRouter()
const auth = useAuthStore()
const message = useMessage()

const username = ref('')
const password = ref('')
const loading = ref(false)

onMounted(async () => {
  const setup = await auth.checkSetup()
  if (setup) router.push('/login')
})

async function handleSetup() {
  if (!username.value || !password.value) {
    message.warning('请填写用户名和密码')
    return
  }
  if (username.value.length < 3) {
    message.warning('用户名至少3个字符')
    return
  }
  if (password.value.length < 6) {
    message.warning('密码至少6个字符')
    return
  }
  loading.value = true
  try {
    const res = await auth.setupRoot(username.value, password.value)
    if (res.success) {
      message.success('系统初始化成功！')
      router.push('/dashboard')
    } else {
      message.error(res.message || '初始化失败')
    }
  } catch (e: any) {
    const msg = e?.response?.data?.message || '网络错误，请确认后端服务已启动'
    message.error(msg)
  } finally {
    loading.value = false
  }
}
</script>

<template>
  <div class="auth-bg">
    <div class="auth-card-wrapper">
      <div class="auth-header">
        <div class="auth-logo">G</div>
        <h1 class="auth-title">系统初始化</h1>
        <p class="auth-subtitle">创建超级管理员账户</p>
      </div>
      <n-card :bordered="true" class="auth-card">
        <n-space vertical size="large">
          <n-input v-model:value="username" placeholder="管理员用户名" size="large" clearable />
          <n-input v-model:value="password" type="password" placeholder="管理员密码" size="large" />
          <n-button type="primary" block @click="handleSetup" size="large" :loading="loading" style="font-weight:600">
            初始化系统
          </n-button>
        </n-space>
      </n-card>
    </div>
  </div>
</template>

<style scoped>
.auth-bg {
  display: flex; justify-content: center; align-items: center;
  min-height: 100vh;
  background: linear-gradient(135deg, #1a1a2e 0%, #16213e 50%, #0f3460 100%);
}
.auth-card-wrapper { width: 420px; }
.auth-header { text-align: center; margin-bottom: 24px; }
.auth-logo {
  width: 56px; height: 56px; border-radius: 14px;
  background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
  color: #fff; font-size: 28px; font-weight: bold;
  display: flex; align-items: center; justify-content: center;
  margin: 0 auto 16px;
  box-shadow: 0 8px 32px rgba(102,126,234,.35);
}
.auth-title { color: #fff; font-size: 24px; margin: 0; letter-spacing: 1px; }
.auth-subtitle { color: rgba(255,255,255,.55); margin: 8px 0 0; font-size: 14px; }
.auth-card { border-radius: 12px; box-shadow: 0 4px 24px rgba(0,0,0,.15); }
</style>
