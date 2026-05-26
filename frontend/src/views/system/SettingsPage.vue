<script setup lang="ts">
import { ref, onMounted } from 'vue'
import AppLayout from '../../components/layout/AppLayout.vue'
import { NButton, NCard, NInput, NSpace, NSpin, useMessage, NTag, NGrid, NGi } from 'naive-ui'
import client from '../../api/client'

interface Option { key: string; value: string }

const message = useMessage()
const options = ref<Option[]>([])
const loading = ref(true)
const saving = ref(false)

const settingFields: { key: string; label: string; placeholder: string }[] = [
  { key: 'SystemName', label: '系统名称', placeholder: 'AI Gateway' },
  { key: 'LogoUrl', label: 'Logo 地址', placeholder: 'https://example.com/logo.png' },
  { key: 'FooterInfo', label: '页脚信息', placeholder: '© 2024 AI Gateway' },
  { key: 'QuotaPerUnit', label: '单位额度', placeholder: '500000' },
  { key: 'DisplayTokenCurrency', label: '显示币种', placeholder: 'CNY' },
  { key: 'PricePerUnit', label: '单位价格', placeholder: '0.002' },
]

onMounted(fetchOptions)

async function fetchOptions() {
  loading.value = true
  try {
    const { data } = await client.get('/api/option')
    if (data.success) options.value = data.data
  } finally { loading.value = false }
}

function getValue(key: string): string {
  return options.value.find(o => o.key === key)?.value ?? ''
}

function setValue(key: string, value: string) {
  const existing = options.value.find(o => o.key === key)
  if (existing) { existing.value = value }
  else { options.value.push({ key, value }) }
}

async function save() {
  saving.value = true
  try {
    const body: Record<string, string> = {}
    for (const f of settingFields) body[f.key] = getValue(f.key)
    const { data } = await client.put('/api/option', body)
    if (data.success) { message.success('系统设置已保存'); fetchOptions() }
    else message.error(data.message)
  } finally { saving.value = false }
}
</script>

<template>
  <AppLayout>
    <div class="page-header">
      <div>
        <h1 class="page-title">系统设置</h1>
        <p class="page-subtitle">全局系统配置，仅超级管理员可访问</p>
      </div>
      <n-button type="primary" @click="save" :loading="saving" size="large" style="font-weight:600">
        保存设置
      </n-button>
    </div>

    <n-spin :show="loading">
      <n-grid :cols="2" :x-gap="20" :y-gap="20">
        <n-gi v-for="field in settingFields" :key="field.key">
          <n-card size="small" :title="field.label" :bordered="true" class="setting-card">
            <template #header-extra>
              <n-tag size="tiny" :bordered="false">{{ field.key }}</n-tag>
            </template>
            <n-input
              :value="getValue(field.key)"
              @update:value="(v: string) => setValue(field.key, v)"
              :placeholder="field.placeholder"
            />
          </n-card>
        </n-gi>
      </n-grid>
    </n-spin>
  </AppLayout>
</template>

<style scoped>
.page-header { display: flex; justify-content: space-between; align-items: flex-start; margin-bottom: 24px; }
.page-title { font-size: 24px; font-weight: 700; margin: 0; }
.page-subtitle { margin: 4px 0 0; color: var(--n-text-color-3); font-size: 14px; }
.setting-card { border-radius: 12px; }
</style>
