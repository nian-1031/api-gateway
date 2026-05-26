<script setup lang="ts">
import { ref, onMounted, h } from 'vue'
import { useRouter } from 'vue-router'
import AppLayout from '../../components/layout/AppLayout.vue'
import { NDataTable, NTag, NPopover, NCard, NGrid, NGi, NButton } from 'naive-ui'
import { useAuthStore } from '../../stores/auth'
import client from '../../api/client'

interface Log {
  id: number; userId: number; type: number; content: string
  username: string; tokenName: string; modelName: string
  quota: number; promptTokens: number; completionTokens: number
  useTime: number; isStream: boolean; channelId: number
  channelName: string; group: string; ip: string; requestId: string
  createdAt: number
}

const router = useRouter()
const auth = useAuthStore()
const logs = ref<Log[]>([])
const total = ref(0)
const page = ref(1)
const loading = ref(false)
const stats = ref({ totalLogs: 0, totalQuota: 0 })

const typeLabels: Record<number, { text: string; type: 'default' | 'info' | 'success' | 'warning' | 'error' }> = {
  0: { text: '未知', type: 'default' },
  1: { text: '充值', type: 'success' },
  2: { text: '消费', type: 'warning' },
  3: { text: '管理', type: 'info' },
  4: { text: '系统', type: 'info' },
  5: { text: '错误', type: 'error' },
  6: { text: '退款', type: 'success' },
}

const columns = [
  {
    title: '用户', key: 'username', width: 100,
    render(row: Log) { return h('span', { style: { fontWeight: 500 } }, row.username) },
  },
  {
    title: '类型', key: 'type', width: 75,
    render(row: Log) {
      const t = typeLabels[row.type] ?? typeLabels[0]
      return h(NTag, { type: t.type, size: 'small', bordered: false }, { default: () => t.text })
    },
  },
  {
    title: '模型', key: 'modelName', width: 140,
    render(row: Log) { return row.modelName || '-' },
  },
  {
    title: '内容', key: 'content', ellipsis: { tooltip: true }, width: 220,
    render(row: Log) {
      if (!row.content) return '-'
      return h(NPopover, { trigger: 'hover', style: { maxWidth: '450px' } }, {
        trigger: () => h('span', { style: { cursor: 'pointer', fontSize: '13px' } }, row.content.length > 60 ? row.content.slice(0, 60) + '...' : row.content),
        default: () => h('pre', { style: { whiteSpace: 'pre-wrap', wordBreak: 'break-all', fontSize: '12px', margin: 0, maxHeight: '300px', overflowY: 'auto' } }, row.content),
      })
    },
  },
  { title: '消耗', key: 'quota', width: 80 },
  {
    title: 'Token 明细', key: 'tokens', width: 130,
    render(row: Log) {
      return h('span', { style: { fontSize: '12px', color: 'var(--n-text-color-3)' } },
        `提示 ${row.promptTokens}  |  完成 ${row.completionTokens}`)
    },
  },
  { title: '耗时', key: 'useTime', width: 60, render(row: Log) { return `${row.useTime}ms` } },
  { title: '渠道', key: 'channelName', width: 90 },
  {
    title: '时间', key: 'createdAt', width: 160,
    render(row: Log) { return new Date(row.createdAt).toLocaleString() },
  },
  {
    title: '', key: 'actions', width: 70,
    render(row: Log) {
      return h(NButton, { size: 'tiny', quaternary: true, type: 'primary', onClick: () => router.push(`/logs/${row.id}`) }, { default: () => '详情' })
    },
  },
]

onMounted(() => { fetchLogs(); fetchStats() })

async function fetchLogs() {
  loading.value = true
  try {
    const url = auth.isAdmin ? `/api/log?page=${page.value}&size=20` : `/api/log/self?page=${page.value}&size=20`
    const { data } = await client.get(url)
    if (data.success) { logs.value = data.data.content; total.value = data.data.totalElements }
  } finally { loading.value = false }
}

async function fetchStats() {
  const { data } = await client.get('/api/log/stats')
  if (data.success) stats.value = data.data
}

function onPageChange(p: number) { page.value = p; fetchLogs() }
</script>

<template>
  <AppLayout>
    <div class="page-header">
      <div>
        <h1 class="page-title">请求日志</h1>
        <p class="page-subtitle">查看所有 API 调用记录和 Token 消耗明细</p>
      </div>
    </div>

    <!-- Quick stats -->
    <n-grid :cols="2" :x-gap="16" style="margin-bottom:20px">
      <n-gi>
        <n-card size="small" :bordered="true" class="stat-mini">
          <div class="stat-mini-label">总请求数</div>
          <div class="stat-mini-value">{{ stats.totalLogs.toLocaleString() }}</div>
        </n-card>
      </n-gi>
      <n-gi>
        <n-card size="small" :bordered="true" class="stat-mini">
          <div class="stat-mini-label">总消耗</div>
          <div class="stat-mini-value">{{ stats.totalQuota.toLocaleString() }}</div>
        </n-card>
      </n-gi>
    </n-grid>

    <n-card :bordered="true" class="content-card">
      <n-dataTable :columns="columns" :data="logs" :loading="loading"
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
.stat-mini { border-radius: 10px; }
.stat-mini-label { font-size: 13px; color: var(--n-text-color-3); }
.stat-mini-value { font-size: 22px; font-weight: 700; margin-top: 4px; }
</style>
