<script setup lang="ts">
import { useRouter } from 'vue-router'
import { useAuthStore } from '../../stores/auth'
import PublicLayout from '../../components/layout/PublicLayout.vue'
import { NButton, NGrid, NGi, NIcon, NSpace } from 'naive-ui'
import {
  LayersOutline, FlashOutline, ShieldCheckmarkOutline,
  AnalyticsOutline, ServerOutline, CodeSlashOutline,
} from '@vicons/ionicons5'
import { h, type Component } from 'vue'

const router = useRouter()
const auth = useAuthStore()

function icon(c: Component) { return () => h(NIcon, { size: 24 }, { default: () => h(c) }) }

const features = [
  { icon: LayersOutline, title: '多模型聚合', desc: '一次接入 GPT、Claude、Gemini、DeepSeek 等 50+ 模型，统一 API 格式调用。' },
  { icon: FlashOutline, title: '极速中继', desc: '全球边缘节点加速，请求延迟低于 10ms，99.9% 可用性 SLA 保障。' },
  { icon: ShieldCheckmarkOutline, title: '智能限流', desc: '按用户/Token 多维度限流，过载自动降级，保障服务稳定。' },
  { icon: AnalyticsOutline, title: '用量分析', desc: '精细化 Token 计费，实时用量统计，多维度趋势图表一目了然。' },
  { icon: ServerOutline, title: '多渠道容灾', desc: '负载均衡 + 自动故障切换，单渠道不可用时无缝转移到备用渠道。' },
  { icon: CodeSlashOutline, title: '开发者友好', desc: '兼容 OpenAI SDK，一行代码切换，提供 Playground 在线调试工具。' },
]

const stats = [
  { n: '50+', l: 'AI 模型' },
  { n: '10ms', l: '平均延迟' },
  { n: '99.9%', l: '可用性' },
  { n: '∞', l: '无限扩展' },
]

const plans = [
  { name: '免费版', price: '0', quota: '1,000', desc: '个人开发者体验', popular: false, color: '#64748b' },
  { name: '专业版', price: '29', quota: '100,000', desc: '个人开发者和小团队', popular: true, color: '#6366f1' },
  { name: '企业版', price: '199', quota: '1,000,000', desc: '中大型团队和业务系统', popular: false, color: '#0f172a' },
]
</script>

<template>
  <PublicLayout>
    <!-- Hero -->
    <section class="hero">
      <div class="hero-bg"></div>
      <div class="hero-content">
        <div class="hero-tag">AI API Gateway</div>
        <h1 class="hero-title">
          一次接入，<br />
          <span class="hero-gradient">无限模型</span> 自由调用
        </h1>
        <p class="hero-subtitle">
          统一 API 网关，聚合 GPT-4、Claude、Gemini、DeepSeek 等主流大语言模型，<br />
          兼容 OpenAI SDK，零代码改造成本，分钟级接入。
        </p>
        <n-space justify="center" size="medium">
          <n-button type="primary" size="large" @click="router.push(auth.loggedIn ? '/dashboard' : '/register')" class="cta-primary">
            {{ auth.loggedIn ? '进入控制台' : '免费开始使用' }}
          </n-button>
          <n-button size="large" @click="router.push('/pricing')" class="cta-outline">
            查看定价
          </n-button>
        </n-space>
        <div class="hero-stats">
          <div v-for="s in stats" :key="s.l" class="hero-stat">
            <span class="hero-stat-n">{{ s.n }}</span>
            <span class="hero-stat-l">{{ s.l }}</span>
          </div>
        </div>
      </div>
    </section>

    <!-- Features -->
    <section class="section features">
      <div class="sec-label">核心能力</div>
      <h2 class="sec-title">为什么选择 AI Gateway</h2>
      <p class="sec-subtitle">为 AI 应用打造的专业 API 网关基础设施</p>
      <div class="features-grid">
        <div v-for="f in features" :key="f.title" class="feature-card">
          <div class="feat-icon"><n-icon :size="24"><component :is="f.icon" /></n-icon></div>
          <h3>{{ f.title }}</h3>
          <p>{{ f.desc }}</p>
        </div>
      </div>
    </section>

    <!-- Pricing Preview -->
    <section class="section pricing-preview">
      <div class="sec-label">灵活定价</div>
      <h2 class="sec-title">从今天开始，按需选择</h2>
      <p class="sec-subtitle">所有套餐均支持 API 调用，无隐藏费用</p>
      <div class="pricing-row">
        <div v-for="p in plans" :key="p.name" class="plan-card" :class="{ popular: p.popular }">
          <div v-if="p.popular" class="popular-tag">最受欢迎</div>
          <div class="plan-name">{{ p.name }}</div>
          <div class="plan-price">
            <span class="price-symbol">¥</span>
            <span class="price-num">{{ p.price }}</span>
            <span class="price-unit">/月</span>
          </div>
          <div class="plan-quota">
            <span class="quota-num">{{ p.quota }}</span>
            <span class="quota-label">Token / 月</span>
          </div>
          <div class="plan-desc">{{ p.desc }}</div>
          <n-button
            :type="p.popular ? 'primary' : 'default'"
            block size="large"
            @click="router.push('/register')"
            class="plan-btn"
          >
            {{ p.price === '0' ? '免费注册' : '立即开始' }}
          </n-button>
        </div>
      </div>
    </section>

    <!-- CTA -->
    <section class="section cta">
      <div class="cta-box">
        <h2>准备好开始了？</h2>
        <p>注册即送 1,000 Token，无需绑定信用卡。</p>
        <n-button type="primary" size="large" @click="router.push('/register')" class="cta-primary" style="padding:0 40px">
          免费注册
        </n-button>
      </div>
    </section>
  </PublicLayout>
