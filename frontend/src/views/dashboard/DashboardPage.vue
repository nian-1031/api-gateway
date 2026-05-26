<script setup lang="ts">
import { ref, onMounted, onUnmounted, nextTick, watch } from 'vue'
import { useAuthStore } from '../../stores/auth'
import AppLayout from '../../components/layout/AppLayout.vue'
import { NCard, NGrid, NGi, NSpace, NTag, NButton, NInput, useMessage, NSelect } from 'naive-ui'
import { useRouter } from 'vue-router'
import client from '../../api/client'
import * as echarts from 'echarts'

const auth = useAuthStore()
const router = useRouter()
const message = useMessage()
const stats = ref({ totalLogs: 0, totalQuota: 0 })
const checkinStatus = ref({ checkedInToday: false, totalCheckins: 0 })
const checkinLoading = ref(false)
const redeemKey = ref('')
const redeemLoading = ref(false)
const trendDays = ref(30)
const trendData = ref<any[]>([])

const chartRef = ref<HTMLElement | null>(null)
let chartInstance: echarts.ECharts | null = null

const statCards = [
  { label: '账户角色', value: () => auth.isRoot ? '超级管理员' : auth.isAdmin ? '管理员' : '用户', icon: 'R', gradient: 'linear-gradient(135deg, #667eea, #764ba2)' },
  { label: '剩余额度', value: () => (auth.user?.quota ?? 0).toLocaleString(), icon: 'Q', gradient: 'linear-gradient(135deg, #43e97b, #38f9d7)' },
  { label: '已用额度', value: () => (auth.user?.usedQuota ?? 0).toLocaleString(), icon: 'U', gradient: 'linear-gradient(135deg, #f6d365, #fda085)' },
  { label: 'API 调用', value: () => (auth.user?.requestCount ?? 0).toLocaleString(), icon: 'C', gradient: 'linear-gradient(135deg, #5ee7df, #b490ca)' },
]

const quickActions = [
  { label: '创建 API 密钥', path: '/tokens' },
  { label: 'AI 调试', path: '/playground' },
  { label: '查看日志', path: '/logs' },
]

const dayOptions = [
  { label: '近7天', value: 7 },
  { label: '近30天', value: 30 },
  { label: '近90天', value: 90 },
]

onMounted(async () => {
  try { const { data } = await client.get('/api/log/stats'); if (data.success) stats.value = data.data } catch {}
  try { const { data } = await client.get('/api/checkin/status'); if (data.success) checkinStatus.value = data.data } catch {}
  await fetchTrend()
})

onUnmounted(() => {
  chartInstance?.dispose()
})

async function fetchTrend() {
  try {
    const { data } = await client.get(`/api/log/trend?days=${trendDays.value}`)
    if (data.success) {
      trendData.value = data.data
      await nextTick()
      renderChart()
    }
  } catch {}
}

function renderChart() {
  if (!chartRef.value) return
  if (chartInstance) chartInstance.dispose()
  chartInstance = echarts.init(chartRef.value)

  const dates = trendData.value.map((d: any) => d.date.substring(5))
  const quotas = trendData.value.map((d: any) => d.quota)
  const counts = trendData.value.map((d: any) => d.count)

  chartInstance.setOption({
    tooltip: {
      trigger: 'axis',
      backgroundColor: '#fff',
      borderColor: '#e8e8e8',
      textStyle: { color: '#333', fontSize: 13 },
      boxShadow: '0 4px 16px rgba(0,0,0,.1)',
    },
    legend: {
      bottom: 0,
      textStyle: { color: '#999' },
      data: ['消耗额度', '请求次数'],
    },
    grid: { left: 10, right: 20, top: 20, bottom: 30 },
    xAxis: {
      type: 'category',
      data: dates,
      axisLine: { lineStyle: { color: '#e8e8e8' } },
      axisTick: { show: false },
      axisLabel: { color: '#999', fontSize: 11 },
    },
    yAxis: [
      {
        type: 'value',
        name: '额度',
        nameTextStyle: { color: '#999', fontSize: 12 },
        splitLine: { lineStyle: { color: '#f0f0f0', type: 'dashed' } },
        axisLabel: { color: '#999', fontSize: 11, formatter: (v: number) => v >= 1000 ? (v / 1000).toFixed(1) + 'k' : v.toString() },
      },
      {
        type: 'value',
        name: '次数',
        nameTextStyle: { color: '#999', fontSize: 12 },
        splitLine: { show: false },
        axisLabel: { color: '#999', fontSize: 11 },
      },
    ],
    series: [
      {
        name: '消耗额度',
        type: 'line',
        data: quotas,
        smooth: true,
        symbol: 'circle',
        symbolSize: 4,
        lineStyle: { width: 2.5, color: '#667eea' },
        itemStyle: { color: '#667eea' },
        areaStyle: {
          color: new echarts.graphic.LinearGradient(0, 0, 0, 1, [
            { offset: 0, color: 'rgba(102,126,234,.25)' },
            { offset: 1, color: 'rgba(102,126,234,.02)' },
          ]),
        },
      },
      {
        name: '请求次数',
        type: 'bar',
        yAxisIndex: 1,
        data: counts,
        barWidth: 10,
        itemStyle: {
          color: new echarts.graphic.LinearGradient(0, 0, 0, 1, [
            { offset: 0, color: '#5ee7df' },
            { offset: 1, color: '#b490ca' },
          ]),
          borderRadius: [4, 4, 0, 0],
        },
      },
    ],
  })

  window.addEventListener('resize', () => chartInstance?.resize())
}

