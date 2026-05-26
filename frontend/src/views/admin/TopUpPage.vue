<script setup lang="ts">
import { ref, onMounted, h } from 'vue'
import AppLayout from '../../components/layout/AppLayout.vue'
import { NButton, NDataTable, NModal, NInput, NCard, NSpace, NTag, useMessage, NInputNumber, NSelect } from 'naive-ui'
import client from '../../api/client'

interface TopUp {
  id: number; userId: number; amount: number; money: number
  tradeNo: string; paymentMethod: string; status: string
  createAt: number; completeAt: number
}

const message = useMessage()
const topUps = ref<TopUp[]>([])
const total = ref(0)
const page = ref(1)
const loading = ref(false)
const showAdd = ref(false)
const addForm = ref({ userId: null as number | null, amount: 1000 })
const adding = ref(false)

const columns = [
  { title: 'ID', key: 'id', width: 70 },
  { title: '用户ID', key: 'userId', width: 80 },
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
    title: '创建时间', key: 'createAt', width: 160,
    render(row: TopUp) { return new Date(row.createAt).toLocaleString() },
  },
  {
    title: '完成时间', key: 'completeAt', width: 160,
    render(row: TopUp) { return row.completeAt ? new Date(row.completeAt).toLocaleString() : '-' },
  },
]

onMounted(fetchTopUps)

async function fetchTopUps() {
  loading.value = true
  try {
    const { data } = await client.get(`/api/topup?page=${page.value}&size=20`)
    if (data.success) { topUps.value = data.data.content; total.value = data.data.totalElements }
  } finally { loading.value = false }
}

async function handleAddQuota() {
  if (!addForm.value.userId || !addForm.value.amount) {
    message.warning('请填写用户ID和金额')
    return
  }
  adding.value = true
  try {
    const { data } = await client.post('/api/topup', addForm.value)
    if (data.success) {
      message.success(`成功为用户添加 ${addForm.value.amount} 额度`)
      showAdd.value = false
      addForm.value = { userId: null, amount: 1000 }
      fetchTopUps()
    } else {
      message.error(data.message)
    }
  } finally { adding.value = false }
}

function onPageChange(p: number) { page.value = p; fetchTopUps() }
</script>

<template>
  <AppLayout>
    <div class="page-header">
      <div>
        <h1 class="page-title">充值记录</h1>
        <p class="page-subtitle">管理用户充值和手动加减额度</p>
      </div>
      <n-button type="primary" @click="showAdd = true" size="large" style="font-weight:600">
        手动充值
      </n-button>
    </div>

    <n-card :bordered="true" class="content-card">
      <n-dataTable :columns="columns" :data="topUps" :loading="loading"
        :pagination="{ page: page, pageSize: 20, itemCount: total, onChange: onPageChange }"
        :bordered="false" size="small" />
    </n-card>

    <n-modal v-model:show="showAdd" title="手动充值" preset="card" style="width:420px">
      <n-space vertical size="large">
        <n-input-number v-model:value="addForm.userId" placeholder="用户ID" style="width:100%">
          <template #prefix>UID</template>
        </n-input-number>
        <n-input-number v-model:value="addForm.amount" :min="1" placeholder="充值额度" style="width:100%">
          <template #suffix>Token</template>
        </n-input-number>
        <n-button type="primary" block @click="handleAddQuota" size="large" :loading="adding">
          确认充值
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
