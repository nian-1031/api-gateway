<script setup lang="ts">
import { ref, nextTick, onMounted, computed } from 'vue'
import AppLayout from '../../components/layout/AppLayout.vue'
import { NInput, NButton, NSelect, NTag, NSwitch, useMessage } from 'naive-ui'
import { SendOutline, TrashOutline, CopyOutline, FlashOutline, ServerOutline, CodeSlashOutline, BulbOutline } from '@vicons/ionicons5'
import client from '../../api/client'

interface ModelOption { label: string; value: string; icon?: string }
interface ChatMessage {
  role: 'user' | 'assistant'
  content: string
  streaming?: boolean
}

const message = useMessage()
const prompt = ref('')
const responseText = ref('')
const messages = ref<ChatMessage[]>([])
const loading = ref(false)
const model = ref('gpt-3.5-turbo')
const tokenKey = ref('')
const respContainer = ref<HTMLElement | null>(null)
const models = ref<ModelOption[]>([])
const streamMode = ref(true)

const hasMessages = computed(() => messages.value.length > 0)

onMounted(async () => {
  try {
    const { data } = await client.get('/api/model/list')
    if (data.success && data.data.length > 0) {
      models.value = data.data.map((m: any) => ({
        label: `${m.icon || ''} ${m.displayName}`,
        value: m.name,
        icon: m.icon,
      }))
      model.value = data.data[0].name
    }
  } catch {}
})

async function send() {
  if (!prompt.value.trim()) return
  if (!tokenKey.value.trim()) { message.warning('请先输入 API 密钥'); return }

  messages.value.push({ role: 'user', content: prompt.value })
  const assistantMsg: ChatMessage = { role: 'assistant', content: '', streaming: streamMode.value }
  messages.value.push(assistantMsg)

  loading.value = true
  const userPrompt = prompt.value
  prompt.value = ''

  await nextTick()
  scrollToBottom()

  if (streamMode.value) {
    await sendStream(assistantMsg)
  } else {
    await sendNormal(assistantMsg)
  }
  loading.value = false
  assistantMsg.streaming = false
}

async function sendNormal(assistantMsg: ChatMessage) {
  try {
    const { data } = await client.post('/v1/chat/completions', {
      model: model.value,
      messages: messages.value.filter(m => !m.streaming).map(m => ({ role: m.role, content: m.content })),
      stream: false,
    }, { headers: { Authorization: `Bearer ${tokenKey.value}` } })
    const choice = data.choices?.[0]
    assistantMsg.content = choice?.message?.content ?? JSON.stringify(data, null, 2)
  } catch (err: any) {
    const detail = err?.response?.data?.error?.message || err?.response?.data?.message || err.message || '请求失败'
    assistantMsg.content = '错误：' + detail
  }
}

async function sendStream(assistantMsg: ChatMessage) {
  const controller = new AbortController()
  try {
    const resp = await fetch('/v1/chat/completions', {
      method: 'POST',
      headers: {
        'Content-Type': 'application/json',
        'Authorization': `Bearer ${tokenKey.value}`,
      },
      body: JSON.stringify({
        model: model.value,
        messages: messages.value.filter(m => !m.streaming).map(m => ({ role: m.role, content: m.content })),
        stream: true,
      }),
      signal: controller.signal,
    })

    if (!resp.ok) {
      const err = await resp.json().catch(() => ({ error: { message: resp.statusText } }))
      assistantMsg.content = '错误：' + (err?.error?.message || resp.statusText)
      return
    }

    const reader = resp.body?.getReader()
    if (!reader) { assistantMsg.content = '错误：浏览器不支持流式读取'; return }

    const decoder = new TextDecoder()
    let buffer = ''

    while (true) {
      const { done, value } = await reader.read()
      if (done) break

      buffer += decoder.decode(value, { stream: true })
      const lines = buffer.split('\n')
      buffer = lines.pop() || ''

      for (const line of lines) {
        const trimmed = line.trim()
        if (!trimmed || !trimmed.startsWith('data:')) continue
        const data = trimmed.slice(5).trim()
        if (data === '[DONE]') continue

        try {
          const json = JSON.parse(data)
          const delta = json.choices?.[0]?.delta?.content
          if (delta) {
            assistantMsg.content += delta
            await nextTick()
            scrollToBottom()
          }
        } catch { /* skip */ }
      }
    }
  } catch (err: any) {
    if (err.name !== 'AbortError') {
      assistantMsg.content += '\n\n[连接中断：' + (err.message || '未知错误') + ']'
    }
  }
}

function scrollToBottom() {
  if (respContainer.value) {
    respContainer.value.scrollTop = respContainer.value.scrollHeight
  }
}

function clearChat() {
  messages.value = []
  responseText.value = ''
}

