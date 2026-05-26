<script setup lang="ts">
import { useRouter } from 'vue-router'
import PublicLayout from '../../components/layout/PublicLayout.vue'
import { NButton, NIcon } from 'naive-ui'
import { CheckmarkCircleOutline, CheckmarkOutline } from '@vicons/ionicons5'
import { h } from 'vue'

const router = useRouter()

const tiers = [
  {
    name: '免费版', price: '0', quota: '1,000',
    desc: '适合个人开发者体验和测试',
    features: [
      '1,000 Token / 月',
      '所有 AI 模型接入',
      'Playground 在线调试',
      '基础用量统计',
      '社区支持',
    ],
    missing: ['自定义渠道', '高级分析', '优先支持'],
  },
  {
    name: '专业版', price: '29', quota: '100,000',
    desc: '适合个人开发者和小型团队',
    popular: true,
    features: [
      '100,000 Token / 月',
      '所有 AI 模型接入',
      'Playground 在线调试',
      '高级用量分析',
      'SSE 流式输出',
      'API 速率限制调整',
      '邮件支持',
    ],
    missing: ['自定义渠道'],
  },
  {
    name: '企业版', price: '199', quota: '1,000,000',
    desc: '适合中大型团队及商业应用',
    features: [
      '1,000,000 Token / 月',
      '所有 AI 模型接入',
      'Playground 在线调试',
      '高级用量分析 + 导出',
      'SSE 流式输出',
      '自定义速率限制',
      '渠道管理 / 自定义渠道',
      '成员管理',
      '优先支持（24h 响应）',
    ],
    missing: [],
  },
]

const faq = [
  { q: 'Token 如何计算？', a: '按各模型输入/输出 Token 数量累加，不同模型消耗比例不同。每使用 1 Token，额度扣除 1。' },
  { q: '支持哪些支付方式？', a: '目前支持支付宝、微信支付，企业版可签合同对公转账。' },
  { q: '可以随时切换套餐吗？', a: '可以，升级立即生效，降级在下一个计费周期生效。未用完的 Token 不支持退款。' },
  { q: '是否支持私有部署？', a: '本项目 100% 开源，可自行 Docker Compose 一键部署，MIT 协议授权。' },
]
</script>

<template>
  <PublicLayout>
    <!-- Header -->
    <section class="pricing-hero">
      <h1>简单透明的定价</h1>
      <p>根据你的用量规模选择适合的套餐，无隐藏费用，随时可升级。</p>
    </section>

    <!-- Pricing Cards -->
    <section class="pricing-grid">
      <div v-for="t in tiers" :key="t.name" class="price-card" :class="{ popular: t.popular }">
        <div v-if="t.popular" class="pop-tag">最受欢迎</div>
        <div class="pc-name">{{ t.name }}</div>
        <div class="pc-price">
          <span class="pcs">¥</span>
          <span class="pcn">{{ t.price }}</span>
          <span class="pcu">/月</span>
        </div>
        <div class="pc-quota">
          <span class="pcq-n">{{ t.quota }}</span>
          <span class="pcq-l"> Token / 月</span>
        </div>
        <p class="pc-desc">{{ t.desc }}</p>
        <n-button
          :type="t.popular ? 'primary' : 'default'"
          block size="large"
          @click="router.push('/register')"
          class="pc-btn"
        >
          {{ t.price === '0' ? '免费注册' : '立即开始' }}
        </n-button>
        <ul class="pc-features">
          <li v-for="f in t.features" :key="f">
            <n-icon size="16" color="#6366f1"><CheckmarkCircleOutline /></n-icon>
            {{ f }}
          </li>
          <li v-for="m in t.missing" :key="m" class="missing">
            <n-icon size="16" color="#c0c8d4"><CheckmarkOutline /></n-icon>
            {{ m }}
          </li>
        </ul>
      </div>
    </section>

    <!-- Comparison -->
    <section class="compare-section">
      <h2>套餐对比</h2>
      <div class="compare-table">
        <table>
          <thead>
            <tr>
              <th>功能</th>
              <th v-for="t in tiers" :key="t.name" :class="{ hpop: t.popular }">{{ t.name }}</th>
            </tr>
          </thead>
          <tbody>
            <tr v-for="row in [
              ['每月 Token', ...tiers.map(t => t.quota)],
              ['AI 模型接入', ...tiers.map(() => '全部')],
              ['SSE 流式', ...tiers.map((_, i) => i === 0 ? '—' : '✓')],
              ['Playground', ...tiers.map(() => '✓')],
              ['用量分析', ...tiers.map((_, i) => ['基础', '高级', '高级+导出'][i])],
              ['API 限流控制', ...tiers.map((_, i) => ['—', '✓', '自定义'][i])],
              ['渠道管理', ...tiers.map((_, i) => ['—', '—', '✓'][i])],
              ['成员管理', ...tiers.map((_, i) => ['—', '—', '✓'][i])],
              ['支持方式', ...['社区', '邮件', '优先 24h']],
            ]" :key="row[0]">
              <td class="row-label">{{ row[0] }}</td>
              <td v-for="(val, j) in row.slice(1)" :key="j" :class="{ hpop: tiers[j].popular }">
                {{ val }}
              </td>
            </tr>
          </tbody>
        </table>
      </div>
    </section>

    <!-- FAQ -->
    <section class="faq-section">
      <h2>常见问题</h2>
      <div class="faq-grid">
        <div v-for="f in faq" :key="f.q" class="faq-item">
          <h4>{{ f.q }}</h4>
          <p>{{ f.a }}</p>
        </div>
      </div>
    </section>

    <!-- Bottom CTA -->
    <section class="cta-section">
      <div class="cta-box">
        <h2>开始免费使用</h2>
        <p>注册即送 1,000 Token，无需绑定信用卡</p>
        <n-button type="primary" size="large" @click="router.push('/register')" class="cta-btn">
          免费注册
        </n-button>
      </div>
    </section>
  </PublicLayout>
