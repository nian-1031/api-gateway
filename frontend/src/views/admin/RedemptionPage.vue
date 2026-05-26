<script setup lang="ts">
import { ref, onMounted, h } from 'vue'
import AppLayout from '../../components/layout/AppLayout.vue'
import { NButton, NDataTable, NModal, NInput, NCard, NSpace, NTag, useMessage, NInputNumber } from 'naive-ui'
import client from '../../api/client'

interface Redemption {
  id: number; key: string; name: string; status: number; quota: number
  createdAt: number; redeemedAt: number; usedUserId: number; expiredAt: number
}

const message = useMessage()
const codes = ref<Redemption[]>([])
const total = ref(0)
const page = ref(1)
const loading = ref(false)
const showGenerate = ref(false)
const genCount = ref(10)
const genQuota = ref(100)
const genName = ref('兑换码')
const generating = ref(false)

const columns = [
  { title: 'ID', key: 'id', width: 70 },
  { title: '名称', key: 'name', width: 120 },
  {
    title: '兑换码', key: 'key', width: 180, ellipsis: { tooltip: true },
    render(row: Redemption) {
      return h('code', { style: { fontSize: '12px', background: 'var(--n-color-embedded)', padding: '2px 6px', borderRadius: 4 } }, row.key)
    },
  },
  {
    title: '状态', key: 'status', width: 80,
    render(row: Redemption) {
      const m: Record<number, { t: string; c: 'success' | 'warning' | 'error' | 'default' }> = {
        1: { t: '可用', c: 'success' },
        2: { t: '已使用', c: 'warning' },
        3: { t: '已过期', c: 'error' },
      }
      const s = m[row.status] ?? { t: '未知', c: 'default' as const }
      return h(NTag, { type: s.c, size: 'small', bordered: false }, { default: () => s.t })
    },
  },
  { title: '额度', key: 'quota', width: 80 },
  {
    title: '创建时间', key: 'createdAt', width: 160,
    render(row: Redemption) { return new Date(row.createdAt).toLocaleString() },
  },
  {
    title: '使用时间', key: 'redeemedAt', width: 160,
    render(row: Redemption) { return row.redeemedAt ? new Date(row.redeemedAt).toLocaleString() : '-' },
  },
  {
    title: '', key: 'actions', width: 60,
    render(row: Redemption) {
      return h(NButton, { size: 'tiny', type: 'error', text: true, onClick: () => deleteCode(row.id) }, { default: () => '删除' })
    },
  },
]

onMounted(fetchCodes)

async function fetchCodes() {
  loading.value = true
  try {
    const { data } = await client.get(`/api/redemption?page=${page.value}&size=20`)
    if (data.success) { codes.value = data.data.content; total.value = data.data.totalElements }
  } finally { loading.value = false }
}

async function generate() {
  generating.value = true
  try {
    const { data } = await client.post('/api/redemption/generate', {
      count: genCount.value,
      quota: genQuota.value,
      name: genName.value,
    })
    if (data.success) {
      message.success(`成功生成 ${data.data.length} 个兑换码`)
      showGenerate.value = false
      fetchCodes()
    }
  } finally { generating.value = false }
}

async function deleteCode(id: number) {
  await client.delete(`/api/redemption/${id}`)
  message.success('已删除')
  fetchCodes()
}

function onPageChange(p: number) { page.value = p; fetchCodes() }
</script>

<template>
  <AppLayout>
    <div class="page-header">
      <div>
        <h1 class="page-title">兑换码管理</h1>
        <p class="page-subtitle">生成和管理兑换码，用户可用于兑换额度</p>
      </div>
      <n-button type="primary" @click="showGenerate = true" size="large" style="font-weight:600">
        生成兑换码
      </n-button>
    </div>

    <n-card :bordered="true" class="content-card">
      <n-dataTable :columns="columns" :data="codes" :loading="loading"
        :pagination="{ page: page, pageSize: 20, itemCount: total, onChange: onPageChange }"
        :bordered="false" size="small" />
    </n-card>

    <n-modal v-model:show="showGenerate" title="生成兑换码" preset="card" style="width:460px">
      <n-space vertical size="large">
        <n-input v-model:value="genName" placeholder="兑换码名称" size="large" />
        <n-input-number v-model:value="genCount" :min="1" :max="1000" placeholder="生成数量" size="large" style="width:100%" />
        <n-input-number v-model:value="genQuota" :min="1" placeholder="单个额度" size="large" style="width:100%" />
        <n-button type="primary" block @click="generate" size="large" :loading="generating">
          生成 {{ genCount }} 个兑换码
        </n-button>
      </n-space>
    </n-modal>
  </AppLayout>
</template>

<style scoped>
.page-header { display: flex; justify-content: space-between; align-items: flex-start; margin-bottom: 24px; }
.page-title { font-size: 24px; font-weight: 700; margin: 0; }
.page-subtitle { margin: 4px 0 0; color: var(--n-text-color-3); font-size: 14px; }
.content-card { border-radius: 12px; }
</style>
