<script setup lang="ts">
import { ref, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import AppLayout from '../../components/layout/AppLayout.vue'
import { NButton, NCard, NInputNumber, NRadioGroup, NRadio, NSpace, NTag, useMessage, NIcon, NDivider } from 'naive-ui'
import { CheckmarkCircleOutline, CloseCircleOutline } from '@vicons/ionicons5'
import { h } from 'vue'
import client from '../../api/client'

const router = useRouter()
const message = useMessage()

const presets = ref<number[]>([])
const amount = ref(10000)
const method = ref('alipay')
const step = ref<'form' | 'pay' | 'done'>('form')
const orderId = ref<number | null>(null)
const orderInfo = ref<any>(null)
const loading = ref(false)

onMounted(async () => {
  try {
    const { data } = await client.get('/api/topup/pricing')
    if (data.success) presets.value = data.data.presets
  } catch { presets.value = [10000, 50000, 100000, 500000, 1000000] }
})

function selectPreset(v: number) { amount.value = v }

async function createOrder() {
  if (!amount.value || amount.value < 100) {
    message.warning('充值额度至少 100 Tokens')
    return
  }
  loading.value = true
  try {
    const { data } = await client.post('/api/topup/checkout', { amount: amount.value, paymentMethod: method.value })
    if (data.success) {
      orderId.value = data.data.id
      orderInfo.value = data.data
      step.value = 'pay'
    } else {
      message.error(data.message)
    }
  } catch { message.error('创建订单失败') }
  finally { loading.value = false }
}

async function confirmPay() {
  if (!orderId.value) return
  loading.value = true
  try {
    const { data } = await client.post(`/api/topup/pay/${orderId.value}`)
    if (data.success) {
      step.value = 'done'
      message.success('支付成功！额度已到账')
    } else {
      message.error(data.message)
    }
  } catch { message.error('支付失败') }
  finally { loading.value = false }
}

async function cancelOrder() {
  if (!orderId.value) { step.value = 'form'; return }
  try { await client.delete(`/api/topup/pay/${orderId.value}`) } catch {}
  step.value = 'form'
  orderId.value = null
}

const methodIcon: Record<string, string> = { alipay: '💙', wechat: '💚' }
</script>

<template>
  <AppLayout>
    <div class="page-header">
      <div>
        <h1 class="page-title">充值中心</h1>
        <p class="page-subtitle">安全快捷的额度充值</p>
      </div>
    </div>

    <div class="checkout-layout">
      <!-- Step 1: Form -->
      <div v-if="step === 'form'" class="checkout-main">
        <n-card title="充值额度" :bordered="true" class="checkout-card">
          <!-- Presets -->
          <div class="preset-grid">
            <button
              v-for="p in presets" :key="p"
              class="preset-btn" :class="{ active: amount === p }"
              @click="selectPreset(p)"
            >
              <span class="preset-amount">{{ (p / 1000).toFixed(0) }}K</span>
              <span class="preset-price">¥{{ (p / 1000).toFixed(2) }}</span>
            </button>
          </div>

          <n-divider />

          <div class="custom-amount">
            <label class="field-label">自定义额度</label>
            <n-input-number v-model:value="amount" :min="100" :step="1000" placeholder="输入 Token 数量" style="width:100%">
              <template #suffix>Token</template>
            </n-input-number>
            <span class="amount-hint">{{ (amount / 1000).toLocaleString() }}K Tokens = ¥{{ (amount / 1000).toFixed(2) }}</span>
          </div>

          <n-divider />

          <label class="field-label">支付方式</label>
          <div class="method-row">
            <button class="method-btn" :class="{ active: method === 'alipay' }" @click="method = 'alipay'">
              <span class="method-icon">💙</span>
              <div>
                <div class="method-name">支付宝</div>
                <div class="method-desc">推荐使用</div>
              </div>
              <div v-if="method === 'alipay'" class="method-check">✓</div>
            </button>
            <button class="method-btn" :class="{ active: method === 'wechat' }" @click="method = 'wechat'">
              <span class="method-icon">💚</span>
              <div>
                <div class="method-name">微信支付</div>
                <div class="method-desc">扫码支付</div>
              </div>
              <div v-if="method === 'wechat'" class="method-check">✓</div>
            </button>
          </div>

          <n-button type="primary" block size="large" @click="createOrder" :loading="loading" class="pay-btn">
            确认充值 ¥{{ (amount / 1000).toFixed(2) }}
          </n-button>
        </n-card>
      </div>

      <!-- Step 2: Mock Payment -->
      <div v-if="step === 'pay'" class="checkout-main">
        <n-card title="确认支付" :bordered="true" class="checkout-card">
          <div class="order-summary">
            <div class="os-row">
              <span>订单号</span>
              <span class="os-val">{{ orderInfo?.tradeNo }}</span>
            </div>
            <div class="os-row">
              <span>充值额度</span>
              <span class="os-val strong">{{ orderInfo?.amount?.toLocaleString() }} Tokens</span>
            </div>
            <div class="os-row">
              <span>支付金额</span>
              <span class="os-val strong">¥{{ orderInfo?.money }}</span>
            </div>
            <div class="os-row">
              <span>支付方式</span>
              <span class="os-val">{{ orderInfo?.paymentMethod === 'alipay' ? '支付宝' : '微信支付' }}</span>
            </div>
          </div>

          <div class="mock-pay-box">
            <div class="mock-icon">
              <span v-if="orderInfo?.paymentMethod === 'alipay'" style="font-size:48px">💙</span>
              <span v-else style="font-size:48px">💚</span>
            </div>
            <p class="mock-text">模拟支付环境 — 点击确认即刻到账</p>
          </div>

          <n-space vertical size="medium">
            <n-button type="primary" block size="large" @click="confirmPay" :loading="loading" class="pay-btn">
              确认支付 ¥{{ orderInfo?.money || 0 }}
            </n-button>
            <n-button block @click="cancelOrder">取消订单</n-button>
          </n-space>
        </n-card>
      </div>

      <!-- Step 3: Success -->
      <div v-if="step === 'done'" class="checkout-main">
        <n-card :bordered="true" class="checkout-card success-card">
          <div class="success-icon">
            <n-icon size="64" color="#22c55e"><CheckmarkCircleOutline /></n-icon>
          </div>
          <h2 class="success-title">支付成功！</h2>
          <p class="success-desc">
            {{ orderInfo?.amount?.toLocaleString() }} Tokens 已到账
          </p>
          <n-space vertical size="medium" style="margin-top:24px">
            <n-button type="primary" block size="large" @click="router.push('/wallet')" class="pay-btn">
              查看钱包
            </n-button>
            <n-button block @click="step = 'form'; orderId = null; orderInfo = null">继续充值</n-button>
          </n-space>
        </n-card>
      </div>
    </div>
  </AppLayout>
</template>

<style scoped>
.page-header { margin-bottom: 24px; }
.page-title { font-size: 24px; font-weight: 700; margin: 0; }
.page-subtitle { margin: 4px 0 0; color: var(--n-text-color-3); font-size: 14px; }

.checkout-layout { max-width: 560px; margin: 0 auto; }
.checkout-card { border-radius: 16px; }

/* Presets */
.preset-grid { display: grid; grid-template-columns: repeat(3, 1fr); gap: 10px; }
.preset-btn {
  display: flex; flex-direction: column; align-items: center; gap: 4px;
  padding: 14px 8px; border-radius: 12px; border: 1.5px solid #f1f5f9;
  background: #fff; cursor: pointer; transition: all .15s;
}
.preset-btn:hover { border-color: #c7d2fe; background: #fafbff; }
.preset-btn.active { border-color: #6366f1; background: rgba(99,102,241,.06); }
.preset-amount { font-size: 16px; font-weight: 700; color: #1e293b; }
.preset-price { font-size: 12px; color: #94a3b8; }

.custom-amount { margin: 8px 0; }
.field-label { font-size: 14px; font-weight: 600; color: #334155; margin-bottom: 8px; display: block; }
.amount-hint { display: block; font-size: 12px; color: #94a3b8; margin-top: 6px; text-align: right; }

/* Payment methods */
.method-row { display: flex; gap: 12px; margin-bottom: 8px; }
.method-btn {
  flex: 1; display: flex; align-items: center; gap: 12px;
  padding: 16px; border-radius: 12px; border: 1.5px solid #f1f5f9;
  background: #fff; cursor: pointer; text-align: left; position: relative;
  transition: all .15s;
}
.method-btn:hover { border-color: #c7d2fe; }
.method-btn.active { border-color: #6366f1; background: rgba(99,102,241,.04); }
.method-icon { font-size: 28px; }
.method-name { font-size: 14px; font-weight: 600; color: #1e293b; }
.method-desc { font-size: 12px; color: #94a3b8; margin-top: 2px; }
.method-check {
  position: absolute; top: -8px; right: -8px;
  width: 22px; height: 22px; border-radius: 50%;
  background: #6366f1; color: #fff; font-size: 12px;
  display: flex; align-items: center; justify-content: center;
}

.pay-btn { font-weight: 600; border-radius: 12px; height: 48px; margin-top: 8px; }

/* Order summary */
.order-summary {
  background: #fafafa; border-radius: 12px; padding: 20px; margin-bottom: 24px;
}
.os-row { display: flex; justify-content: space-between; padding: 6px 0; font-size: 14px; color: #64748b; }
.os-val { color: #334155; }
.os-val.strong { font-weight: 600; color: #1e293b; }

.mock-pay-box {
  text-align: center; padding: 24px; margin-bottom: 20px;
  background: rgba(99,102,241,.04); border-radius: 12px;
  border: 1.5px dashed #c7d2fe;
}
.mock-icon { margin-bottom: 8px; }
.mock-text { font-size: 14px; color: #64748b; margin: 0; }

/* Success */
.success-card { text-align: center; padding: 40px 32px; }
.success-icon { margin-bottom: 16px; }
.success-title { font-size: 24px; font-weight: 700; margin: 0 0 8px; }
.success-desc { font-size: 16px; color: #64748b; margin: 0; }
</style>
