<script setup lang="ts">
import { ref, onMounted } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import { useAuthStore } from '../../stores/auth'
import { NButton, NInput, NCard, NSpace, useMessage, NDivider } from 'naive-ui'
import { LogoGithub, LogInOutline, ShieldCheckmarkOutline } from '@vicons/ionicons5'
import client from '../../api/client'

const router = useRouter()
const route = useRoute()
const auth = useAuthStore()
const message = useMessage()

const username = ref('')
const password = ref('')
const loading = ref(false)
const oauthLoading = ref(false)
const customProviders = ref<{ name: string; slug: string }[]>([])

// 2FA state
const totpRequired = ref(false)
const totpCode = ref('')
const totpLoading = ref(false)

// Captcha
const captchaImage = ref('')
const captchaCode = ref('')

onMounted(async () => {
  fetchCaptcha()
  try {
    const { data } = await client.get('/api/admin/oauth/public')
    if (data.success) customProviders.value = data.data
  } catch {}
})

async function fetchCaptcha() {
  try {
    const { data } = await client.get('/api/captcha')
    if (data.success) captchaImage.value = data.data.image
  } catch {}
}

async function handleLogin() {
  if (!username.value || !password.value) {
    message.warning('请输入用户名和密码')
    return
  }
  if (!captchaCode.value) { message.warning('请输入验证码'); return }
  loading.value = true
  try {
    const res = await auth.login(username.value, password.value, captchaCode.value)
    if (res.success) {
      if (res.data?.totpRequired) {
        totpRequired.value = true
      } else {
        message.success('登录成功')
        router.push('/dashboard')
      }
    } else {
      message.error(res.message || '登录失败')
      fetchCaptcha()
      captchaCode.value = ''
    }
  } catch {
    message.error('网络错误')
    fetchCaptcha()
  } finally {
    loading.value = false
  }
}

async function handleVerifyTotp() {
  if (!totpCode.value || totpCode.value.length < 6) {
    message.warning('请输入 6 位验证码')
    return
  }
  totpLoading.value = true
  try {
    const res = await auth.verifyTotp(totpCode.value)
    if (res.success) {
      message.success('登录成功')
      router.push('/dashboard')
    } else {
      message.error(res.message || '验证失败')
    }
  } catch {
    message.error('网络错误')
  } finally {
    totpLoading.value = false
  }
}

function backToLogin() {
  totpRequired.value = false
  totpCode.value = ''
}

function goRegister() {
  router.push('/register')
}

async function handleOAuthLogin() {
  oauthLoading.value = true
  try {
    const aff = (route.query.aff as string) || ''
    const result = await auth.getOAuthUrl('github', aff)
    if (result?.authUrl) {
      window.location.href = result.authUrl
    } else {
      message.warning('GitHub 登录暂未配置')
    }
  } catch {
    message.error('获取授权链接失败')
  } finally {
    oauthLoading.value = false
  }
}

async function handleCustomOAuth(slug: string) {
  try {
    const aff = (route.query.aff as string) || ''
    const result = await auth.getOAuthUrl(slug, aff)
    if (result?.authUrl) {
      window.location.href = result.authUrl
    } else {
      message.warning(`${slug} 登录暂不可用`)
    }
  } catch {
    message.error('获取授权链接失败')
  }
}
</script>

<template>
  <div class="auth-bg">
    <div class="auth-card-wrapper">
      <div class="auth-header">
        <div class="auth-logo">G</div>
        <h1 class="auth-title">AI Gateway</h1>
        <p class="auth-subtitle">统一 AI API 网关管理平台</p>
      </div>

      <!-- Password Login -->
      <n-card v-if="!totpRequired" :bordered="true" class="auth-card">
        <n-space vertical size="large">
          <n-input v-model:value="username" placeholder="用户名" size="large" clearable @keyup.enter="handleLogin" />
          <n-input v-model:value="password" type="password" placeholder="密码" size="large" @keyup.enter="handleLogin" />
          <div class="captcha-row">
            <n-input v-model:value="captchaCode" placeholder="验证码" size="large" @keyup.enter="handleLogin" style="flex:1" />
            <img :src="captchaImage" @click="fetchCaptcha" class="captcha-img" title="点击刷新" alt="验证码" width="100" height="42" />
          </div>
          <n-button type="primary" block :loading="loading" @click="handleLogin" size="large" style="font-weight:600">
            登 录
          </n-button>
          <n-divider />
          <n-button block size="large" :loading="oauthLoading" @click="handleOAuthLogin" secondary strong style="font-weight:500">
            <template #icon>
              <LogoGithub />
            </template>
            GitHub 登录
          </n-button>
          <template v-for="p in customProviders" :key="p.slug">
            <n-button block size="large" @click="handleCustomOAuth(p.slug)" secondary strong style="font-weight:500">
              <template #icon>
                <LogInOutline />
              </template>
              {{ p.name }} 登录
            </n-button>
          </template>
          <n-divider />
          <n-button block @click="goRegister" secondary style="font-weight:500">
            还没有账号？立即注册
          </n-button>
        </n-space>
      </n-card>

      <!-- 2FA Verification -->
      <n-card v-else :bordered="true" class="auth-card">
        <n-space vertical size="large">
          <div class="totp-header">
            <n-icon size="32" color="#6366f1">
              <ShieldCheckmarkOutline />
            </n-icon>
            <h3 class="totp-title">两步验证</h3>
            <p class="totp-desc">请输入身份验证器应用中的 6 位动态验证码</p>
          </div>
          <n-input v-model:value="totpCode" placeholder="000000" size="large"
            :maxlength="6" @keyup.enter="handleVerifyTotp"
            style="text-align:center;font-size:24px;letter-spacing:8px;font-weight:700" />
          <n-button type="primary" block :loading="totpLoading" @click="handleVerifyTotp" size="large" style="font-weight:600">
            验证并登录
          </n-button>
          <n-button text block @click="backToLogin" style="color:var(--n-text-color-3)">
            返回登录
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
.auth-card-wrapper {
  width: 420px;
}
.auth-header {
  text-align: center; margin-bottom: 24px;
}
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
.auth-card {
  border-radius: 12px;
  box-shadow: 0 4px 24px rgba(0,0,0,.15);
}

.totp-header { text-align: center; }
.totp-title { margin: 12px 0 8px; font-size: 18px; font-weight: 700; }
.totp-desc { margin: 0; color: #94a3b8; font-size: 13px; line-height: 1.5; }

.captcha-row { display: flex; gap: 12px; align-items: center; }
.captcha-img {
  height: 42px; border-radius: 6px; cursor: pointer;
  border: 1px solid var(--n-border-color);
  flex-shrink: 0;
}
</style>
