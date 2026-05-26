<script setup lang="ts">
import { ref, onMounted, nextTick, computed } from 'vue'
import { useAuthStore } from '../../stores/auth'
import AppLayout from '../../components/layout/AppLayout.vue'
import { NCard, NInput, NButton, NSpace, useMessage, NTag, NModal, NProgress, NDivider } from 'naive-ui'
import { PersonOutline, MailOutline, ShieldCheckmarkOutline, KeyOutline, FlashOutline, CloudDoneOutline, BarChartOutline, CopyOutline } from '@vicons/ionicons5'
import client from '../../api/client'
import QRCode from 'qrcode'

const auth = useAuthStore()
const message = useMessage()
const saving = ref(false)
const activeTab = ref<'profile' | 'security' | 'stats'>('profile')

const form = ref({
  displayName: auth.user?.displayName || '',
  email: auth.user?.email || '',
  group: auth.user?.group || '',
})

const changingPassword = ref(false)
const oldPassword = ref('')
const newPassword = ref('')

// 2FA state
const totpEnabled = ref(false)
const totpLoading = ref(false)
const show2faModal = ref(false)
const setupSecret = ref('')
const setupQrUrl = ref('')
const setupQrSvg = ref('')
const setupCode = ref('')
const setupStep = ref<'idle' | 'showQr' | 'verify'>('idle')
const disableCode = ref('')
const showDisableModal = ref(false)

const quotaPercent = computed(() => {
  const q = auth.user?.quota ?? 0
  const u = auth.user?.usedQuota ?? 0
  const total = q + u
  if (total === 0) return 0
  return Math.round((u / total) * 100)
})

const remainingPercent = computed(() => 100 - quotaPercent.value)

onMounted(async () => {
  try {
    const { data } = await client.get('/api/user/totp/status')
    if (data.success) totpEnabled.value = data.data.enabled
  } catch {}
})

async function saveProfile() {
  saving.value = true
  try {
    const { data } = await client.put('/api/user/self', form.value)
    if (data.success) { message.success('个人信息已更新'); auth.fetchSelf() }
    else message.error(data.message || '更新失败')
  } finally { saving.value = false }
}

async function changePassword() {
  if (!oldPassword.value || !newPassword.value) {
    message.warning('请填写旧密码和新密码')
    return
  }
  saving.value = true
  try {
    const { data } = await client.put('/api/user/self/password', {
      oldPassword: oldPassword.value,
      newPassword: newPassword.value,
    })
    if (data.success) {
      message.success('密码已修改')
      oldPassword.value = ''
      newPassword.value = ''
      changingPassword.value = false
    } else { message.error(data.message || '修改失败') }
  } finally { saving.value = false }
}

// === 2FA ===
async function startEnable2fa() {
  totpLoading.value = true
  try {
    const { data } = await client.post('/api/user/totp/setup')
    if (data.success) {
      setupSecret.value = data.data.secret
      setupQrUrl.value = data.data.qrUrl
      setupStep.value = 'showQr'
      show2faModal.value = true
      await nextTick()
      const el = document.getElementById('totp-qr-container')
      if (el) {
        const svg = await QRCode.toString(data.data.qrUrl, { type: 'svg', width: 200, margin: 1,
          color: { dark: '#1e293b', light: '#ffffff' } })
        setupQrSvg.value = svg
      }
    } else {
      message.error(data.message || '生成失败')
    }
  } catch { message.error('网络错误') }
  finally { totpLoading.value = false }
}

async function verifyAndEnable() {
  if (!setupCode.value) { message.warning('请输入验证码'); return }
  totpLoading.value = true
  try {
    const { data } = await client.post('/api/user/totp/enable', { code: setupCode.value })
    if (data.success) {
      message.success('两步验证已开启')
      totpEnabled.value = true
      show2faModal.value = false
      setupStep.value = 'idle'
      setupCode.value = ''
    } else {
      message.error(data.message || '验证失败')
    }
  } catch { message.error('网络错误') }
  finally { totpLoading.value = false }
}

