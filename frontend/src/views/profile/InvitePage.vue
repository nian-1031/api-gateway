<script setup lang="ts">
import { ref, onMounted } from 'vue'
import AppLayout from '../../components/layout/AppLayout.vue'
import { NCard, NButton, useMessage, NTag } from 'naive-ui'
import client from '../../api/client'

const message = useMessage()
const info = ref({ affCode: '', affCount: 0, affQuota: 0, inviteUrl: '' })

onMounted(async () => {
  try {
    const { data } = await client.get('/api/user/invite')
    if (data.success) info.value = data.data
  } catch {}
})

function copyInviteUrl() {
  const url = window.location.origin + info.value.inviteUrl
  navigator.clipboard.writeText(url).then(() => message.success('邀请链接已复制'))
}

function copyAffCode() {
  navigator.clipboard.writeText(info.value.affCode).then(() => message.success('邀请码已复制'))
}
</script>

<template>
  <AppLayout>
    <div class="page-header">
      <div>
        <h1 class="page-title">邀请返利</h1>
        <p class="page-subtitle">邀请好友注册，双方各得 500 Token 奖励</p>
      </div>
    </div>

    <div class="invite-grid">
      <!-- Invite link card -->
      <n-card :bordered="true" class="invite-card primary">
        <div class="card-label">邀请链接</div>
        <div class="invite-url-box">
          <code class="invite-url">{{ window?.location?.origin || '' }}{{ info.inviteUrl }}</code>
        </div>
        <n-button type="primary" block size="large" @click="copyInviteUrl" style="font-weight:600;margin-top:12px">
          复制邀请链接
        </n-button>
      </n-card>

      <!-- Invite code card -->
      <n-card :bordered="true" class="invite-card">
        <div class="card-label">邀请码</div>
        <div class="aff-code">{{ info.affCode }}</div>
        <n-button block size="large" @click="copyAffCode" style="font-weight:600;margin-top:12px">复制邀请码</n-button>
      </n-card>

      <!-- Stats card -->
      <n-card :bordered="true" class="invite-card stats-card">
        <div class="stat-item">
          <div class="stat-n">{{ info.affCount }}</div>
          <div class="stat-l">已邀请人数</div>
        </div>
        <div class="stat-item">
          <div class="stat-n">{{ info.affQuota.toLocaleString() }}</div>
          <div class="stat-l">获得奖励 (Token)</div>
        </div>
      </n-card>
    </div>

    <div class="how-it-works">
      <h3>如何运作</h3>
      <div class="steps">
        <div class="step">
          <div class="step-num">1</div>
          <div class="step-text">
            <strong>分享链接</strong>
            <p>复制你的专属邀请链接或邀请码发送给好友</p>
          </div>
        </div>
        <div class="step">
          <div class="step-num">2</div>
          <div class="step-text">
            <strong>好友注册</strong>
            <p>好友通过你的链接注册或填写你的邀请码</p>
          </div>
        </div>
        <div class="step">
          <div class="step-num">3</div>
          <div class="step-text">
            <strong>获得奖励</strong>
            <p>每成功邀请一人，你将获得 <n-tag type="success" size="small" :bordered="false">500 Token</n-tag> 奖励</p>
          </div>
        </div>
      </div>
    </div>
  </AppLayout>
</template>

<style scoped>
.page-header { margin-bottom: 24px; }
.page-title { font-size: 24px; font-weight: 700; margin: 0; }
.page-subtitle { margin: 4px 0 0; color: var(--n-text-color-3); font-size: 14px; }

.invite-grid {
  display: grid; grid-template-columns: 1fr 1fr; gap: 16px; margin-bottom: 32px;
}
.invite-card {
  border-radius: 14px; padding: 8px;
}
.invite-card.primary { border-color: rgba(99,102,241,.25); background: rgba(99,102,241,.02); }
.card-label { font-size: 13px; font-weight: 600; color: var(--n-text-color-2); margin-bottom: 12px; }
.invite-url-box {
  background: var(--n-color-embedded); padding: 14px; border-radius: 10px;
}
.invite-url { font-size: 13px; word-break: break-all; }

.aff-code {
  font-size: 32px; font-weight: 800; letter-spacing: 6px; text-align: center;
  background: linear-gradient(135deg, #6366f1, #8b5cf6);
  -webkit-background-clip: text; -webkit-text-fill-color: transparent;
  padding: 12px 0;
}

.stats-card {
  display: flex; justify-content: space-around; align-items: center; padding: 24px;
  grid-column: 1 / -1;
}
.stat-item { text-align: center; }
.stat-n { font-size: 32px; font-weight: 700; color: #1e293b; }
.stat-l { font-size: 13px; color: #94a3b8; margin-top: 4px; }

.how-it-works { max-width: 600px; }
.how-it-works h3 { font-size: 18px; font-weight: 600; margin: 0 0 20px; }
.steps { display: flex; flex-direction: column; gap: 16px; }
.step { display: flex; gap: 16px; align-items: flex-start; }
.step-num {
  width: 36px; height: 36px; min-width: 36px; border-radius: 50%;
  background: linear-gradient(135deg, #6366f1, #8b5cf6);
  color: #fff; font-weight: 700; font-size: 16px;
  display: flex; align-items: center; justify-content: center;
}
.step-text strong { font-size: 15px; color: #1e293b; }
.step-text p { margin: 4px 0 0; font-size: 13px; color: #94a3b8; }
</style>
