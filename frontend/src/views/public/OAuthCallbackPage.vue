<script setup lang="ts">
import { onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useAuthStore } from '../../stores/auth'
import { useMessage } from 'naive-ui'

const route = useRoute()
const router = useRouter()
const auth = useAuthStore()
const message = useMessage()

onMounted(async () => {
  const provider = route.params.provider as string
  const code = route.query.code as string
  const state = route.query.state as string

  if (!code || !state) {
    message.error('授权参数不完整')
    router.push('/login')
    return
  }

  try {
    const res = await auth.oauthCallback(provider, code, state)
    if (res.success) {
      message.success('登录成功')
      router.push('/dashboard')
    } else {
      message.error(res.message || 'OAuth 登录失败')
      router.push('/login')
    }
  } catch {
    message.error('网络错误')
    router.push('/login')
  }
})
</script>

<template>
  <div class="oauth-callback">
    <div class="callback-loader"></div>
    <p>正在验证授权...</p>
  </div>
</template>

<style scoped>
.oauth-callback {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  min-height: 100vh;
  background: linear-gradient(135deg, #1a1a2e 0%, #16213e 50%, #0f3460 100%);
  color: rgba(255,255,255,.7);
  gap: 16px;
}
.callback-loader {
  width: 36px; height: 36px;
  border: 3px solid rgba(255,255,255,.1);
  border-top-color: #6366f1;
  border-radius: 50%;
  animation: spin .8s linear infinite;
}
@keyframes spin { to { transform: rotate(360deg); } }
</style>
