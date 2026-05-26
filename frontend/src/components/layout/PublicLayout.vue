<script setup lang="ts">
import { ref } from 'vue'
import { useRouter } from 'vue-router'
import { useAuthStore } from '../../stores/auth'
import { NButton, NSpace } from 'naive-ui'

const router = useRouter()
const auth = useAuthStore()
const scrolled = ref(false)

if (typeof window !== 'undefined') {
  window.addEventListener('scroll', () => {
    scrolled.value = window.scrollY > 20
  })
}
</script>

<template>
  <div class="public-root">
    <!-- Header -->
    <header class="public-header" :class="{ scrolled }">
      <div class="header-inner">
        <div class="header-left" @click="router.push('/')" style="cursor:pointer">
          <div class="h-logo">
            <svg viewBox="0 0 24 24" fill="none" class="h-logo-svg">
              <path d="M12 2L2 7l10 5 10-5-10-5zM2 17l10 5 10-5M2 12l10 5 10-5" stroke="currentColor" stroke-width="1.5" stroke-linecap="round" stroke-linejoin="round"/>
            </svg>
          </div>
          <span class="h-brand">Gateway</span>
          <span class="h-badge">AI</span>
        </div>
        <nav class="header-nav">
          <a href="/pricing" @click.prevent="router.push('/pricing')">定价</a>
          <a href="/status" @click.prevent="router.push('/status')">服务状态</a>
          <a href="https://github.com/QuantumNous/new-api" target="_blank">文档</a>
        </nav>
        <div class="header-right">
          <n-space size="small" v-if="!auth.loggedIn">
            <n-button text @click="router.push('/login')">登录</n-button>
            <n-button type="primary" size="small" @click="router.push('/register')" class="btn-register">免费注册</n-button>
          </n-space>
          <n-button v-else type="primary" size="small" @click="router.push('/dashboard')">进入控制台</n-button>
        </div>
      </div>
    </header>

    <!-- Content -->
    <main class="public-main">
      <slot />
    </main>

    <!-- Footer -->
    <footer class="public-footer">
      <div class="footer-inner">
        <div class="footer-grid">
          <div class="footer-brand">
            <div class="f-logo">G</div>
            <p>统一 AI API 网关，一次接入，访问所有主流大语言模型。</p>
          </div>
          <div class="footer-col">
            <h4>产品</h4>
            <a href="/pricing" @click.prevent="router.push('/pricing')">定价</a>
            <a href="/status" @click.prevent="router.push('/status')">服务状态</a>
          </div>
          <div class="footer-col">
            <h4>资源</h4>
            <a href="#">API 文档</a>
            <a href="#">快速开始</a>
          </div>
          <div class="footer-col">
            <h4>支持</h4>
            <a href="#">GitHub</a>
            <a href="#">联系我们</a>
          </div>
        </div>
        <div class="footer-bottom">
          <span>© 2026 AI Gateway. All rights reserved.</span>
        </div>
      </div>
    </footer>
  </div>
</template>

<style scoped>
.public-root { min-height: 100vh; display: flex; flex-direction: column; background: #fff; }

/* Header */
.public-header {
  position: fixed; top: 0; left: 0; right: 0; z-index: 100;
  height: 64px; display: flex; align-items: center;
  background: transparent; transition: all .2s ease;
}
.public-header.scrolled {
  background: rgba(255,255,255,.85); backdrop-filter: blur(12px);
  border-bottom: 1px solid #f1f5f9;
}
.header-inner {
  width: 100%; max-width: 1200px; margin: 0 auto;
  display: flex; align-items: center; justify-content: space-between;
  padding: 0 32px;
}
.header-left { display: flex; align-items: center; gap: 8px; }
.h-logo {
  width: 32px; height: 32px; border-radius: 8px;
  background: linear-gradient(135deg, #6366f1, #8b5cf6);
  display: flex; align-items: center; justify-content: center;
  color: #fff; box-shadow: 0 4px 12px rgba(99,102,241,.3);
}
.h-logo-svg { width: 18px; height: 18px; }
.h-brand { font-size: 18px; font-weight: 700; color: #0f172a; }
.h-badge {
  font-size: 10px; font-weight: 600; padding: 1px 5px; border-radius: 4px;
  background: rgba(99,102,241,.12); color: #6366f1;
}
.header-nav { display: flex; gap: 32px; }
.header-nav a {
  font-size: 14px; color: #64748b; text-decoration: none; font-weight: 450;
  transition: color .15s;
}
.header-nav a:hover { color: #1e293b; }
.header-right { display: flex; align-items: center; }
.btn-register { font-weight: 600; }

/* Footer */
.public-footer {
  margin-top: auto; border-top: 1px solid #f1f5f9;
  background: #fafafa; padding: 64px 0 32px;
}
.footer-inner { max-width: 1200px; margin: 0 auto; padding: 0 32px; }
.footer-grid { display: flex; gap: 80px; margin-bottom: 48px; }
.footer-brand { max-width: 260px; }
.f-logo {
  width: 36px; height: 36px; border-radius: 8px;
  background: linear-gradient(135deg, #6366f1, #8b5cf6);
  color: #fff; display: flex; align-items: center; justify-content: center;
  font-weight: 700; font-size: 18px; margin-bottom: 12px;
}
.footer-brand p { font-size: 13px; color: #94a3b8; line-height: 1.7; margin: 0; }
.footer-col h4 { font-size: 13px; font-weight: 600; color: #334155; margin: 0 0 12px; }
.footer-col a {
  display: block; font-size: 13px; color: #94a3b8; text-decoration: none;
  margin-bottom: 8px; transition: color .15s;
}
.footer-col a:hover { color: #6366f1; }
.footer-bottom { border-top: 1px solid #f1f5f9; padding-top: 24px; }
.footer-bottom span { font-size: 12px; color: #c0c8d4; }

.public-main { padding-top: 64px; }
</style>