</template>

<style scoped>
/* Hero */
.hero {
  position: relative; overflow: hidden;
  padding: 120px 32px 80px; text-align: center;
}
.hero-bg {
  position: absolute; inset: 0;
  background:
    radial-gradient(ellipse 60% 50% at 50% -20%, rgba(99,102,241,.08), transparent),
    radial-gradient(ellipse 40% 60% at 80% 80%, rgba(139,92,246,.06), transparent);
  pointer-events: none;
}
.hero-content { position: relative; max-width: 720px; margin: 0 auto; }
.hero-tag {
  display: inline-block; padding: 4px 14px; border-radius: 20px;
  font-size: 12px; font-weight: 600; color: #6366f1;
  background: rgba(99,102,241,.08); margin-bottom: 24px; letter-spacing: .5px;
}
.hero-title {
  font-size: 56px; font-weight: 800; letter-spacing: -2px;
  line-height: 1.15; color: #0f172a; margin: 0 0 20px;
}
.hero-gradient {
  background: linear-gradient(135deg, #6366f1, #8b5cf6, #a78bfa);
  -webkit-background-clip: text; -webkit-text-fill-color: transparent;
}
.hero-subtitle {
  font-size: 16px; color: #64748b; line-height: 1.8;
  margin: 0 0 36px; max-width: 540px; margin-left: auto; margin-right: auto;
}
.cta-primary { font-weight: 600; height: 44px; padding: 0 32px; border-radius: 10px; }
.cta-outline { font-weight: 500; height: 44px; border-radius: 10px; }

.hero-stats {
  display: flex; justify-content: center; gap: 60px;
  margin-top: 64px; padding-top: 48px; border-top: 1px solid #f1f5f9;
}
.hero-stat-n { display: block; font-size: 28px; font-weight: 700; color: #0f172a; }
.hero-stat-l { display: block; font-size: 13px; color: #94a3b8; margin-top: 2px; }

/* Sections */
.section { padding: 80px 32px; max-width: 1200px; margin: 0 auto; }
.sec-label {
  text-align: center; font-size: 12px; font-weight: 600; letter-spacing: 1.5px;
  color: #6366f1; text-transform: uppercase; margin-bottom: 12px;
}
.sec-title { text-align: center; font-size: 36px; font-weight: 700; letter-spacing: -1px; color: #0f172a; margin: 0 0 12px; }
.sec-subtitle { text-align: center; font-size: 15px; color: #94a3b8; margin: 0 0 48px; }

/* Features Grid */
.features-grid {
  display: grid; grid-template-columns: repeat(3, 1fr); gap: 20px;
}
.feature-card {
  padding: 32px 28px; border-radius: 14px;
  border: 1px solid #f1f5f9; background: #fff;
  transition: all .2s ease;
}
.feature-card:hover {
  border-color: #e2e8f0;
  box-shadow: 0 8px 30px rgba(0,0,0,.04);
  transform: translateY(-2px);
}
.feat-icon {
  width: 48px; height: 48px; border-radius: 12px;
  background: linear-gradient(135deg, rgba(99,102,241,.1), rgba(139,92,246,.1));
  display: flex; align-items: center; justify-content: center;
  color: #6366f1; margin-bottom: 16px;
}
.feature-card h3 { font-size: 16px; font-weight: 600; color: #1e293b; margin: 0 0 8px; }
.feature-card p { font-size: 14px; color: #94a3b8; line-height: 1.7; margin: 0; }

/* Pricing Preview */
.pricing-preview { background: #fafafa; max-width: none; padding: 80px 32px; }
.pricing-row {
  display: flex; gap: 20px; justify-content: center;
  max-width: 1000px; margin: 0 auto; flex-wrap: wrap;
}
.plan-card {
  flex: 1; min-width: 260px; max-width: 300px;
  padding: 32px 28px; border-radius: 16px; background: #fff;
  border: 1px solid #f1f5f9; text-align: center;
  position: relative; transition: all .2s ease;
}
.plan-card.popular {
  border-color: #6366f1; box-shadow: 0 8px 40px rgba(99,102,241,.12);
  transform: scale(1.03);
}
.popular-tag {
  position: absolute; top: -12px; left: 50%; transform: translateX(-50%);
  padding: 3px 14px; border-radius: 12px; font-size: 11px; font-weight: 600;
  background: #6366f1; color: #fff;
}
.plan-name { font-size: 18px; font-weight: 600; color: #0f172a; margin-bottom: 16px; }
.plan-price { margin-bottom: 12px; }
.price-symbol { font-size: 20px; font-weight: 500; color: #64748b; vertical-align: top; }
.price-num { font-size: 44px; font-weight: 800; color: #0f172a; line-height: 1; }
.price-unit { font-size: 14px; color: #94a3b8; }
.plan-quota { margin-bottom: 8px; }
.quota-num { font-size: 18px; font-weight: 600; color: #6366f1; }
.quota-label { font-size: 13px; color: #94a3b8; margin-left: 4px; }
.plan-desc { font-size: 13px; color: #94a3b8; margin-bottom: 24px; }
.plan-btn { font-weight: 600; border-radius: 10px; }

/* CTA */
.cta { text-align: center; }
.cta-box {
  background: linear-gradient(135deg, #6366f1, #8b5cf6);
  border-radius: 20px; padding: 64px 32px; color: #fff;
}
.cta-box h2 { font-size: 32px; font-weight: 700; margin: 0 0 8px; }
.cta-box p { font-size: 16px; opacity: .8; margin: 0 0 28px; }

@media (max-width: 768px) {
  .hero-title { font-size: 36px; }
  .features-grid { grid-template-columns: 1fr; }
  .hero-stats { gap: 32px; flex-wrap: wrap; }
}
</style>
