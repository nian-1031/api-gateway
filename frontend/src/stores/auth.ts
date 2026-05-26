import { defineStore } from 'pinia'
import { ref, computed } from 'vue'
import client from '../api/client'

export interface User {
  id: number
  username: string
  displayName: string
  email: string
  role: number // 0=root, 1=admin, 2=user
  status: number
  quota: number
  usedQuota: number
  requestCount: number
  group: string
}

export const useAuthStore = defineStore('auth', () => {
  const user = ref<User | null>(null)
  const loading = ref(false)

  const loggedIn = computed(() => user.value !== null)
  const isAdmin = computed(() => user.value !== null && (user.value.role === 0 || user.value.role === 1))
  const isRoot = computed(() => user.value !== null && user.value.role === 0)

  async function checkSetup(): Promise<boolean> {
    const { data } = await client.get('/api/setup')
    return data.data?.setup ?? false
  }

  async function setupRoot(username: string, password: string) {
    const { data } = await client.post('/api/setup', { username, password })
    if (data.success) {
      user.value = data.data
    }
    return data
  }

  async function login(username: string, password: string, captcha?: string) {
    loading.value = true
    try {
      const { data } = await client.post('/api/user/login', { username, password, captcha })
      if (data.success && !data.data?.totpRequired) {
        user.value = data.data
      }
      return data
    } finally {
      loading.value = false
    }
  }

  async function verifyTotp(code: string) {
    loading.value = true
    try {
      const { data } = await client.post('/api/user/login/totp', { code })
      if (data.success) {
        user.value = data.data
      }
      return data
    } finally {
      loading.value = false
    }
  }

  async function register(username: string, password: string, email?: string, captcha?: string) {
    const { data } = await client.post('/api/user/register', { username, password, email, captcha })
    return data
  }

  async function logout() {
    await client.get('/api/user/logout')
    user.value = null
  }

  async function fetchSelf() {
    try {
      const { data } = await client.get('/api/user/self')
      if (data.success) {
        user.value = data.data
      } else {
        user.value = null
      }
    } catch {
      user.value = null
    }
  }

  async function getOAuthUrl(provider: string, aff?: string): Promise<{ authUrl: string; state: string } | null> {
    try {
      const params = aff ? { aff } : {}
      const { data } = await client.get(`/api/oauth/${provider}`, { params })
      if (data.success) return data.data
    } catch {}
    return null
  }

  async function oauthCallback(provider: string, code: string, state: string) {
    const { data } = await client.post(`/api/oauth/${provider}/callback`, { code, state })
    if (data.success) {
      user.value = data.data
    }
    return data
  }

  return {
    user, loading, loggedIn, isAdmin, isRoot,
    checkSetup, setupRoot, login, verifyTotp, register, logout, fetchSelf,
    getOAuthUrl, oauthCallback,
  }
})