async function copyLastResponse() {
  const last = messages.value.filter(m => m.role === 'assistant').at(-1)
  if (last?.content) {
    await navigator.clipboard.writeText(last.content)
    message.success('已复制到剪贴板')
  }
}

const placeholderExamples = [
  '用三句话介绍量子计算的核心原理',
  '用 Python 写一个快速排序算法',
  '将以下英文翻译成中文',
]
</script>

<template>
  <AppLayout>
    <div class="playground-wrapper">
      <!-- Page Header -->
      <div class="page-header">
        <div class="header-info">
          <h1 class="page-title">AI 调试</h1>
          <p class="page-subtitle">在线测试 AI 模型，验证接口连通性与响应质量</p>
        </div>
        <div class="header-actions">
          <n-tag v-if="models.length > 0" type="success" size="small" :bordered="false" round>
            {{ models.length }} 个模型可用
          </n-tag>
        </div>
      </div>

      <div class="playground-layout">
      <!-- Left: Config Panel -->
      <div class="config-panel">
        <div class="config-card">
          <div class="config-section">
            <div class="config-section-title">
              <ServerOutline class="config-section-icon" />
              <span>连接配置</span>
            </div>
            <div class="field">
              <label class="field-label">API 密钥</label>
              <n-input
                v-model:value="tokenKey"
                placeholder="sk-xxxxxxxx"
                size="large"
                type="password"
                show-password-on="click"
              />
            </div>
            <div class="field">
              <label class="field-label">选择模型</label>
              <n-select
                v-model:value="model"
                :options="models"
                placeholder="选择模型"
                size="large"
              />
            </div>
          </div>

          <div class="config-divider"></div>

          <div class="config-section">
            <div class="config-section-title">
              <FlashOutline class="config-section-icon" />
              <span>响应模式</span>
            </div>
            <div class="toggle-row">
              <div class="toggle-info">
                <span class="toggle-label">流式输出 (SSE)</span>
                <span class="toggle-desc">{{ streamMode ? '实时逐字返回，打字机效果' : '等待完整响应后一次性返回' }}</span>
              </div>
              <n-switch v-model:value="streamMode" />
            </div>
          </div>

          <div class="config-divider"></div>

          <div class="config-section">
            <div class="config-section-title">
              <BulbOutline class="config-section-icon" />
              <span>使用提示</span>
            </div>
            <div class="tips">
              <div class="tip-item">
                <span class="tip-dot"></span>
                请先在 <strong>API 密钥</strong> 页面创建 Token
              </div>
              <div class="tip-item">
                <span class="tip-dot"></span>
                流式模式支持 SSE 实时推送
              </div>
              <div class="tip-item">
                <span class="tip-dot"></span>
                按 <kbd>Enter</kbd> 快速发送消息
              </div>
            </div>
          </div>
        </div>
      </div>

      <!-- Right: Chat Area -->
      <div class="chat-panel">
        <div class="chat-card">
          <!-- Chat Header -->
          <div class="chat-header">
            <div class="chat-header-left">
              <div class="chat-model-badge">
                <CodeSlashOutline class="chat-model-icon" />
                <span>{{ models.find(m => m.value === model)?.label || model }}</span>
              </div>
              <span v-if="loading" class="chat-status streaming">生成中...</span>
              <span v-else-if="hasMessages" class="chat-status ready">{{ messages.length }} 条消息</span>
            </div>
            <div class="chat-header-right">
              <n-button text size="small" @click="copyLastResponse" :disabled="!hasMessages" title="复制最后回复">
                <template #icon><CopyOutline /></template>
              </n-button>
              <n-button text size="small" @click="clearChat" :disabled="!hasMessages && !loading" title="清空对话">
                <template #icon><TrashOutline /></template>
              </n-button>
            </div>
          </div>

          <!-- Messages -->
          <div class="chat-messages" ref="respContainer">
            <div v-if="!hasMessages" class="empty-state">
              <div class="empty-icon">
                <svg viewBox="0 0 24 24" fill="none" class="empty-svg">
                  <path d="M12 2L2 7l10 5 10-5-10-5zM2 17l10 5 10-5M2 12l10 5 10-5" stroke="currentColor" stroke-width="1.5" stroke-linecap="round" stroke-linejoin="round"/>
                </svg>
              </div>
              <h2 class="empty-title">AI Gateway 调试工具</h2>
              <p class="empty-desc">配置 API 密钥和模型后，输入提示词开始测试</p>
              <div class="empty-examples">
                <button
                  v-for="ex in placeholderExamples" :key="ex"
                  class="example-chip"
                  @click="prompt = ex"
                >
                  {{ ex }}
                </button>
              </div>
            </div>

            <div v-for="(msg, i) in messages" :key="i" class="message" :class="msg.role">
              <div class="message-avatar">
                <span v-if="msg.role === 'user'" class="avatar-text user-av">U</span>
                <span v-else class="avatar-text ai-av">AI</span>
              </div>
              <div class="message-body">
                <div class="message-role-label">{{ msg.role === 'user' ? '你' : 'AI 回复' }}</div>
                <div class="message-content" :class="{ streaming: msg.streaming }">
                  {{ msg.content }}
                  <span v-if="msg.streaming && loading" class="cursor-blink">|</span>
                </div>
              </div>
            </div>
          </div>

          <!-- Input -->
          <div class="chat-input-area">
            <div class="input-row">
              <n-input
                v-model:value="prompt"
                type="textarea"
                :rows="2"
                placeholder="输入您的问题，Enter 发送..."
                size="large"
                :disabled="loading"
                class="chat-input"
                @keydown.enter.exact.prevent="send"
              />
              <n-button
                type="primary"
                :loading="loading"
                @click="send"
                size="large"
                :disabled="!prompt.trim()"
                class="send-btn"
              >
                <template #icon><SendOutline /></template>
              </n-button>
            </div>
          </div>
        </div>
      </div>
    </div>
    </div>
  </AppLayout>
