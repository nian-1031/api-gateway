<script setup lang="ts">
import { ref, onMounted, h } from 'vue'
import AppLayout from '../../components/layout/AppLayout.vue'
import { NButton, NDataTable, NModal, NInput, NCard, NSpace, useMessage, NTag, NPopover, NInputNumber, NSwitch, NDivider } from 'naive-ui'
import client from '../../api/client'

interface Token {
  id: number; key: string; name: string; status: number
  remainQuota: number; usedQuota: number; expiredAt: number; accessedAt: number
  modelLimitsEnabled: boolean; modelLimits: string; allowIps: string
}

const message = useMessage()
const tokens = ref<Token[]>([])
const loading = ref(false)

// Create
const showCreate = ref(false)
const newName = ref('')
const newQuota = ref(10000)
const newModelLimitsEnabled = ref(false)
const newModelLimits = ref('')
const newAllowIps = ref('')
const creating = ref(false)

// Edit
const showEdit = ref(false)
const editing = ref(false)
const editForm = ref<Token | null>(null)

const columns = [
  {
    title: '名称', key: 'name', width: 160,
    render(row: Token) { return h('span', { style: { fontWeight: 500 } }, row.name) },
  },
  {
    title: '密钥', key: 'key', ellipsis: { tooltip: true }, width: 180,
    render(row: Token) {
      const masked = row.key ? row.key.substring(0, 10) + '••••••' : ''
      return h(NPopover, { trigger: 'hover', placement: 'bottom' }, {
        trigger: () => h('code', { class: 'key-badge' }, masked),
        default: () => h('div', { style: { padding: '8px', maxWidth: '320px' } }, [
          h('div', { style: { marginBottom: '8px', fontWeight: 600, fontSize: '13px' } }, '完整密钥'),
          h('code', { style: { fontSize: '12px', wordBreak: 'break-all', userSelect: 'all' } }, row.key),
        ]),
      })
    },
  },
  {
    title: '状态', key: 'status', width: 80,
    render(row: Token) {
      const m: Record<number, { t: string; c: 'success' | 'warning' | 'error' | 'default' }> = {
        1: { t: '正常', c: 'success' },
        2: { t: '已用尽', c: 'warning' },
        3: { t: '已过期', c: 'error' },
      }
      const s = m[row.status] ?? { t: '未知', c: 'default' as const }
      return h(NTag, { type: s.c, size: 'small', bordered: false }, { default: () => s.t })
    },
  },
  {
    title: '剩余配额', key: 'remainQuota', width: 100,
    render(row: Token) { return row.remainQuota.toLocaleString() },
  },
  {
    title: '模型限制', key: 'modelLimitsEnabled', width: 90,
    render(row: Token) {
      return row.modelLimitsEnabled
        ? h(NTag, { type: 'warning', size: 'small', bordered: false }, { default: () => '已限制' })
        : h('span', { style: { color: 'var(--n-text-color-3)', fontSize: '12px' } }, '无限制')
    },
  },
  {
    title: 'IP白名单', key: 'allowIps', width: 100,
    render(row: Token) {
      if (!row.allowIps) return h('span', { style: { color: 'var(--n-text-color-3)', fontSize: '12px' } }, '—')
      return row.allowIps.split(',').map((ip: string) =>
        h(NTag, { size: 'tiny', style: { margin: '1px 2px' }, bordered: false }, { default: () => ip.trim() })
      )
    },
  },
  {
    title: '', key: 'actions', width: 120,
    render(row: Token) {
      return h(NSpace, { size: 'tiny' }, {
        default: () => [
          h(NButton, { size: 'tiny', text: true, onClick: () => openEdit(row) }, { default: () => '编辑' }),
          h(NButton, { size: 'tiny', type: 'error', text: true, onClick: () => deleteToken(row.id) }, { default: () => '删除' }),
        ],
      })
    },
  },
]

onMounted(fetchTokens)

async function fetchTokens() {
  loading.value = true
  try {
    const { data } = await client.get('/api/token')
    if (data.success) tokens.value = data.data
  } finally { loading.value = false }
}

async function createToken() {
  creating.value = true
  try {
    const { data } = await client.post('/api/token', {
      name: newName.value || '默认密钥',
      remainQuota: newQuota.value,
      modelLimitsEnabled: newModelLimitsEnabled.value,
      modelLimits: newModelLimitsEnabled.value ? newModelLimits.value : '',
      allowIps: newAllowIps.value,
    })
    if (data.success) {
      message.success('密钥创建成功！请复制：' + data.data.key)
      showCreate.value = false
      newName.value = ''
      newQuota.value = 10000
      newModelLimitsEnabled.value = false
      newModelLimits.value = ''
      newAllowIps.value = ''
      fetchTokens()
    } else { message.error(data.message || '创建失败') }
  } finally { creating.value = false }
}

