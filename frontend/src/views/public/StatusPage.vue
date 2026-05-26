<script setup lang="ts">
import { ref, onMounted } from 'vue'
import client from '../../api/client'
import { NCard, NTag, NSpace, NSpin } from 'naive-ui'

const status = ref<any>(null)
const loading = ref(true)

onMounted(async () => {
  try {
    const { data } = await client.get('/api/status')
    status.value = data.data
  } finally {
    loading.value = false
  }
})
</script>

<template>
  <div class="status-bg">
    <n-card title="系统状态" :bordered="true" style="width:480px;border-radius:12px">
      <n-spin :show="loading">
        <div class="status-grid">
          <div class="status-row"><span class="status-label">版本</span><n-tag size="small">{{ status?.version || '-' }}</n-tag></div>
          <div class="status-row"><span class="status-label">初始化</span>
            <n-tag :type="status?.initialized ? 'success' : 'warning'" size="small">
              {{ status?.initialized ? '已完成' : '未初始化' }}
            </n-tag>
          </div>
        </div>
      </n-spin>
    </n-card>
  </div>
</template>

<style scoped>
.status-bg {
  display: flex; justify-content: center; align-items: center;
  min-height: 100vh;
  background: linear-gradient(135deg, #1a1a2e 0%, #16213e 50%, #0f3460 100%);
}
.status-grid { margin-top: 8px; }
.status-row { display: flex; justify-content: space-between; align-items: center; padding: 10px 0; border-bottom: 1px solid var(--n-border-color); }
.status-row:last-child { border-bottom: none; }
.status-label { font-weight: 500; }
</style>