</template>

<style scoped>
/* Hero */
.pricing-hero { text-align: center; padding: 80px 32px 48px; }
.pricing-hero h1 { font-size: 40px; font-weight: 800; letter-spacing: -1.5px; color: #0f172a; margin: 0 0 12px; }
.pricing-hero p { font-size: 16px; color: #94a3b8; margin: 0; }

/* Cards */
.pricing-grid {
  display: flex; gap: 24px; justify-content: center;
  max-width: 1080px; margin: 0 auto; padding: 0 32px 80px; flex-wrap: wrap;
}
.price-card {
  flex: 1; min-width: 280px; max-width: 340px;
  padding: 36px 28px; border-radius: 18px; background: #fff;
  border: 1px solid #f1f5f9; text-align: center;
  position: relative; transition: all .2s ease;
}
.price-card.popular {
  border-color: #6366f1; box-shadow: 0 12px 48px rgba(99,102,241,.1);
}
.pop-tag {
  position: absolute; top: -12px; left: 50%; transform: translateX(-50%);
  padding: 4px 16px; border-radius: 12px; font-size: 11px; font-weight: 600;
  background: #6366f1; color: #fff;
}
.pc-name { font-size: 20px; font-weight: 600; color: #0f172a; margin-bottom: 16px; }
.pc-price { margin-bottom: 8px; }
.pcs { font-size: 22px; font-weight: 500; color: #64748b; vertical-align: top; }
.pcn { font-size: 48px; font-weight: 800; color: #0f172a; line-height: 1; }
.pcu { font-size: 14px; color: #94a3b8; }
.pc-quota { margin-bottom: 8px; }
.pcq-n { font-size: 20px; font-weight: 700; color: #6366f1; }
.pcq-l { font-size: 13px; color: #94a3b8; }
.pc-desc { font-size: 14px; color: #94a3b8; margin: 0 0 24px; }
.pc-btn { font-weight: 600; border-radius: 10px; }
.pc-features {
  list-style: none; margin: 28px 0 0; padding: 0;
  text-align: left; border-top: 1px solid #f1f5f9; padding-top: 20px;
}
.pc-features li {
  display: flex; align-items: center; gap: 8px;
  font-size: 13px; color: #475569; padding: 4px 0;
}
.pc-features li.missing { color: #c0c8d4; }

/* Comparison Table */
.compare-section { max-width: 900px; margin: 0 auto; padding: 0 32px 80px; }
.compare-section h2 { text-align: center; font-size: 28px; font-weight: 700; color: #0f172a; margin: 0 0 40px; }
.compare-table { overflow-x: auto; }
.compare-table table { width: 100%; border-collapse: collapse; }
.compare-table th, .compare-table td {
  padding: 12px 20px; text-align: center; font-size: 14px;
}
.compare-table thead th {
  font-weight: 600; color: #64748b; font-size: 15px;
  border-bottom: 1px solid #f1f5f9; padding-bottom: 16px;
}
.compare-table thead th:first-child { text-align: left; }
.compare-table thead th.hpop { color: #6366f1; }
.compare-table tbody td {
  border-bottom: 1px solid #f8fafc; color: #475569;
}
.compare-table tbody .row-label { text-align: left; color: #334155; font-weight: 500; }
.compare-table tbody td.hpop { background: rgba(99,102,241,.02); font-weight: 500; color: #6366f1; }

/* FAQ */
.faq-section { max-width: 800px; margin: 0 auto; padding: 0 32px 80px; }
.faq-section h2 { text-align: center; font-size: 28px; font-weight: 700; color: #0f172a; margin: 0 0 40px; }
.faq-grid { display: grid; grid-template-columns: repeat(2, 1fr); gap: 32px; }
.faq-item h4 { font-size: 15px; font-weight: 600; color: #1e293b; margin: 0 0 8px; }
.faq-item p { font-size: 14px; color: #94a3b8; line-height: 1.7; margin: 0; }

/* CTA */
.cta-section { max-width: 800px; margin: 0 auto; padding: 0 32px 80px; text-align: center; }
.cta-box {
  background: linear-gradient(135deg, #6366f1, #8b5cf6);
  border-radius: 20px; padding: 64px 32px; color: #fff;
}
.cta-box h2 { font-size: 32px; font-weight: 700; margin: 0 0 8px; }
.cta-box p { font-size: 16px; opacity: .8; margin: 0 0 28px; }
.cta-btn { font-weight: 600; padding: 0 40px; }

@media (max-width: 768px) {
  .pricing-grid { flex-direction: column; align-items: center; }
  .faq-grid { grid-template-columns: 1fr; }
}
</style>