watch(trendDays, async () => {
  await fetchTrend()
})

async function doCheckin() {
  checkinLoading.value = true
  try {
    const { data } = await client.post('/api/checkin')
    if (data.success) {
      message.success(`签到成功！获得 ${data.data.quota} 额度`)
      checkinStatus.value.checkedInToday = true
      auth.fetchSelf()
    } else { message.warning(data.message) }
  } catch { message.error('签到失败') } finally { checkinLoading.value = false }
}

async function doRedeem() {
  if (!redeemKey.value.trim()) { message.warning('请输入兑换码'); return }
  redeemLoading.value = true
  try {
    const { data } = await client.post('/api/redemption/redeem', { key: redeemKey.value.trim() })
    if (data.success) {
      message.success(data.data.message)
      redeemKey.value = ''
      auth.fetchSelf()
    } else { message.error(data.message) }
  } catch { message.error('兑换失败') } finally { redeemLoading.value = false }
}
</script>

<template>
  <AppLayout>
    <!-- Page Header -->
    <div class="page-header">
      <div>
        <h1 class="page-title">仪表盘</h1>
        <p class="page-subtitle">欢迎回来，{{ auth.user?.username }}</p>
      </div>
      <n-space>
        <n-button v-for="act in quickActions" :key="act.path" @click="router.push(act.path)" size="small" quaternary>
          {{ act.label }} →
        </n-button>
      </n-space>
    </div>

    <!-- Stat Cards -->
    <n-grid :cols="4" :x-gap="20" :y-gap="20" responsive="screen">
      <n-gi v-for="card in statCards" :key="card.label">
        <n-card :bordered="true" size="small" class="stat-card">
          <div class="stat-card-inner">
            <div class="stat-left">
              <div class="stat-label">{{ card.label }}</div>
              <div class="stat-value">{{ card.value() }}</div>
            </div>
            <div class="stat-icon-box" :style="{ background: card.gradient }">{{ card.icon }}</div>
          </div>
        </n-card>
      </n-gi>
    </n-grid>

    <!-- Trend Chart -->
    <n-card :bordered="true" size="small" style="margin-top:20px;border-radius:12px">
      <div style="display:flex;justify-content:space-between;align-items:center;margin-bottom:4px">
        <div style="font-weight:600;font-size:16px">用量趋势</div>
        <n-select v-model:value="trendDays" :options="dayOptions" size="small" style="width:100px" />
      </div>
      <div ref="chartRef" style="width:100%;height:280px" />
    </n-card>

    <!-- Bottom Panels -->
    <n-grid :cols="2" :x-gap="20" style="margin-top:20px">
      <n-gi>
        <n-card title="账户信息" :bordered="true" size="small">
          <div class="info-list">
            <div class="info-item"><span class="info-label">用户名</span><span class="info-val">{{ auth.user?.username }}</span></div>
            <div class="info-item"><span class="info-label">角色</span>
              <n-tag size="tiny" :type="auth.isRoot ? 'error' : auth.isAdmin ? 'warning' : 'success'" :bordered="false">
                {{ auth.isRoot ? '超级管理员' : auth.isAdmin ? '管理员' : '用户' }}
              </n-tag>
            </div>
            <div class="info-item"><span class="info-label">邮箱</span><span class="info-val">{{ auth.user?.email || '未设置' }}</span></div>
            <div class="info-item"><span class="info-label">分组</span><span class="info-val">{{ auth.user?.group || 'default' }}</span></div>
          </div>
        </n-card>
        <n-card title="兑换码" :bordered="true" size="small" style="margin-top:20px">
          <n-space>
            <n-input v-model:value="redeemKey" placeholder="输入兑换码" size="small" style="flex:1" />
            <n-button type="primary" size="small" @click="doRedeem" :loading="redeemLoading">兑换</n-button>
          </n-space>
        </n-card>
      </n-gi>
      <n-gi>
        <n-card title="使用概览" :bordered="true" size="small">
          <div class="info-list">
            <div class="info-item"><span class="info-label">总日志数</span><span class="info-val">{{ stats.totalLogs.toLocaleString() }}</span></div>
            <div class="info-item"><span class="info-label">总消费额度</span><span class="info-val">{{ stats.totalQuota.toLocaleString() }}</span></div>
            <div class="info-item"><span class="info-label">系统版本</span><span class="info-val">v0.1.0</span></div>
          </div>
          <div style="margin-top:16px">
            <div style="display:flex;justify-content:space-between;font-size:12px;color:var(--n-text-color-3);margin-bottom:4px">
              <span>额度使用率</span>
              <span>{{ auth.user && auth.user.quota > 0 ? Math.round(auth.user.usedQuota / auth.user.quota * 100) : 0 }}%</span>
            </div>
            <div style="height:8px;background:var(--n-color-embedded);border-radius:4px;overflow:hidden">
              <div :style="{ width: (auth.user && auth.user.quota > 0 ? Math.min(100, Math.round(auth.user.usedQuota / auth.user.quota * 100)) : 0) + '%', height: '100%', borderRadius: '4px', background: 'linear-gradient(90deg, #667eea, #764ba2)', transition: 'width .6s ease' }" />
            </div>
          </div>
        </n-card>
        <n-card :bordered="true" size="small" style="margin-top:20px">
          <div style="display:flex;justify-content:space-between;align-items:center">
            <div>
              <div style="font-weight:600;font-size:15px">每日签到</div>
              <div style="font-size:12px;color:var(--n-text-color-3);margin-top:2px">累计签到 {{ checkinStatus.totalCheckins }} 天</div>
            </div>
            <n-button :type="checkinStatus.checkedInToday ? 'default' : 'primary'" size="small" @click="doCheckin" :loading="checkinLoading" :disabled="checkinStatus.checkedInToday">
              {{ checkinStatus.checkedInToday ? '今日已签到' : '立即签到' }}
            </n-button>
          </div>
        </n-card>
      </n-gi>
    </n-grid>
  </AppLayout>