</template>

<style scoped>
/* === Page Header === */
.page-header {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  margin-bottom: 24px;
}
.page-title {
  font-size: 26px;
  font-weight: 700;
  margin: 0;
  color: #0f172a;
  letter-spacing: -.5px;
}
.page-subtitle {
  margin: 4px 0 0;
  color: #94a3b8;
  font-size: 14px;
}
.header-actions {
  padding-top: 4px;
}

/* === Wrapper === */
.playground-wrapper {
  display: flex;
  flex-direction: column;
  height: calc(100vh - 56px - 56px);
  overflow: hidden;
}

/* === Layout === */
.playground-layout {
  display: flex;
  gap: 24px;
  flex: 1;
  min-height: 0;
  overflow: hidden;
}

/* === Left Config === */
.config-panel {
  width: 280px;
  flex-shrink: 0;
}
.config-card {
  background: #fff;
  border-radius: 16px;
  border: 1px solid #f1f5f9;
  box-shadow: 0 1px 3px rgba(0,0,0,.04), 0 4px 16px rgba(0,0,0,.04);
  padding: 20px;
  height: 100%;
  display: flex;
  flex-direction: column;
  gap: 0;
  overflow-y: auto;
}
.config-section {
  padding: 4px 0;
}
.config-section-title {
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: 13px;
  font-weight: 600;
  color: #64748b;
  text-transform: uppercase;
  letter-spacing: .5px;
  margin-bottom: 16px;
}
.config-section-icon {
  width: 16px;
  color: #6366f1;
}
.config-divider {
  height: 1px;
  background: #f1f5f9;
  margin: 16px 0;
}

.field {
  margin-bottom: 14px;
}
.field:last-child { margin-bottom: 0; }
.field-label {
  display: block;
  font-size: 13px;
  font-weight: 500;
  color: #334155;
  margin-bottom: 6px;
}

.toggle-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
}
.toggle-info {
  display: flex;
  flex-direction: column;
  gap: 2px;
}
.toggle-label {
  font-size: 13px;
  font-weight: 500;
  color: #334155;
}
.toggle-desc {
  font-size: 11px;
  color: #94a3b8;
  max-width: 160px;
  line-height: 1.4;
}

.tips {
  display: flex;
  flex-direction: column;
  gap: 10px;
}
.tip-item {
  font-size: 12px;
  color: #64748b;
  line-height: 1.5;
  display: flex;
  align-items: flex-start;
  gap: 8px;
}
.tip-dot {
  width: 5px;
  height: 5px;
  border-radius: 50%;
  background: #6366f1;
  flex-shrink: 0;
  margin-top: 6px;
}
.tip-item strong {
  color: #334155;
  font-weight: 600;
}
.tip-item kbd {
  display: inline-block;
  padding: 1px 5px;
  font-size: 11px;
  font-family: inherit;
  background: #f1f5f9;
  border: 1px solid #e2e8f0;
  border-radius: 4px;
}

/* === Right Chat === */
.chat-panel {
  flex: 1;
  min-width: 0;
}
.chat-card {
  background: #fff;
  border-radius: 16px;
  border: 1px solid #f1f5f9;
  box-shadow: 0 1px 3px rgba(0,0,0,.04), 0 4px 16px rgba(0,0,0,.04);
  height: 100%;
  display: flex;
  flex-direction: column;
  overflow: hidden;
}