function openEdit(t: Token) {
  editForm.value = { ...t }
  showEdit.value = true
}

async function saveEdit() {
  if (!editForm.value) return
  editing.value = true
  try {
    await client.put('/api/token', {
      id: editForm.value.id,
      name: editForm.value.name,
      status: editForm.value.status,
      remainQuota: editForm.value.remainQuota,
      modelLimitsEnabled: editForm.value.modelLimitsEnabled,
      modelLimits: editForm.value.modelLimitsEnabled ? editForm.value.modelLimits : '',
      allowIps: editForm.value.allowIps,
    })
    message.success('密钥已更新')
    showEdit.value = false
    fetchTokens()
  } catch { message.error('更新失败') }
  finally { editing.value = false }
}

async function deleteToken(id: number) {
  await client.delete(`/api/token/${id}`)
  message.success('密钥已删除')
  fetchTokens()
}
</script>

<template>
  <AppLayout>
    <div class="page-header">
      <div>
        <h1 class="page-title">API 密钥</h1>
        <p class="page-subtitle">管理 API 访问令牌，每个密钥可独立配置模型限制和 IP 白名单</p>
      </div>
      <n-button type="primary" @click="showCreate = true" size="large" style="font-weight:600">
        创建密钥
      </n-button>
    </div>

    <n-card :bordered="true" class="content-card">
      <n-dataTable :columns="columns" :data="tokens" :loading="loading" :bordered="false" size="small" />
    </n-card>

    <!-- Create Modal -->
    <n-modal v-model:show="showCreate" title="创建 API 密钥" preset="card" style="width:480px">
      <n-space vertical size="medium">
        <n-input v-model:value="newName" placeholder="密钥名称（如：生产环境" size="large" />
        <n-input-number v-model:value="newQuota" placeholder="额度" :min="0" size="large" style="width:100%">
          <template #suffix>Token</template>
        </n-input-number>

        <n-divider />
        <div class="sec-title">模型限制</div>
        <div style="display:flex;align-items:center;gap:10px;margin-bottom:8px">
          <n-switch v-model:value="newModelLimitsEnabled" />
          <span style="font-size:13px;color:var(--n-text-color-3)">启用模型白名单</span>
        </div>
        <n-input
          v-if="newModelLimitsEnabled"
          v-model:value="newModelLimits"
          placeholder="允许的模型，逗号分隔（如: gpt-4o,gpt-3.5-turbo）"
          size="large"
        />

        <n-divider />
        <div class="sec-title">IP 白名单</div>
        <n-input
          v-model:value="newAllowIps"
          placeholder="允许的 IP，逗号分隔（如: 192.168.1.1,10.0.0.1）留空不限制"
          size="large"
        />

        <n-button type="primary" block @click="createToken" size="large" :loading="creating">立即创建</n-button>
      </n-space>
    </n-modal>

    <!-- Edit Modal -->
    <n-modal v-model:show="showEdit" title="编辑密钥" preset="card" style="width:480px" v-if="editForm">
      <n-space vertical size="medium">
        <n-input v-model:value="editForm.name" placeholder="密钥名称" size="large" />
        <n-input-number v-model:value="editForm.remainQuota" placeholder="剩余额度" :min="0" size="large" style="width:100%">
          <template #suffix>Token</template>
        </n-input-number>

        <n-divider />
        <div class="sec-title">模型限制</div>
        <div style="display:flex;align-items:center;gap:10px;margin-bottom:8px">
          <n-switch v-model:value="editForm.modelLimitsEnabled" />
          <span style="font-size:13px;color:var(--n-text-color-3)">启用模型白名单</span>
        </div>
        <n-input
          v-if="editForm.modelLimitsEnabled"
          v-model:value="editForm.modelLimits"
          placeholder="允许的模型，逗号分隔"
          size="large"
        />

        <n-divider />
        <div class="sec-title">IP 白名单</div>
        <n-input
          v-model:value="editForm.allowIps"
          placeholder="允许的 IP，逗号分隔，留空不限制"
          size="large"
        />

        <n-button type="primary" block @click="saveEdit" size="large" :loading="editing">保存修改</n-button>
      </n-space>
    </n-modal>
  </AppLayout>
</template>

<style scoped>
.page-header { display: flex; justify-content: space-between; align-items: flex-start; margin-bottom: 24px; }
.page-title { font-size: 24px; font-weight: 700; margin: 0; }
.page-subtitle { margin: 4px 0 0; color: var(--n-text-color-3); font-size: 14px; }
.content-card { border-radius: 12px; }
.sec-title { font-size: 13px; font-weight: 600; color: var(--n-text-color-2); }
.key-badge {
  background: var(--n-color-embedded);
  padding: 3px 8px;
  border-radius: 4px;
  font-size: 12px;
  cursor: pointer;
}
</style>
