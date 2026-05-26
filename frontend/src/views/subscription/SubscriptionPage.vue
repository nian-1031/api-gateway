<script setup lang="ts">
import { ref, onMounted, h } from 'vue'
import AppLayout from '../../components/layout/AppLayout.vue'
import { NButton, NCard, NTag, NSpace, useMessage, NGrid, NGi, NIcon } from 'naive-ui'
import { CheckmarkCircleOutline } from '@vicons/ionicons5'
import client from '../../api/client'

interface Plan {
  id: number; name: string; description: string; price: number
  quota: number; duration: string; resetPeriod: string; status: number
}

interface Sub {
  id: number; userId: number; planId: number; status: string
  startAt: number; expiredAt: number; quotaUsed: number
}

const message = useMessage()
const plans = ref<Plan[]>([])
const mySub = ref<Sub | null>(null)
const myPlan = ref<Plan | null>(null)
const subscribing = ref(false)

onMounted(() => { fetchPlans(); fetchMySub() })

async function fetchPlans() {
  try {
    const { data } = await client.get('/api/subscription/plans')
    if (data.success) plans.value = data.data
  } catch { /* plans unavailable */ }
}

async function fetchMySub() {
  try {
    const { data } = await client.get('/api/subscription/my')
    if (data.success) {
      mySub.value = data.data?.subscription ?? null
      myPlan.value = data.data?.plan ?? null
    }
  } catch { /* not logged in or no subscription */ }
}

async function subscribe(planId: number) {
  subscribing.value = true
  try {
    const { data } = await client.post('/api/subscription/subscribe', { planId })
    if (data.success) {
      message.success('订阅成功！额度已到账')
      mySub.value = data.data.subscription
      myPlan.value = data.data.plan
    } else {
      message.error(data.message)
    }
  } catch { message.error('订阅失败') }
  finally { subscribing.value = false }
}

function formatDate(ts: number) {
  return ts > 0 ? new Date(ts).toLocaleDateString() : '永久'
}

const periodLabel: Record<string, string> = {
  year: '年', month: '月', day: '天',
}
const resetLabel: Record<string, string> = {
  never: '不重置', daily: '每天', weekly: '每周', monthly: '每月',
}
</script>

<template>
  <AppLayout>
    <div class="page-header">
      <div>
        <h1 class="page-title">订阅管理</h1>
        <p class="page-subtitle">选择适合你的套餐，享受更高效的 AI 接入服务</p>
      </div>
    </div>

    <!-- Current subscription -->
    <n-card v-if="myPlan && mySub" :bordered="true" class="current-card">
      <div class="current-badge">当前套餐</div>
      <div class="current-plan-name">{{ myPlan.name }}</div>
      <div class="current-detail">
        <span>{{ myPlan.quota.toLocaleString() }} Token / {{ periodLabel[myPlan.duration] || myPlan.duration }}</span>
        <span class="detail-divider">·</span>
        <span>{{ resetLabel[myPlan.resetPeriod] || myPlan.resetPeriod }}重置</span>
        <span class="detail-divider">·</span>
        <span>到期 {{ formatDate(mySub.expiredAt) }}</span>
        <span class="detail-divider">·</span>
        <NTag type="success" size="small" :bordered="false">生效中</NTag>
      </div>
    </n-card>

    <!-- Plans grid -->
    <div class="plans-grid">
      <div v-for="p in plans" :key="p.id" class="plan-card" :class="{ active: myPlan?.id === p.id }">
        <div v-if="myPlan?.id === p.id" class="plan-badge">当前套餐</div>
        <div class="plan-name">{{ p.name }}</div>
        <div class="plan-price">
          <span class="pp-symbol">¥</span>
          <span class="pp-num">{{ p.price }}</span>
          <span class="pp-unit">/{{ periodLabel[p.duration] }}</span>
        </div>
        <div class="plan-quota">
          <span class="pq-n">{{ p.quota.toLocaleString() }}</span>
          <span class="pq-l"> Token / {{ periodLabel[p.duration] }}</span>
        </div>
        <p class="plan-desc">{{ p.description }}</p>
        <ul class="plan-features">
          <li><n-icon size="14" color="#6366f1"><CheckmarkCircleOutline /></n-icon> 所有 AI 模型接入</li>
          <li><n-icon size="14" color="#6366f1"><CheckmarkCircleOutline /></n-icon> {{ resetLabel[p.resetPeriod] }}额度重置</li>
          <li><n-icon size="14" color="#6366f1"><CheckmarkCircleOutline /></n-icon> Playground 在线调试</li>
        </ul>
        <n-button
          :type="myPlan?.id === p.id ? 'default' : 'primary'"
          block size="large"
          :disabled="myPlan?.id === p.id"
          :loading="subscribing"
          @click="subscribe(p.id)"
          class="plan-btn"
        >
          {{ myPlan?.id === p.id ? '当前套餐' : (p.price === 0 ? '免费订阅' : '立即订阅') }}
        </n-button>
      </div>
    </div>
  </AppLayout>