</template>

<style scoped>
.page-header { display: flex; justify-content: space-between; align-items: flex-start; margin-bottom: 24px; }
.page-title { font-size: 24px; font-weight: 700; margin: 0; color: var(--n-text-color); }
.page-subtitle { margin: 4px 0 0; color: var(--n-text-color-3); font-size: 14px; }

.stat-card { border-radius: 12px; transition: transform .2s ease, box-shadow .2s ease; }
.stat-card:hover { transform: translateY(-2px); box-shadow: 0 8px 25px rgba(0,0,0,.08); }
.stat-card-inner { display: flex; justify-content: space-between; align-items: center; }
.stat-label { font-size: 13px; color: var(--n-text-color-3); margin-bottom: 4px; }
.stat-value { font-size: 24px; font-weight: 700; color: var(--n-text-color); }
.stat-icon-box {
  width: 44px; height: 44px; min-width: 44px;
  border-radius: 12px;
  display: flex; align-items: center; justify-content: center;
  color: #fff; font-size: 18px; font-weight: 700;
}

.info-list { display: flex; flex-direction: column; }
.info-item { display: flex; justify-content: space-between; align-items: center; padding: 12px 0; border-bottom: 1px solid var(--n-border-color); }
.info-item:last-child { border-bottom: none; }
.info-label { color: var(--n-text-color-3); font-size: 14px; }
.info-val { font-weight: 500; font-size: 14px; color: var(--n-text-color); }
</style>
