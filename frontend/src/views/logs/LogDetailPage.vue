<script setup lang="ts">
import { ref, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import AppLayout from '../../components/layout/AppLayout.vue'
import { NCard, NTag, NButton, NSpace } from 'naive-ui'
import client from '../../api/client'

interface LogDetail {
  id: number; userId: number; username: string; tokenName: string
  modelName: string; channelName: string; quota: number
  promptTokens: number; completionTokens: number
  useTime: number; isStream: boolean
  type: number; content: string; other: string
  ip: string; requestId: string; createdAt: number
}

const route = useRoute()
const router = useRouter()
const log = ref<LogDetail | null>(null)

onMounted(async () => {
  const id = route.params.id
  try {
    const { data } = await client.get(`/api/log/${id}`)
    if (data.success) log.value = data.data
  } catch {}
})

const typeMap: Record<number, { t: string; c: 'success' | 'warning' | 'error' | 'info' | 'default' }> = {
  0: { t: '未知', c: 'default' },
  1: { t: '充值', c: 'success' },
  2: { t: '消费', c: 'warning' },
  3: { t: '管理', c: 'info' },
  4: { t: '系统', c: 'info' },
  5: { t: '错误', c: 'error' },
  6: { t: '退款', c: 'warning' },
}
</script>

<template>
  <AppLayout>
    <div class="page-header">
      <div>
        <h1 class="page-title">日志详情</h1>
        <p class="page-subtitle">#{{ log?.id }}</p>
      </div>
      <n-button @click="router.back()">返回列表</n-button>
    </div>

    <div v-if="log" class="detail-grid">
      <n-card title="基本信息" :bordered="true" class="detail-card">
        <div class="info-grid">
          <div class="info-item">
            <span class="info-label">类型</span>
            <NTag :type="typeMap[log.type]?.c || 'default'" size="small" :bordered="false">
              {{ typeMap[log.type]?.t || log.type }}
            </NTag>
          </div>
          <div class="info-item">
            <span class="info-label">用户</span>
            <span class="info-val">{{ log.username }}</span>
          </div>
          <div class="info-item">
            <span class="info-label">Token</span>
            <span class="info-val">{{ log.tokenName || '—' }}</span>
          </div>
          <div class="info-item">
            <span class="info-label">时间</span>
            <span class="info-val">{{ new Date(log.createdAt).toLocaleString() }}</span>
          </div>
          <div class="info-item">
            <span class="info-label">IP</span>
            <code>{{ log.ip || '—' }}</code>
          </div>
        </div>
      </n-card>

      <n-card title="请求信息" :bordered="true" class="detail-card">
        <div class="info-grid">
          <div class="info-item">
            <span class="info-label">模型</span>
            <NTag type="info" size="small" :bordered="false">{{ log.modelName }}</NTag>
          </div>
          <div class="info-item">
            <span class="info-label">渠道</span>
            <span class="info-val">{{ log.channelName || '—' }}</span>
          </div>
          <div class="info-item">
            <span class="info-label">流式</span>
            <NTag :type="log.isStream ? 'success' : 'default'" size="small" :bordered="false">
              {{ log.isStream ? '是' : '否' }}
            </NTag>
          </div>
          <div class="info-item">
            <span class="info-label">耗时</span>
            <span class="info-val">{{ log.useTime }}ms</span>
          </div>
          <div class="info-item" v-if="log.requestId">
            <span class="info-label">Request ID</span>
            <code>{{ log.requestId }}</code>
          </div>
        </div>
      </n-card>

      <n-card title="Token 用量" :bordered="true" class="detail-card">
        <div class="token-grid">
          <div class="token-item">
            <div class="token-n">{{ log.promptTokens.toLocaleString() }}</div>
            <div class="token-l">Prompt Tokens</div>
          </div>
          <div class="token-div"></div>
          <div class="token-item">
            <div class="token-n">{{ log.completionTokens.toLocaleString() }}</div>
            <div class="token-l">Completion Tokens</div>
          </div>
          <div class="token-div"></div>
          <div class="token-item">
            <div class="token-n">{{ log.quota }}</div>
            <div class="token-l">实际扣额</div>
          </div>
        </div>
      </n-card>

      <n-card title="内容" :bordered="true" class="detail-card" v-if="log.content || log.other">
        <div v-if="log.content" style="margin-bottom:16px">
          <div class="sec-label">记录内容</div>
          <pre class="log-pre">{{ log.content }}</pre>
        </div>
        <div v-if="log.other">
          <div class="sec-label">附加数据</div>
          <pre class="log-pre">{{ log.other }}</pre>
        </div>
      </n-card>
    </div>
  </AppLayout>
</template>

<style scoped>
.page-header { display: flex; justify-content: space-between; align-items: flex-start; margin-bottom: 24px; }
.page-title { font-size: 24px; font-weight: 700; margin: 0; }
.page-subtitle { margin: 4px 0 0; color: var(--n-text-color-3); font-size: 14px; }

.detail-grid { display: flex; flex-direction: column; gap: 16px; max-width: 800px; }
.detail-card { border-radius: 14px; }

.info-grid { display: flex; flex-wrap: wrap; gap: 20px; }
.info-item { display: flex; flex-direction: column; gap: 4px; min-width: 140px; }
.info-label { font-size: 12px; color: var(--n-text-color-3); text-transform: uppercase; font-weight: 500; }
.info-val { font-size: 14px; font-weight: 500; color: #1e293b; }
.info-item code { font-size: 12px; background: var(--n-color-embedded); padding: 2px 6px; border-radius: 4px; }

.token-grid { display: flex; align-items: center; justify-content: space-around; }
.token-item { text-align: center; }
.token-n { font-size: 28px; font-weight: 700; color: #1e293b; }
.token-l { font-size: 12px; color: var(--n-text-color-3); margin-top: 4px; }
.token-div { width: 1px; height: 40px; background: var(--n-border-color); }

.sec-label { font-size: 12px; color: var(--n-text-color-3); text-transform: uppercase; font-weight: 500; margin-bottom: 8px; }
.log-pre {
  background: var(--n-color-embedded); padding: 16px; border-radius: 10px;
  font-size: 13px; line-height: 1.6; white-space: pre-wrap; word-break: break-word;
  max-height: 400px; overflow-y: auto; margin: 0;
}
</style>
