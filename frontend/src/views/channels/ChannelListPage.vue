<script setup lang="ts">
import { ref, onMounted, h } from 'vue'
import AppLayout from '../../components/layout/AppLayout.vue'
import { NButton, NDataTable, NModal, NInput, NCard, NSpace, NSelect, NTag, NInputNumber, useMessage } from 'naive-ui'
import client from '../../api/client'

interface Channel {
  id: number; type: number; name: string; status: number
  baseUrl: string; key: string; models: string; weight: number
  usedQuota: number; responseTime: number
}

const message = useMessage()
const channels = ref<Channel[]>([])
const loading = ref(false)
const showCreate = ref(false)
const creating = ref(false)
const newChannel = ref({ name: '', type: 1, baseUrl: '', key: '', models: '', weight: 1 })

const channelTypes = [
  { label: 'OpenAI', value: 1 },
  { label: 'Claude (Anthropic)', value: 14 },
  { label: 'Gemini (Google)', value: 24 },
  { label: 'DeepSeek', value: 43 },
  { label: 'Ollama (本地)', value: 4 },
]

const typeLabels: Record<number, string> = { 1: 'OpenAI', 14: 'Claude', 24: 'Gemini', 43: 'DeepSeek', 4: 'Ollama' }

const columns = [
  {
    title: '名称', key: 'name', width: 160,
    render(row: Channel) { return h('span', { style: { fontWeight: 500 } }, row.name) },
  },
  {
    title: '供应商', key: 'type', width: 100,
    render(row: Channel) {
      return h(NTag, { size: 'small', bordered: false }, { default: () => typeLabels[row.type] ?? `类型${row.type}` })
    },
  },
  { title: '接口地址', key: 'baseUrl', ellipsis: { tooltip: true }, width: 240 },
  {
    title: '状态', key: 'status', width: 80,
    render(row: Channel) {
      return row.status === 1
        ? h(NTag, { type: 'success', size: 'small', bordered: false }, { default: () => '启用' })
        : h(NTag, { type: 'error', size: 'small', bordered: false }, { default: () => '禁用' })
    },
  },
  { title: '权重', key: 'weight', width: 70 },
  { title: '已用额度', key: 'usedQuota', width: 110 },
  {
    title: '', key: 'actions', width: 60,
    render(row: Channel) {
      return h(NButton, { size: 'tiny', type: 'error', text: true, onClick: () => deleteChannel(row.id) }, { default: () => '删除' })
    },
  },
]

onMounted(fetchChannels)

async function fetchChannels() {
  loading.value = true
  try {
    const { data } = await client.get('/api/channel')
    if (data.success) channels.value = data.data
  } finally { loading.value = false }
}

async function createChannel() {
  creating.value = true
  try {
    const { data } = await client.post('/api/channel', newChannel.value)
    if (data.success) {
      message.success('渠道创建成功')
      showCreate.value = false
      newChannel.value = { name: '', type: 1, baseUrl: '', key: '', models: '', weight: 1 }
      fetchChannels()
    } else { message.error(data.message || '创建失败') }
  } finally { creating.value = false }
}

async function deleteChannel(id: number) {
  await client.delete(`/api/channel/${id}`)
  message.success('渠道已删除')
  fetchChannels()
}
</script>

<template>
  <AppLayout>
    <div class="page-header">
      <div>
        <h1 class="page-title">渠道管理</h1>
        <p class="page-subtitle">管理上游 AI 服务提供商，配置 API 端点和密钥</p>
      </div>
      <n-button type="primary" @click="showCreate = true" size="large" style="font-weight:600">
        添加渠道
      </n-button>
    </div>

    <n-card :bordered="true" class="content-card">
      <n-dataTable :columns="columns" :data="channels" :loading="loading" :bordered="false" size="small" />
    </n-card>

    <n-modal v-model:show="showCreate" title="添加渠道" preset="card" style="width:520px">
      <n-space vertical size="large">
        <n-input v-model:value="newChannel.name" placeholder="渠道名称" size="large" />
        <n-select v-model:value="newChannel.type" :options="channelTypes" placeholder="供应商类型" size="large" />
        <n-input v-model:value="newChannel.baseUrl" placeholder="接口地址 (https://api.openai.com)" />
        <n-input v-model:value="newChannel.key" placeholder="API Key" type="textarea" />
        <n-input v-model:value="newChannel.models" placeholder="模型列表（逗号分隔，留空=全部）" />
        <n-input-number v-model:value="newChannel.weight" placeholder="权重" :min="1" style="width:100%" />
        <n-button type="primary" block @click="createChannel" size="large" :loading="creating">确认添加</n-button>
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
