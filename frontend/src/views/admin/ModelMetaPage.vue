<script setup lang="ts">
import { ref, onMounted, h } from 'vue'
import AppLayout from '../../components/layout/AppLayout.vue'
import { NButton, NDataTable, NModal, NInput, NCard, NSpace, NSelect, NTag, useMessage, NInputNumber, NSwitch } from 'naive-ui'
import client from '../../api/client'

interface ModelMeta {
  id: number; name: string; displayName: string; icon: string
  description: string; type: string; promptPrice: number; completionPrice: number
  enabled: number; sortOrder: number
}

const message = useMessage()
const models = ref<ModelMeta[]>([])
const loading = ref(false)
const showEdit = ref(false)
const editModel = ref<any>({})
const saving = ref(false)
const isCreate = ref(false)

const typeOptions = [
  { label: '文字 (text)', value: 'text' },
  { label: '图片 (image)', value: 'image' },
  { label: '音频 (audio)', value: 'audio' },
  { label: '视频 (video)', value: 'video' },
]

const columns = [
  {
    title: '图标', key: 'icon', width: 60,
    render(row: ModelMeta) { return h('span', { style: { fontSize: '20px' } }, row.icon || '📦') },
  },
  { title: '标识', key: 'name', width: 160 },
  {
    title: '显示名', key: 'displayName', width: 160,
    render(row: ModelMeta) { return h('span', { style: { fontWeight: 500 } }, row.displayName) },
  },
  {
    title: '类型', key: 'type', width: 80,
    render(row: ModelMeta) {
      return h(NTag, { size: 'small', bordered: false }, { default: () => row.type })
    },
  },
  {
    title: '提示价格', key: 'promptPrice', width: 90,
    render(row: ModelMeta) { return `$${row.promptPrice}` },
  },
  {
    title: '完成价格', key: 'completionPrice', width: 90,
    render(row: ModelMeta) { return `$${row.completionPrice}` },
  },
  {
    title: '状态', key: 'enabled', width: 70,
    render(row: ModelMeta) {
      return row.enabled === 1
        ? h(NTag, { type: 'success', size: 'small', bordered: false }, { default: () => '启用' })
        : h(NTag, { type: 'error', size: 'small', bordered: false }, { default: () => '禁用' })
    },
  },
  {
    title: '排序', key: 'sortOrder', width: 70,
  },
  {
    title: '', key: 'actions', width: 120,
    render(row: ModelMeta) {
      return h(NSpace, { size: 'small' }, {
        default: () => [
          h(NButton, { size: 'tiny', onClick: () => openEdit(row) }, { default: () => '编辑' }),
          h(NButton, { size: 'tiny', type: 'error', text: true, onClick: () => deleteModel(row.id) }, { default: () => '删除' }),
        ],
      })
    },
  },
]

onMounted(fetchModels)

async function fetchModels() {
  loading.value = true
  try {
    const { data } = await client.get('/api/model')
    if (data.success) models.value = data.data
  } finally { loading.value = false }
}

function openEdit(model?: ModelMeta) {
  if (model) {
    editModel.value = { ...model }
    isCreate.value = false
  } else {
    editModel.value = { name: '', displayName: '', icon: '', description: '', type: 'text', promptPrice: 1, completionPrice: 1, enabled: 1, sortOrder: 0 }
    isCreate.value = true
  }
  showEdit.value = true
}

async function saveModel() {
  saving.value = true
  try {
    const payload = {
      ...editModel.value,
      promptPrice: Number(editModel.value.promptPrice),
      completionPrice: Number(editModel.value.completionPrice),
      sortOrder: Number(editModel.value.sortOrder),
    }
    let resp
    if (isCreate.value) {
      resp = await client.post('/api/model', payload)
    } else {
      resp = await client.put(`/api/model/${editModel.value.id}`, payload)
    }
    if (resp.data.success) {
      message.success(isCreate.value ? '模型已创建' : '模型已更新')
      showEdit.value = false
      fetchModels()
    } else {
      message.error(resp.data.message)
    }
  } finally { saving.value = false }
}

async function deleteModel(id: number) {
  const { data } = await client.delete(`/api/model/${id}`)
  if (data.success) { message.success('已删除'); fetchModels() }
  else message.error(data.message)
}
</script>

<template>
  <AppLayout>
    <div class="page-header">
      <div>
        <h1 class="page-title">模型元数据</h1>
        <p class="page-subtitle">管理 AI 模型的展示信息、定价和排序</p>
      </div>
      <n-button type="primary" @click="openEdit()" size="large" style="font-weight:600">
        添加模型
      </n-button>
    </div>

    <n-card :bordered="true" class="content-card">
      <n-dataTable :columns="columns" :data="models" :loading="loading" :bordered="false" size="small" />
    </n-card>

    <n-modal v-model:show="showEdit" :title="isCreate ? '添加模型' : '编辑模型'" preset="card" style="width:500px">
      <n-space vertical size="large">
        <n-input v-model:value="editModel.name" placeholder="模型标识 (如 gpt-4o)" />
        <n-input v-model:value="editModel.displayName" placeholder="显示名称 (如 GPT-4o)" />
        <n-input v-model:value="editModel.icon" placeholder="图标 (emoji 或 URL)" />
        <n-input v-model:value="editModel.description" placeholder="模型描述" type="textarea" :rows="3" />
        <n-select v-model:value="editModel.type" :options="typeOptions" placeholder="模型类型" />
        <n-space>
          <n-input-number v-model:value="editModel.promptPrice" placeholder="提示词价格" style="flex:1">
            <template #suffix>/1k tokens</template>
          </n-input-number>
          <n-input-number v-model:value="editModel.completionPrice" placeholder="完成价格" style="flex:1">
            <template #suffix>/1k tokens</template>
          </n-input-number>
        </n-space>
        <n-space align="center" justify="space-between">
          <span>启用</span>
          <n-switch :value="editModel.enabled === 1" @update:value="(v: boolean) => editModel.enabled = v ? 1 : 0" />
        </n-space>
        <n-input-number v-model:value="editModel.sortOrder" placeholder="排序 (越大越靠前)" style="width:100%" />
        <n-button type="primary" block @click="saveModel" size="large" :loading="saving">
          {{ isCreate ? '创建模型' : '保存修改' }}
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
