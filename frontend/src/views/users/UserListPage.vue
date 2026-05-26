<script setup lang="ts">
import { ref, onMounted, h } from 'vue'
import AppLayout from '../../components/layout/AppLayout.vue'
import { NButton, NDataTable, NModal, NInput, NCard, NSpace, NSelect, NTag, useMessage, NInputNumber } from 'naive-ui'
import client from '../../api/client'

interface User {
  id: number; username: string; email: string; role: number; status: number
  quota: number; usedQuota: number; requestCount: number; group: string
  createdAt: number; lastLoginAt: number; remark: string
}

const message = useMessage()
const users = ref<User[]>([])
const total = ref(0)
const page = ref(1)
const loading = ref(false)
const showEdit = ref(false)
const editUser = ref<any>({})
const saving = ref(false)

const roleLabels: Record<number, { text: string; type: 'error' | 'warning' | 'success' }> = {
  0: { text: '超级管理员', type: 'error' },
  1: { text: '管理员', type: 'warning' },
  2: { text: '普通用户', type: 'success' },
}

const columns = [
  { title: 'ID', key: 'id', width: 65 },
  {
    title: '用户名', key: 'username', width: 120,
    render(row: User) { return h('span', { style: { fontWeight: 500 } }, row.username) },
  },
  {
    title: '角色', key: 'role', width: 110,
    render(row: User) {
      const t = roleLabels[row.role] ?? roleLabels[2]
      return h(NTag, { type: t.type, size: 'small', bordered: false }, { default: () => t.text })
    },
  },
  {
    title: '状态', key: 'status', width: 75,
    render(row: User) {
      return row.status === 1
        ? h(NTag, { type: 'success', size: 'small', bordered: false }, { default: () => '正常' })
        : h(NTag, { type: 'error', size: 'small', bordered: false }, { default: () => '禁用' })
    },
  },
  { title: '额度', key: 'quota', width: 100 },
  { title: '已用', key: 'usedQuota', width: 100 },
  { title: '调用', key: 'requestCount', width: 80 },
  { title: '分组', key: 'group', width: 90 },
  {
    title: '', key: 'actions', width: 140,
    render(row: User) {
      return h(NSpace, { size: 'small' }, {
        default: () => [
          h(NButton, { size: 'tiny', onClick: () => openEdit(row) }, { default: () => '编辑' }),
          h(NButton, { size: 'tiny', type: 'error', text: true, onClick: () => deleteUser(row.id) }, { default: () => '删除' }),
        ],
      })
    },
  },
]

onMounted(fetchUsers)

async function fetchUsers() {
  loading.value = true
  try {
    const { data } = await client.get(`/api/user/?page=${page.value}&size=20`)
    if (data.success) { users.value = data.data.content; total.value = data.data.totalElements }
  } finally { loading.value = false }
}

function openEdit(user: User) {
  editUser.value = { ...user, password: '' }
  showEdit.value = true
}

async function saveEdit() {
  saving.value = true
  try {
    const { data } = await client.put('/api/user/', editUser.value)
    if (data.success) { message.success('用户已更新'); showEdit.value = false; fetchUsers() }
    else message.error(data.message)
  } finally { saving.value = false }
}

async function deleteUser(id: number) {
  const { data } = await client.delete(`/api/user/${id}`)
  if (data.success) { message.success('用户已删除'); fetchUsers() }
  else message.error(data.message)
}

function onPageChange(p: number) { page.value = p; fetchUsers() }
</script>

<template>
  <AppLayout>
    <div class="page-header">
      <div>
        <h1 class="page-title">用户管理</h1>
        <p class="page-subtitle">管理系统中的所有注册用户</p>
      </div>
    </div>

    <n-card :bordered="true" class="content-card">
      <n-dataTable :columns="columns" :data="users" :loading="loading"
        :pagination="{ page: page, pageSize: 20, itemCount: total, onChange: onPageChange }"
        :bordered="false" size="small" />
    </n-card>

    <n-modal v-model:show="showEdit" title="编辑用户" preset="card" style="width:460px">
      <n-space vertical size="large">
        <n-input v-model:value="editUser.username" placeholder="用户名" />
        <n-input v-model:value="editUser.password" placeholder="新密码（留空不修改）" type="password" />
        <n-input-number v-model:value="editUser.quota" placeholder="额度" style="width:100%" />
        <n-input v-model:value="editUser.group" placeholder="分组" />
        <n-input v-model:value="editUser.remark" placeholder="备注" />
        <n-select v-model:value="editUser.role" :options="[
          { label: '超级管理员', value: 0 }, { label: '管理员', value: 1 }, { label: '普通用户', value: 2 }
        ]" />
        <n-select v-model:value="editUser.status" :options="[
          { label: '正常', value: 1 }, { label: '禁用', value: 0 }
        ]" />
        <n-button type="primary" block @click="saveEdit" size="large" :loading="saving">保存修改</n-button>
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
