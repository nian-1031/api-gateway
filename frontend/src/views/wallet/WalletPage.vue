<script setup lang="ts">
import { ref, onMounted, h } from 'vue'
import { useRouter } from 'vue-router'
import AppLayout from '../../components/layout/AppLayout.vue'
import { NDataTable, NCard, NTag, NGrid, NGi, NStatistic, NButton } from 'naive-ui'
import { useAuthStore } from '../../stores/auth'
import client from '../../api/client'

const router = useRouter()

interface TopUp {
  id: number; amount: number; money: number
  tradeNo: string; paymentMethod: string; status: string
  createAt: number; completeAt: number
}

const auth = useAuthStore()
const topUps = ref<TopUp[]>([])
const total = ref(0)
const page = ref(1)
const loading = ref(false)

const columns = [
  {
    title: '金额', key: 'amount', width: 120,
    render(row: TopUp) {
      return h('span', { style: { fontWeight: 600, color: 'var(--n-color-success)' } },
        '+' + row.amount.toLocaleString())
    },
  },
  {
    title: '支付金额', key: 'money', width: 100,
    render(row: TopUp) { return row.money > 0 ? `¥${row.money}` : '-' },
  },
  {
    title: '方式', key: 'paymentMethod', width: 80,
    render(row: TopUp) {
      return h(NTag, { size: 'small', bordered: false }, { default: () => row.paymentMethod })
    },
  },
  {
    title: '状态', key: 'status', width: 80,
    render(row: TopUp) {
      const m: Record<string, { t: string; c: 'success' | 'warning' | 'error' | 'default' }> = {
        completed: { t: '已完成', c: 'success' },
        pending: { t: '处理中', c: 'warning' },
        failed: { t: '失败', c: 'error' },
      }
      const s = m[row.status] ?? { t: row.status, c: 'default' as const }
      return h(NTag, { type: s.c, size: 'small', bordered: false }, { default: () => s.t })
    },
  },
  {
    title: '交易号', key: 'tradeNo', width: 160, ellipsis: { tooltip: true },
  },
  {
    title: '时间', key: 'createAt', width: 160,
    render(row: TopUp) { return new Date(row.createAt).toLocaleString() },
  },
]

onMounted(fetchTopUps)

async function fetchTopUps() {
  loading.value = true
  try {
    const { data } = await client.get(`/api/topup/self?page=${page.value}&size=20`)
    if (data.success) { topUps.value = data.data.content; total.value = data.data.totalElements }
  } finally { loading.value = false }
}

function onPageChange(p: number) { page.value = p; fetchTopUps() }
</script>

<template>
  <AppLayout>
    <div class="page-header">
      <div>
        <h1 class="page-title">我的钱包</h1>
        <p class="page-subtitle">查看充值记录和额度明细</p>
      </div>
      <n-button type="primary" size="large" @click="router.push('/wallet/checkout')" style="font-weight:600">
        立即充值
      </n-button>
    </div>

    <!-- Balance Cards -->
    <n-grid :cols="3" :x-gap="20" :y-gap="20" style="margin-bottom:24px">
      <n-gi>
        <n-card :bordered="true" size="small" class="stat-card">
          <div class="stat-label">当前额度</div>
          <div class="stat-value">{{ (auth.user?.quota ?? 0).toLocaleString() }}</div>
        </n-card>
      </n-gi>
      <n-gi>
        <n-card :bordered="true" size="small" class="stat-card">
          <div class="stat-label">已用额度</div>
          <div class="stat-value">{{ (auth.user?.usedQuota ?? 0).toLocaleString() }}</div>
        </n-card>
      </n-gi>
      <n-gi>
        <n-card :bordered="true" size="small" class="stat-card">
          <div class="stat-label">总调用次数</div>
          <div class="stat-value">{{ (auth.user?.requestCount ?? 0).toLocaleString() }}</div>
        </n-card>
      </n-gi>
    </n-grid>

    <!-- History -->
    <n-card title="充值记录" :bordered="true" class="content-card">
      <n-dataTable :columns="columns" :data="topUps" :loading="loading"
        :pagination="{ page: page, pageSize: 20, itemCount: total, onChange: onPageChange }"
        :bordered="false" size="small" />
    </n-card>
  </AppLayout>
</template>

<style scoped>
.page-header { display: flex; justify-content: space-between; align-items: flex-start; margin-bottom: 24px; }
.page-title { font-size: 24px; font-weight: 700; margin: 0; }
.page-subtitle { margin: 4px 0 0; color: var(--n-text-color-3); font-size: 14px; }
.content-card { border-radius: 12px; }
.stat-card { border-radius: 12px; }
.stat-label { font-size: 13px; color: var(--n-text-color-3); margin-bottom: 4px; }
.stat-value { font-size: 24px; font-weight: 700; }
</style>