async function confirmDisable() {
  if (!disableCode.value) { message.warning('请输入验证码'); return }
  totpLoading.value = true
  try {
    const { data } = await client.post('/api/user/totp/disable', { code: disableCode.value })
    if (data.success) {
      message.success('两步验证已关闭')
      totpEnabled.value = false
      showDisableModal.value = false
      disableCode.value = ''
    } else {
      message.error(data.message || '验证失败')
    }
  } catch { message.error('网络错误') }
  finally { totpLoading.value = false }
}

const tabs = [
  { key: 'profile' as const, label: '基本信息', icon: PersonOutline },
  { key: 'security' as const, label: '安全设置', icon: ShieldCheckmarkOutline },
  { key: 'stats' as const, label: '账户统计', icon: BarChartOutline },
]
</script>

<template>
  <AppLayout>
    <!-- Page Header -->
    <div class="page-header">
      <div class="header-info">
        <h1 class="page-title">个人信息</h1>
        <p class="page-subtitle">管理您的账户资料、安全设置与用量概览</p>
      </div>
    </div>

    <div class="profile-layout">
      <!-- Left: Profile Summary Card -->
      <div class="profile-sidebar">
        <div class="profile-card">
          <div class="profile-card-bg"></div>
          <div class="profile-card-body">
            <div class="avatar-wrapper">
              <div class="avatar">
                <span class="avatar-text">{{ auth.user?.username?.charAt(0)?.toUpperCase() }}</span>
              </div>
              <div class="online-dot"></div>
            </div>
            <h2 class="profile-name">{{ auth.user?.displayName || auth.user?.username }}</h2>
            <p class="profile-username">@{{ auth.user?.username }}</p>
            <n-tag :type="auth.isRoot ? 'error' : auth.isAdmin ? 'warning' : 'success'" size="small" :bordered="false" round class="role-tag">
              {{ auth.isRoot ? '超级管理员' : auth.isAdmin ? '管理员' : '普通用户' }}
            </n-tag>

            <div class="profile-meta">
              <div class="meta-item">
                <MailOutline class="meta-icon" />
                <span class="meta-text">{{ auth.user?.email || '未设置邮箱' }}</span>
              </div>
              <div class="meta-item">
                <CopyOutline class="meta-icon" />
                <span class="meta-text">{{ auth.user?.group || '默认分组' }}</span>
              </div>
            </div>

            <div class="mini-stats">
              <div class="mini-stat">
                <span class="mini-stat-value">{{ (auth.user?.quota ?? 0).toLocaleString() }}</span>
                <span class="mini-stat-label">剩余额度</span>
              </div>
              <div class="mini-stat-divider"></div>
              <div class="mini-stat">
                <span class="mini-stat-value">{{ (auth.user?.requestCount ?? 0).toLocaleString() }}</span>
                <span class="mini-stat-label">API 调用</span>
              </div>
            </div>
          </div>
        </div>
      </div>

      <!-- Right: Tabbed Content -->
      <div class="profile-main">
        <!-- Tabs -->
        <div class="tab-bar">
          <button
            v-for="tab in tabs" :key="tab.key"
            class="tab-btn" :class="{ active: activeTab === tab.key }"
            @click="activeTab = tab.key"
          >
            <component :is="tab.icon" class="tab-icon" />
            <span>{{ tab.label }}</span>
          </button>
        </div>

        <!-- Tab: Profile -->
        <div v-if="activeTab === 'profile'" class="tab-content">
          <n-card :bordered="true" class="content-card">
            <template #header>
              <div class="card-header">
                <PersonOutline class="card-header-icon" />
                <span>编辑资料</span>
              </div>
            </template>
            <div class="form-grid">
              <div class="form-group">
                <label class="form-label">用户名</label>
                <div class="form-static">{{ auth.user?.username }}</div>
              </div>
              <div class="form-group">
                <label class="form-label">角色</label>
                <div class="form-static">
                  <n-tag :type="auth.isRoot ? 'error' : auth.isAdmin ? 'warning' : 'success'" size="small" :bordered="false" round>
                    {{ auth.isRoot ? '超级管理员' : auth.isAdmin ? '管理员' : '普通用户' }}
                  </n-tag>
                </div>
              </div>
              <div class="form-group">
                <label class="form-label">显示名称</label>
                <n-input v-model:value="form.displayName" placeholder="输入显示名称" size="large" />
              </div>
              <div class="form-group">
                <label class="form-label">邮箱地址</label>
                <n-input v-model:value="form.email" placeholder="输入邮箱地址" size="large" />
              </div>
              <div class="form-group">
                <label class="form-label">分组</label>
                <n-input v-model:value="form.group" placeholder="输入分组名称" size="large" />
              </div>
            </div>
            <div class="form-actions">
              <n-button type="primary" size="large" @click="saveProfile" :loading="saving" style="font-weight:600;padding:0 32px">
                保存修改
              </n-button>
            </div>
          </n-card>
        </div>

        <!-- Tab: Security -->
        <div v-if="activeTab === 'security'" class="tab-content">
          <!-- Password -->
          <n-card :bordered="true" class="content-card">
            <template #header>
              <div class="card-header">
                <KeyOutline class="card-header-icon" />
                <span>修改密码</span>
              </div>
            </template>
            <div class="form-grid">
              <div class="form-group">
                <label class="form-label">当前密码</label>
                <n-input v-model:value="oldPassword" type="password" placeholder="输入当前密码" size="large" />
              </div>
              <div class="form-group">
                <label class="form-label">新密码</label>
                <n-input v-model:value="newPassword" type="password" placeholder="输入新密码（至少6位）" size="large" />
              </div>
            </div>
            <div class="form-actions">
              <n-button type="primary" size="large" @click="changePassword" :loading="saving" style="font-weight:600;padding:0 32px">
                修改密码
              </n-button>
            </div>
          </n-card>

          <!-- 2FA -->
          <n-card :bordered="true" class="content-card" style="margin-top:20px">
            <template #header>
              <div class="card-header">
                <ShieldCheckmarkOutline class="card-header-icon" />
                <span>两步验证 (2FA)</span>
                <n-tag :type="totpEnabled ? 'success' : 'default'" size="small" :bordered="false" round style="margin-left:12px">
                  {{ totpEnabled ? '已开启' : '未开启' }}
                </n-tag>
              </div>
            </template>
            <p class="security-desc">
              使用 Google Authenticator 或 Authy 等身份验证器应用扫描二维码，为您的账户增加额外的安全保护层。
            </p>
            <n-button
              v-if="!totpEnabled"
              type="primary"
              ghost
              size="large"
              :loading="totpLoading"
              @click="startEnable2fa"
              style="font-weight:600"
            >
              开启两步验证
            </n-button>
            <n-button
              v-else
              type="error"
              ghost
              size="large"
              @click="showDisableModal = true"
              style="font-weight:600"
            >
              关闭两步验证
            </n-button>
          </n-card>
        </div>

        <!-- Tab: Stats -->
        <div v-if="activeTab === 'stats'" class="tab-content">
          <!-- Quota overview -->
          <n-card :bordered="true" class="content-card">
            <template #header>
              <div class="card-header">
                <BarChartOutline class="card-header-icon" />
                <span>额度使用</span>
              </div>
            </template>
            <div class="quota-section">
              <div class="quota-ring-wrapper">
                <div class="quota-ring">
                  <svg viewBox="0 0 120 120" class="ring-svg">
                    <circle cx="60" cy="60" r="52" fill="none" stroke="#f1f5f9" stroke-width="10" />
                    <circle
                      cx="60" cy="60" r="52"
                      fill="none"
                      stroke="url(#quotaGrad)"
                      stroke-width="10"
                      stroke-linecap="round"
                      :stroke-dasharray="2 * Math.PI * 52"
                      :stroke-dashoffset="2 * Math.PI * 52 * (1 - quotaPercent / 100)"
                      transform="rotate(-90 60 60)"
                      class="ring-progress"
                    />
                    <defs>
                      <linearGradient id="quotaGrad" x1="0%" y1="0%" x2="100%" y2="0%">
                        <stop offset="0%" stop-color="#6366f1" />
                        <stop offset="100%" stop-color="#8b5cf6" />
                      </linearGradient>
                    </defs>
                  </svg>
                  <div class="ring-text">
                    <span class="ring-percent">{{ quotaPercent }}%</span>
                    <span class="ring-label">已使用</span>
                  </div>
                </div>
              </div>
              <div class="quota-details">
                <div class="quota-item">
                  <div class="quota-dot" style="background:#6366f1"></div>
                  <div class="quota-info">
                    <span class="quota-num">{{ (auth.user?.usedQuota ?? 0).toLocaleString() }}</span>
                    <span class="quota-label">已用额度</span>
                  </div>
                </div>
                <div class="quota-item">
                  <div class="quota-dot" style="background:#22c55e"></div>
                  <div class="quota-info">
                    <span class="quota-num">{{ (auth.user?.quota ?? 0).toLocaleString() }}</span>
                    <span class="quota-label">剩余额度</span>
                  </div>
                </div>
                <div class="quota-item">
                  <div class="quota-dot" style="background:#f59e0b"></div>
                  <div class="quota-info">
                    <span class="quota-num">{{ (auth.user?.requestCount ?? 0).toLocaleString() }}</span>
                    <span class="quota-label">API 调用次数</span>
                  </div>
                </div>
              </div>
            </div>
          </n-card>

          <!-- Quick stats -->
          <div class="quick-stats-row">
            <div class="quick-stat">
              <div class="quick-stat-icon" style="background:rgba(99,102,241,.1);color:#6366f1">
                <FlashOutline />
              </div>
              <div class="quick-stat-info">
                <span class="quick-stat-val">{{ ((auth.user?.quota ?? 0) + (auth.user?.usedQuota ?? 0)).toLocaleString() }}</span>
                <span class="quick-stat-lbl">总额度</span>
              </div>
            </div>
            <div class="quick-stat">
              <div class="quick-stat-icon" style="background:rgba(34,197,94,.1);color:#22c55e">
                <CloudDoneOutline />
              </div>
              <div class="quick-stat-info">
                <span class="quick-stat-val">{{ remainingPercent }}%</span>
                <span class="quick-stat-lbl">剩余占比</span>
              </div>
            </div>
          </div>
        </div>
      </div>
    </div>

    <!-- Enable 2FA Modal -->
    <n-modal v-model:show="show2faModal" preset="card" title="开启两步验证" style="width:440px" :mask-closable="false">
      <div class="modal-body">
        <div v-if="setupStep === 'showQr'" class="modal-step">
          <p class="modal-desc">使用身份验证器应用扫描以下二维码：</p>
          <div class="qr-wrapper">
            <div v-html="setupQrSvg" id="totp-qr-container" class="qr-svg-container"></div>
          </div>
          <div class="secret-box">
            <span class="secret-label">或手动输入密钥：</span>
            <code class="secret-code">{{ setupSecret }}</code>
          </div>
          <n-button type="primary" block size="large" @click="setupStep = 'verify'" style="margin-top:20px;font-weight:600">
            下一步
          </n-button>
        </div>

        <div v-else-if="setupStep === 'verify'" class="modal-step">
          <p class="modal-desc">输入身份验证器应用中显示的 6 位数字验证码：</p>
          <n-input v-model:value="setupCode" placeholder="000000" size="large" :maxlength="6"
            style="text-align:center;font-size:24px;letter-spacing:8px;font-weight:700" />
          <n-space justify="end" style="margin-top:20px">
            <n-button @click="setupStep = 'showQr'" size="large">返回</n-button>
            <n-button type="primary" @click="verifyAndEnable" :loading="totpLoading" size="large" style="font-weight:600">验证并开启</n-button>
          </n-space>
        </div>
      </div>
    </n-modal>

    <!-- Disable 2FA Modal -->
    <n-modal v-model:show="showDisableModal" preset="card" title="关闭两步验证" style="width:400px" :mask-closable="false">
      <div class="modal-body">
        <p class="modal-desc">请输入身份验证器应用中的 6 位验证码以确认关闭：</p>
        <n-input v-model:value="disableCode" placeholder="000000" size="large" :maxlength="6"
          style="text-align:center;font-size:24px;letter-spacing:8px;font-weight:700" />
        <n-space justify="end" style="margin-top:20px">
          <n-button @click="showDisableModal = false" size="large">取消</n-button>
          <n-button type="error" @click="confirmDisable" :loading="totpLoading" size="large" style="font-weight:600">确认关闭</n-button>
        </n-space>
      </div>
    </n-modal>
  </AppLayout>