</template>

<style scoped>
.page-header { margin-bottom: 24px; }
.page-title { font-size: 24px; font-weight: 700; margin: 0; }
.page-subtitle { margin: 4px 0 0; color: var(--n-text-color-3); font-size: 14px; }

.current-card {
  border-radius: 14px; margin-bottom: 32px;
  background: linear-gradient(135deg, rgba(99,102,241,.04), rgba(139,92,246,.04));
  border-color: rgba(99,102,241,.15);
  position: relative;
}
.current-badge {
  position: absolute; top: 16px; right: 16px;
  padding: 2px 12px; border-radius: 10px; font-size: 12px; font-weight: 600;
  background: #6366f1; color: #fff;
}
.current-plan-name { font-size: 22px; font-weight: 700; margin-bottom: 8px; }
.current-detail { display: flex; align-items: center; gap: 6px; font-size: 14px; color: #64748b; }
.detail-divider { color: #c0c8d4; }

.plans-grid {
  display: grid; grid-template-columns: repeat(auto-fill, minmax(280px, 1fr)); gap: 20px;
}
.plan-card {
  padding: 32px 24px; border-radius: 16px; border: 1px solid #f1f5f9;
  background: #fff; text-align: center; position: relative;
  transition: all .2s ease;
}
.plan-card:hover { border-color: #e2e8f0; box-shadow: 0 8px 30px rgba(0,0,0,.04); }
.plan-card.active { border-color: #6366f1; box-shadow: 0 8px 40px rgba(99,102,241,.1); }
.plan-badge {
  position: absolute; top: -10px; left: 50%; transform: translateX(-50%);
  padding: 2px 14px; border-radius: 10px; font-size: 11px; font-weight: 600;
  background: #6366f1; color: #fff;
}
.plan-name { font-size: 20px; font-weight: 600; margin-bottom: 16px; }
.plan-price { margin-bottom: 8px; }
.pp-symbol { font-size: 20px; font-weight: 500; color: #64748b; vertical-align: top; }
.pp-num { font-size: 44px; font-weight: 800; color: #0f172a; line-height: 1; }
.pp-unit { font-size: 14px; color: #94a3b8; }
.plan-quota { margin-bottom: 12px; }
.pq-n { font-size: 18px; font-weight: 700; color: #6366f1; }
.pq-l { font-size: 13px; color: #94a3b8; }
.plan-desc { font-size: 13px; color: #94a3b8; margin: 0 0 20px; }
.plan-features {
  list-style: none; margin: 0 0 24px; padding: 16px 0 0;
  text-align: left; border-top: 1px solid #f1f5f9;
}
.plan-features li {
  display: flex; align-items: center; gap: 8px;
  font-size: 13px; color: #475569; padding: 3px 0;
}
.plan-btn { font-weight: 600; border-radius: 10px; }
</style>
