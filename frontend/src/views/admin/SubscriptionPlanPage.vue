<script setup lang="ts">
import { ref, onMounted, h } from 'vue'
import AppLayout from '../../components/layout/AppLayout.vue'
import { NButton, NDataTable, NModal, NInput, NCard, NSpace, NTag, useMessage, NInputNumber, NSelect } from 'naive-ui'
import client from '../../api/client'

interface Plan {
  id: number; name: string; description: string; price: number
  quota: number; duration: string; resetPeriod: string; status: number
}

const message = useMessage()
const plans = ref<Plan[]>([])
const loading = ref(false)
const showModal = ref(false)
const editPlan = ref<Plan | null>(null)
const saving = ref(false)
const form = ref({ name: '', description: '', price: 0, quota: 10000, duration: 'month', resetPeriod: 'monthly', status: 1 })

const durationOpts = [
  { label: '年', value: 'year' }, { label: '月', value: 'month' }, { label: '日', value: 'day' },
]
const resetOpts = [
  { label: '不重置', value: 'never' }, { label: '每天', value: 'daily' }, { label: '每周', value: 'weekly' }, { label: '每月', value: 'monthly' },
]

const columns = [
  { title: '名称', key: 'name', width: 120 },
  { title: '描述', key: 'description', width: 200, ellipsis: { tooltip: true } },
  { title: '价格', key: 'price', width: 80, render(r: Plan) { return `¥${r.price}` } },
  {
    title: '额度', key: 'quota', width: 100,
    render(r: Plan) { return r.quota.toLocaleString() },
  },
  { title: '周期', key: 'duration', width: 60 },
  { title: '重置', key: 'resetPeriod', width: 70 },
  {
    title: '状态', key: 'status', width: 70,
    render(r: Plan) {
      return h(NTag, { type: r.status === 1 ? 'success' : 'default', size: 'small', bordered: false }, { default: () => r.status === 1 ? '启用' : '禁用' })
    },
  },
  {
    title: '操作', key: 'actions', width: 120,
    render(r: Plan) {
      return h(NSpace, { size: 'small' }, {
        default: () => [
          h(NButton, { size: 'small', onClick: () => edit(r) }, { default: () => '编辑' }),
          h(NButton, { size: 'small', type: 'error', onClick: () => del(r.id) }, { default: () => '删除' }),
        ],
      })
    },
  },
]

onMounted(fetchPlans)

async function fetchPlans() {
  loading.value = true
  try {
    const { data } = await client.get('/api/subscription/admin/plans')
    if (data.success) plans.value = data.data
  } finally { loading.value = false }
}

function openAdd() {
  editPlan.value = null
  form.value = { name: '', description: '', price: 0, quota: 10000, duration: 'month', resetPeriod: 'monthly', status: 1 }
  showModal.value = true
}

function edit(p: Plan) {
  editPlan.value = p
  form.value = { ...p }
  showModal.value = true
}

async function handleSave() {
  if (!form.value.name) { message.warning('请填写套餐名称'); return }
  saving.value = true
  try {
    const payload = {
      ...form.value,
      price: parseFloat(form.value.price as any) || 0,
      quota: parseInt(form.value.quota as any) || 0,
    }
    if (editPlan.value) {
      await client.put(`/api/subscription/admin/plans/${editPlan.value.id}`, payload)
      message.success('套餐已更新')
    } else {
      await client.post('/api/subscription/admin/plans', payload)
      message.success('套餐已创建')
    }
    showModal.value = false
    fetchPlans()
  } catch {
    message.error('操作失败')
  } finally { saving.value = false }
}

async function del(id: number) {
  try {
    await client.delete(`/api/subscription/admin/plans/${id}`)
    message.success('已删除')
    fetchPlans()
  } catch { message.error('删除失败') }
}
</script>

<template>
  <AppLayout>
    <div class="page-header">
      <div>
        <h1 class="page-title">订阅套餐</h1>
        <p class="page-subtitle">管理用户订阅计划和套餐配置</p>
      </div>
      <n-button type="primary" @click="openAdd" size="large" style="font-weight:600">新增套餐</n-button>
    </div>

    <n-card :bordered="true" class="content-card">
      <n-dataTable :columns="columns" :data="plans" :loading="loading"
        :bordered="false" size="small" />
    </n-card>

    <n-modal v-model:show="showModal" :title="editPlan ? '编辑套餐' : '新增套餐'" preset="card" style="width:480px">
      <n-space vertical size="large">
        <n-input v-model:value="form.name" placeholder="套餐名称" />
        <n-input v-model:value="form.description" placeholder="描述" type="textarea" :rows="2" />
        <n-input-number v-model:value="form.price" :min="0" placeholder="价格" style="width:100%">
          <template #prefix>¥</template>
        </n-input-number>
        <n-input-number v-model:value="form.quota" :min="0" placeholder="每月额度" style="width:100%">
          <template #suffix>Token</template>
        </n-input-number>
        <n-select v-model:value="form.duration" :options="durationOpts" placeholder="订阅周期" />
        <n-select v-model:value="form.resetPeriod" :options="resetOpts" placeholder="额度重置周期" />
        <n-select v-model:value="form.status" :options="[{label:'启用',value:1},{label:'禁用',value:0}]" placeholder="状态" />
        <n-button type="primary" block @click="handleSave" size="large" :loading="saving">
          {{ editPlan ? '保存修改' : '创建套餐' }}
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