/* Chat Header */
.chat-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 16px 20px;
  border-bottom: 1px solid #f1f5f9;
}
.chat-header-left {
  display: flex;
  align-items: center;
  gap: 12px;
}
.chat-model-badge {
  display: flex;
  align-items: center;
  gap: 6px;
  padding: 4px 12px;
  background: #f8fafc;
  border: 1px solid #f1f5f9;
  border-radius: 8px;
  font-size: 13px;
  font-weight: 500;
  color: #334155;
}
.chat-model-icon {
  width: 14px;
  color: #6366f1;
}
.chat-status {
  font-size: 12px;
  font-weight: 500;
}
.chat-status.streaming { color: #f59e0b; }
.chat-status.ready { color: #94a3b8; }
.chat-header-right {
  display: flex;
  gap: 4px;
}

/* Messages */
.chat-messages {
  flex: 1;
  overflow-y: auto;
  padding: 20px;
  display: flex;
  flex-direction: column;
  gap: 20px;
  background: #fafbfc;
}

/* Empty state */
.empty-state {
  flex: 1;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  padding: 40px 20px;
}
.empty-icon {
  width: 72px;
  height: 72px;
  border-radius: 20px;
  background: linear-gradient(135deg, #6366f1 0%, #8b5cf6 100%);
  display: flex;
  align-items: center;
  justify-content: center;
  color: #fff;
  margin-bottom: 20px;
  box-shadow: 0 8px 24px rgba(99,102,241,.25);
}
.empty-svg {
  width: 32px;
  height: 32px;
}
.empty-title {
  font-size: 18px;
  font-weight: 700;
  color: #0f172a;
  margin: 0 0 6px;
}
.empty-desc {
  font-size: 14px;
  color: #94a3b8;
  margin: 0 0 24px;
}
.empty-examples {
  display: flex;
  flex-direction: column;
  gap: 8px;
  width: 100%;
  max-width: 340px;
}
.example-chip {
  display: block;
  width: 100%;
  text-align: left;
  padding: 10px 16px;
  background: #fff;
  border: 1px solid #e2e8f0;
  border-radius: 10px;
  font-size: 13px;
  color: #64748b;
  cursor: pointer;
  transition: all .15s;
}
.example-chip:hover {
  border-color: #6366f1;
  color: #6366f1;
  background: #f8f7ff;
}

/* Message bubbles */
.message {
  display: flex;
  gap: 12px;
  max-width: 85%;
}
.message.user {
  align-self: flex-end;
  flex-direction: row-reverse;
}
.message.assistant {
  align-self: flex-start;
}

.message-avatar {
  flex-shrink: 0;
}
.avatar-text {
  width: 32px;
  height: 32px;
  border-radius: 10px;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 13px;
  font-weight: 700;
}
.user-av {
  background: #6366f1;
  color: #fff;
}
.ai-av {
  background: linear-gradient(135deg, #6366f1, #8b5cf6);
  color: #fff;
}

.message-body {
  display: flex;
  flex-direction: column;
  gap: 4px;
  min-width: 0;
}
.message-role-label {
  font-size: 11px;
  font-weight: 600;
  color: #94a3b8;
  text-transform: uppercase;
  letter-spacing: .5px;
}
.message.user .message-role-label {
  text-align: right;
}

.message-content {
  padding: 12px 16px;
  border-radius: 14px;
  font-size: 14px;
  line-height: 1.7;
  white-space: pre-wrap;
  word-break: break-word;
}
.message.user .message-content {
  background: #6366f1;
  color: #fff;
  border-bottom-right-radius: 4px;
}
.message.assistant .message-content {
  background: #fff;
  border: 1px solid #f1f5f9;
  border-bottom-left-radius: 4px;
  color: #334155;
}

.cursor-blink {
  animation: blink .8s infinite;
  color: #6366f1;
}
@keyframes blink {
  0%, 50% { opacity: 1; }
  51%, 100% { opacity: 0; }
}

/* Input */
.chat-input-area {
  padding: 16px 20px;
  border-top: 1px solid #f1f5f9;
}
.input-row {
  display: flex;
  gap: 10px;
  align-items: flex-end;
}
.chat-input {
  flex: 1;
}
.chat-input :deep(textarea) {
  border-radius: 12px;
  resize: none;
}
.send-btn {
  width: 44px;
  height: 44px;
  border-radius: 12px;
  flex-shrink: 0;
}

/* === Responsive === */
@media (max-width: 900px) {
  .playground-wrapper {
    height: auto;
    overflow: visible;
  }
  .playground-layout {
    flex-direction: column;
  }
  .config-panel {
    width: 100%;
  }
  .config-card {
    height: auto;
    overflow: visible;
  }
  .chat-panel {
    min-height: 500px;
  }
  .message {
    max-width: 95%;
  }
}
</style>