</template>

<style scoped>
/* === Page Header === */
.page-header {
  margin-bottom: 28px;
}
.page-title {
  font-size: 26px;
  font-weight: 700;
  margin: 0;
  color: #0f172a;
  letter-spacing: -.5px;
}
.page-subtitle {
  margin: 4px 0 0;
  color: #94a3b8;
  font-size: 14px;
}

/* === Layout === */
.profile-layout {
  display: flex;
  gap: 24px;
  align-items: flex-start;
}

/* === Left Sidebar === */
.profile-sidebar {
  width: 300px;
  flex-shrink: 0;
}
.profile-card {
  border-radius: 16px;
  overflow: hidden;
  background: #fff;
  box-shadow: 0 1px 3px rgba(0,0,0,.04), 0 4px 16px rgba(0,0,0,.04);
  border: 1px solid #f1f5f9;
}
.profile-card-bg {
  height: 64px;
  background: linear-gradient(135deg, #6366f1 0%, #8b5cf6 50%, #a78bfa 100%);
}
.profile-card-body {
  padding: 0 24px 24px;
  text-align: center;
  position: relative;
}
.avatar-wrapper {
  position: relative;
  display: inline-block;
  margin-top: -36px;
  margin-bottom: 12px;
}
.avatar {
  width: 72px;
  height: 72px;
  border-radius: 50%;
  background: linear-gradient(135deg, #6366f1, #8b5cf6);
  display: flex;
  align-items: center;
  justify-content: center;
  border: 4px solid #fff;
  box-shadow: 0 4px 16px rgba(99,102,241,.25);
}
.avatar-text {
  font-size: 28px;
  font-weight: 700;
  color: #fff;
}
.online-dot {
  position: absolute;
  bottom: 4px;
  right: 4px;
  width: 14px;
  height: 14px;
  background: #22c55e;
  border-radius: 50%;
  border: 3px solid #fff;
}
.profile-name {
  font-size: 18px;
  font-weight: 700;
  color: #0f172a;
  margin: 0;
}
.profile-username {
  font-size: 13px;
  color: #94a3b8;
  margin: 2px 0 10px;
}
.role-tag {
  margin-bottom: 20px;
}

.profile-meta {
  text-align: left;
  margin-bottom: 20px;
}
.meta-item {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 8px 0;
  color: #64748b;
  font-size: 13px;
}
.meta-icon {
  width: 16px;
  flex-shrink: 0;
  opacity: 0.5;
}
.meta-text {
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.mini-stats {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 0;
  padding: 16px 0;
  background: #f8fafc;
  border-radius: 12px;
  margin: 0 -8px;
}
.mini-stat {
  flex: 1;
  text-align: center;
}
.mini-stat-value {
  display: block;
  font-size: 18px;
  font-weight: 700;
  color: #0f172a;
}
.mini-stat-label {
  font-size: 11px;
  color: #94a3b8;
  margin-top: 2px;
}
.mini-stat-divider {
  width: 1px;
  height: 32px;
  background: #e2e8f0;
}

/* === Right Main === */
.profile-main {
  flex: 1;
  min-width: 0;
}

/* === Tabs === */
.tab-bar {
  display: flex;
  gap: 4px;
  padding: 4px;
  background: #f1f5f9;
  border-radius: 12px;
  margin-bottom: 20px;
  width: fit-content;
}
.tab-btn {
  display: flex;
  align-items: center;
  gap: 6px;
  padding: 8px 20px;
  border-radius: 10px;
  border: none;
  background: transparent;
  color: #64748b;
  font-size: 14px;
  font-weight: 500;
  cursor: pointer;
  transition: all .15s ease;
}
.tab-btn:hover {
  color: #334155;
}
.tab-btn.active {
  background: #fff;
  color: #6366f1;
  box-shadow: 0 1px 3px rgba(0,0,0,.06);
}
.tab-icon {
  width: 18px;
}

/* === Content Card === */
.content-card {
  border-radius: 16px;
  border: 1px solid #f1f5f9;
  box-shadow: 0 1px 3px rgba(0,0,0,.04);
}
.card-header {
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: 15px;
  font-weight: 600;
  color: #0f172a;
}
.card-header-icon {
  width: 18px;
  color: #6366f1;
}

/* === Form === */
.form-grid {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 20px;
}
.form-group {
  display: flex;
  flex-direction: column;
  gap: 6px;
}
.form-group:last-child:nth-child(odd) {
  grid-column: span 2;
}
.form-label {
  font-size: 13px;
  font-weight: 500;
  color: #64748b;
}
.form-static {
  padding: 10px 0;
  font-size: 14px;
  color: #334155;
  font-weight: 500;
}
.form-actions {
  margin-top: 24px;
  padding-top: 20px;
  border-top: 1px solid #f1f5f9;
}

/* === Security === */
.security-desc {
  color: #94a3b8;
  font-size: 13px;
  line-height: 1.7;
  margin: 0 0 20px;
}

/* === Stats: Quota Ring === */
.quota-section {
  display: flex;
  gap: 40px;
  align-items: center;
}
.quota-ring-wrapper {
  flex-shrink: 0;
}
.quota-ring {
  width: 120px;
  height: 120px;
  position: relative;
}
.ring-svg {
  width: 100%;
  height: 100%;
}
.ring-progress {
  transition: stroke-dashoffset 1s ease;
}
.ring-text {
  position: absolute;
  inset: 0;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
}
.ring-percent {
  font-size: 22px;
  font-weight: 700;
  color: #0f172a;
}
.ring-label {
  font-size: 11px;
  color: #94a3b8;
}

.quota-details {
  flex: 1;
  display: flex;
  flex-direction: column;
  gap: 20px;
}
.quota-item {
  display: flex;
  align-items: center;
  gap: 14px;
}
.quota-dot {
  width: 10px;
  height: 10px;
  border-radius: 50%;
  flex-shrink: 0;
}
.quota-info {
  display: flex;
  flex-direction: column;
}
.quota-num {
  font-size: 20px;
  font-weight: 700;
  color: #0f172a;
}
.quota-label {
  font-size: 12px;
  color: #94a3b8;
}

/* === Quick Stats Row === */
.quick-stats-row {
  display: flex;
  gap: 16px;
  margin-top: 20px;
}
.quick-stat {
  flex: 1;
  display: flex;
  align-items: center;
  gap: 14px;
  padding: 20px;
  background: #fff;
  border-radius: 16px;
  border: 1px solid #f1f5f9;
  box-shadow: 0 1px 3px rgba(0,0,0,.04);
}
.quick-stat-icon {
  width: 44px;
  height: 44px;
  border-radius: 12px;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 20px;
  flex-shrink: 0;
}
.quick-stat-info {
  display: flex;
  flex-direction: column;
}
.quick-stat-val {
  font-size: 20px;
  font-weight: 700;
  color: #0f172a;
}
.quick-stat-lbl {
  font-size: 12px;
  color: #94a3b8;
}

/* === Modal === */
.modal-body {
  padding: 4px 0;
}
.modal-desc {
  color: #64748b;
  font-size: 14px;
  margin: 0 0 16px;
  line-height: 1.6;
}
.qr-wrapper {
  display: flex;
  justify-content: center;
  padding: 20px;
  background: #f8fafc;
  border-radius: 12px;
}
.qr-svg-container :deep(svg) {
  display: block;
}
.secret-box {
  margin-top: 16px;
  padding: 12px;
  background: #fffbeb;
  border: 1px solid #fde68a;
  border-radius: 8px;
  text-align: center;
}
.secret-label {
  font-size: 12px;
  color: #92400e;
  display: block;
  margin-bottom: 4px;
}
.secret-code {
  font-size: 14px;
  font-weight: 600;
  color: #92400e;
  letter-spacing: 1px;
  word-break: break-all;
}

/* === Responsive === */
@media (max-width: 900px) {
  .profile-layout {
    flex-direction: column;
  }
  .profile-sidebar {
    width: 100%;
  }
  .form-grid {
    grid-template-columns: 1fr;
  }
  .form-group:last-child:nth-child(odd) {
    grid-column: span 1;
  }
  .quota-section {
    flex-direction: column;
    text-align: center;
  }
  .quick-stats-row {
    flex-direction: column;
  }
}
</style>
