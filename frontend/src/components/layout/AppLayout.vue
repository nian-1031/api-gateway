<script setup lang="ts">
import { ref, computed, h, type Component } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import { useAuthStore } from '../../stores/auth'
import {
  NLayout, NLayoutSider, NLayoutContent, NLayoutHeader,
  NMenu, NButton, NSpace, NAvatar, NDropdown, NBreadcrumb, NBreadcrumbItem,
  NTag, NIcon, NTooltip,
} from 'naive-ui'
import { RouterLink } from 'vue-router'
import type { MenuOption } from 'naive-ui'
import {
  SpeedometerOutline, KeyOutline, ChatbubbleEllipsesOutline,
  ServerOutline, PeopleOutline, SettingsOutline,
  DocumentTextOutline, LogOutOutline, PersonOutline,
  GiftOutline, GridOutline, WalletOutline, CardOutline,
  ChevronBack, ChevronForward, LayersOutline, ReceiptOutline,
  ShieldCheckmarkOutline, LogInOutline,
} from '@vicons/ionicons5'

const router = useRouter()
const route = useRoute()
const auth = useAuthStore()
const collapsed = ref(false)

function renderIcon(icon: Component) {
  return () => h(NIcon, null, { default: () => h(icon) })
}

const menuOptions: MenuOption[] = [
  { label: () => h(RouterLink, { to: '/dashboard' }, { default: () => '仪表盘' }), key: 'dashboard', icon: renderIcon(SpeedometerOutline) },
  { label: () => h(RouterLink, { to: '/tokens' }, { default: () => 'API 密钥' }), key: 'tokens', icon: renderIcon(KeyOutline) },
  { label: () => h(RouterLink, { to: '/playground' }, { default: () => 'AI 调试' }), key: 'playground', icon: renderIcon(ChatbubbleEllipsesOutline) },
  { label: () => h(RouterLink, { to: '/logs' }, { default: () => '请求日志' }), key: 'logs', icon: renderIcon(DocumentTextOutline) },
  { label: () => h(RouterLink, { to: '/wallet' }, { default: () => '我的钱包' }), key: 'wallet', icon: renderIcon(WalletOutline) },
  { label: () => h(RouterLink, { to: '/subscription' }, { default: () => '订阅管理' }), key: 'subscription', icon: renderIcon(ReceiptOutline) },
  { label: () => h(RouterLink, { to: '/invite' }, { default: () => '邀请返利' }), key: 'invite', icon: renderIcon(GiftOutline) },
]

if (auth.isAdmin) {
  menuOptions.push(
    { key: 'gap', type: 'divider' },
    { label: () => h(RouterLink, { to: '/admin/channels' }, { default: () => '渠道管理' }), key: 'channels', icon: renderIcon(ServerOutline) },
    { label: () => h(RouterLink, { to: '/admin/users' }, { default: () => '用户管理' }), key: 'users', icon: renderIcon(PeopleOutline) },
    { label: () => h(RouterLink, { to: '/admin/redemptions' }, { default: () => '兑换码' }), key: 'redemptions', icon: renderIcon(GiftOutline) },
    { label: () => h(RouterLink, { to: '/admin/models' }, { default: () => '模型元数据' }), key: 'models', icon: renderIcon(GridOutline) },
    { label: () => h(RouterLink, { to: '/admin/topups' }, { default: () => '充值记录' }), key: 'topups', icon: renderIcon(CardOutline) },
    { label: () => h(RouterLink, { to: '/admin/subscriptions' }, { default: () => '订阅套餐' }), key: 'subPlans', icon: renderIcon(LayersOutline) },
  )
}

if (auth.isRoot) {
  menuOptions.push(
    { label: () => h(RouterLink, { to: '/admin/settings' }, { default: () => '系统设置' }), key: 'settings', icon: renderIcon(SettingsOutline) },
    { label: () => h(RouterLink, { to: '/admin/oauth' }, { default: () => '自定义 OAuth' }), key: 'customOAuth', icon: renderIcon(ShieldCheckmarkOutline) },
  )
}

function currentKey(): string {
  const p = route.path
  if (p.startsWith('/admin/channels')) return 'channels'
  if (p.startsWith('/admin/users')) return 'users'
  if (p.startsWith('/admin/topups')) return 'topups'
  if (p.startsWith('/admin/models')) return 'models'
  if (p.startsWith('/admin/redemptions')) return 'redemptions'
  if (p.startsWith('/admin/settings')) return 'settings'
  if (p.startsWith('/admin/subscriptions')) return 'subPlans'
  if (p.startsWith('/admin/oauth')) return 'customOAuth'
  if (p.startsWith('/tokens')) return 'tokens'
  if (p.startsWith('/playground')) return 'playground'
  if (p.startsWith('/logs')) return 'logs'
  if (p.startsWith('/wallet')) return 'wallet'
  if (p.startsWith('/subscription')) return 'subscription'
  if (p.startsWith('/invite')) return 'invite'
  return 'dashboard'
}

const breadcrumbs = computed(() => {
  const p = route.path
  const items: { label: string; path?: string }[] = [{ label: '首页', path: '/dashboard' }]
  if (p.startsWith('/admin/channels')) items.push({ label: '渠道管理' })
  else if (p.startsWith('/admin/users')) items.push({ label: '用户管理' })
  else if (p.startsWith('/admin/redemptions')) items.push({ label: '兑换码' })
  else if (p.startsWith('/admin/models')) items.push({ label: '模型元数据' })
  else if (p.startsWith('/admin/topups')) items.push({ label: '充值记录' })
  else if (p.startsWith('/admin/settings')) items.push({ label: '系统设置' })
  else if (p.startsWith('/admin/subscriptions')) items.push({ label: '订阅套餐' })
  else if (p.startsWith('/admin/oauth')) items.push({ label: '自定义 OAuth' })
  else if (p.startsWith('/tokens')) items.push({ label: 'API 密钥' })
  else if (p.startsWith('/playground')) items.push({ label: 'AI 调试' })
  else if (p.startsWith('/logs')) items.push({ label: '请求日志' })
  else if (p.startsWith('/wallet')) items.push({ label: '我的钱包' })
  else if (p.startsWith('/subscription')) items.push({ label: '订阅管理' })
  else if (p.startsWith('/invite')) items.push({ label: '邀请返利' })
  else if (p.startsWith('/logs/')) items.push({ label: '请求日志', path: '/logs' }, { label: '详情' })
  else if (p.startsWith('/profile')) items.push({ label: '个人信息' })
  else if (p === '/dashboard') { /* just home */ }
  return items
})

async function handleLogout() {
  await auth.logout()
  router.push('/login')
}

const userMenuOptions = [
  { label: '个人信息', key: 'profile', icon: renderIcon(PersonOutline) },
  { type: 'divider' as const, key: 'd1' },
  { label: '退出登录', key: 'logout', icon: renderIcon(LogOutOutline) },
]

function handleUserSelect(key: string) {
  if (key === 'logout') handleLogout()
  if (key === 'profile') router.push('/profile')
}

const roleLabel = computed(() => {
  if (auth.isRoot) return '超级管理员'
  if (auth.isAdmin) return '管理员'
  return '用户'
})

const roleType = computed(() => {
  if (auth.isRoot) return 'error' as const
  if (auth.isAdmin) return 'warning' as const
  return 'success' as const
})
</script>

<template>
  <n-layout style="height:100vh" has-sider>
    <!-- Dark Sidebar -->
    <n-layout-sider
      bordered
      :width="240"
      :collapsed-width="68"
      :collapsed="collapsed"
      :show-trigger="false"
      :native-scrollbar="false"
      class="app-sider"
    >
      <!-- Logo + Collapse -->
      <div class="sider-head" :class="{ collapsed }">
        <div class="sider-logo" :class="{ collapsed }">
          <div class="logo-icon">
            <svg viewBox="0 0 24 24" fill="none" class="logo-svg">
              <path d="M12 2L2 7l10 5 10-5-10-5zM2 17l10 5 10-5M2 12l10 5 10-5" stroke="currentColor" stroke-width="1.5" stroke-linecap="round" stroke-linejoin="round"/>
            </svg>
          </div>
          <transition name="fade">
            <div v-if="!collapsed" class="logo-text">
              <span class="logo-title">Gateway</span>
              <span class="logo-badge">AI</span>
            </div>
          </transition>
        </div>
        <n-tooltip trigger="hover" :disabled="!collapsed">
          <template #trigger>
            <div class="collapse-btn" @click="collapsed = !collapsed">
              <n-icon :size="18" class="collapse-icon">
                <ChevronBack v-if="!collapsed" />
                <ChevronForward v-else />
              </n-icon>
            </div>
          </template>
          {{ collapsed ? '展开菜单' : '收起菜单' }}
        </n-tooltip>
      </div>

      <!-- Menu -->
      <div class="sider-menu">
        <n-menu
          :options="menuOptions"
          :value="currentKey()"
          :collapsed="collapsed"
          :collapsed-width="68"
          :collapsed-icon-size="22"
          :indent="20"
          :root-indent="16"
          style="background: transparent"
        />
      </div>

      <!-- Footer -->
      <div class="sider-foot" :class="{ collapsed }">
        <div class="sider-foot-line"></div>
        <div v-if="!collapsed" class="sider-foot-info">
          <span class="foot-version">v0.1.0</span>
          <span class="foot-dot">·</span>
          <span class="foot-role">{{ roleLabel }}</span>
        </div>
        <div v-else class="sider-foot-dot-mini"></div>
      </div>
    </n-layout-sider>

    <!-- Right Content -->
    <n-layout class="main-layout">
      <!-- Header -->
      <n-layout-header bordered class="main-header">
        <div class="header-left">
          <n-breadcrumb>
            <template v-for="(item, i) in breadcrumbs" :key="i">
              <n-breadcrumb-item>
                <RouterLink v-if="item.path" :to="item.path" class="breadcrumb-link">
                  {{ item.label }}
                </RouterLink>
                <span v-else class="breadcrumb-current">{{ item.label }}</span>
              </n-breadcrumb-item>
            </template>
          </n-breadcrumb>
        </div>

        <div class="header-right">
          <n-tag :type="roleType" size="small" :bordered="false" round>{{ roleLabel }}</n-tag>
          <n-dropdown :options="userMenuOptions" @select="handleUserSelect" placement="bottom-end">
            <div class="user-trigger">
              <n-avatar
                size="small"
                class="user-avatar"
              >
                {{ auth.user?.username?.charAt(0)?.toUpperCase() }}
              </n-avatar>
              <span class="user-name">{{ auth.user?.username }}</span>
            </div>
          </n-dropdown>
        </div>
      </n-layout-header>

      <!-- Content -->
      <n-layout-content class="main-content">
        <slot />
      </n-layout-content>
    </n-layout>
  </n-layout>
</template>

<style>
/* === Sidebar global overrides === */
.app-sider {
  background: #0f172a !important;
  --n-sider-toggle-button-color: transparent !important;
  --n-sider-toggle-button-border: none !important;
}

/* Menu items */
.app-sider .n-menu .n-menu-item-content {
  color: rgba(255,255,255,.55) !important;
  border-radius: 8px;
  margin: 0 8px;
  transition: all .15s ease;
}
.app-sider .n-menu .n-menu-item-content:hover {
  color: #e2e8f0 !important;
  background: rgba(255,255,255,.06) !important;
}
.app-sider .n-menu .n-menu-item-content--selected {
  color: #fff !important;
  background: rgba(99,102,241,.18) !important;
}
.app-sider .n-menu .n-menu-item-content .n-icon {
  color: rgba(255,255,255,.35) !important;
}
.app-sider .n-menu .n-menu-item-content--selected .n-icon {
  color: #818cf8 !important;
}
/* Remove the old right border approach */

/* Dividers — invisible spacer, no visible bar */
.app-sider .n-menu .n-menu-divider {
  margin: 6px 16px 2px !important;
  padding: 0 !important;
  border: none !important;
  font-size: 0;
  height: 0;
  pointer-events: none;
}

/* Collapsed mode icon centering */
.app-sider .n-menu.n-menu--collapsed .n-menu-item-content {
  justify-content: center;
  padding: 0 !important;
  margin: 0 12px;
}
</style>

<style scoped>
/* === Logo area === */
.sider-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 20px 16px 16px;
}
.sider-head.collapsed {
  flex-direction: column;
  gap: 12px;
  padding: 20px 0 12px;
}
.sider-logo {
  display: flex;
  align-items: center;
  gap: 10px;
  min-width: 0;
}
.sider-logo.collapsed {
  justify-content: center;
}
.logo-icon {
  width: 36px;
  height: 36px;
  min-width: 36px;
  border-radius: 10px;
  background: linear-gradient(135deg, #6366f1, #8b5cf6);
  display: flex;
  align-items: center;
  justify-content: center;
  color: #fff;
  box-shadow: 0 4px 16px rgba(99,102,241,.35);
}
.logo-svg {
  width: 20px;
  height: 20px;
}
.logo-text {
  display: flex;
  align-items: center;
  gap: 6px;
  overflow: hidden;
  white-space: nowrap;
}
.logo-title {
  color: #fff;
  font-size: 17px;
  font-weight: 700;
  letter-spacing: -.3px;
}
.logo-badge {
  font-size: 10px;
  font-weight: 600;
  padding: 1px 5px;
  border-radius: 4px;
  background: rgba(99,102,241,.25);
  color: #a5b4fc;
  letter-spacing: .5px;
}

/* Collapse button */
.collapse-btn {
  width: 28px;
  height: 28px;
  border-radius: 6px;
  display: flex;
  align-items: center;
  justify-content: center;
  cursor: pointer;
  color: rgba(255,255,255,.35);
  transition: all .15s ease;
}
.collapse-btn:hover {
  background: rgba(255,255,255,.08);
  color: rgba(255,255,255,.7);
}
.collapse-icon {
  transition: transform .2s ease;
}

/* === Menu area === */
.sider-menu {
  flex: 1;
  overflow-y: auto;
  padding: 4px 0;
}

/* === Footer === */
.sider-foot {
  padding: 12px 16px 16px;
}
.sider-foot.collapsed {
  display: flex;
  justify-content: center;
  padding: 12px 0 16px;
}
.sider-foot-line {
  height: 1px;
  background: rgba(255,255,255,.06);
  margin-bottom: 12px;
}
.sider-foot.collapsed .sider-foot-line {
  display: none;
}
.sider-foot-info {
  display: flex;
  align-items: center;
  gap: 4px;
  font-size: 11px;
  color: rgba(255,255,255,.25);
}
.foot-dot {
  color: rgba(255,255,255,.15);
}
.sider-foot-dot-mini {
  width: 4px;
  height: 4px;
  border-radius: 50%;
  background: rgba(99,102,241,.4);
}

/* === Main header === */
.main-layout {
  background: #f8fafc;
}
.main-header {
  height: 56px;
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 0 28px;
  background: #fff;
  border-bottom: 1px solid #f1f5f9;
}
.header-left {
  display: flex;
  align-items: center;
}
.breadcrumb-link {
  text-decoration: none;
  color: #64748b;
  font-size: 13px;
  transition: color .15s;
}
.breadcrumb-link:hover {
  color: #6366f1;
}
.breadcrumb-current {
  color: #1e293b;
  font-size: 13px;
  font-weight: 500;
}

.header-right {
  display: flex;
  align-items: center;
  gap: 16px;
}

.user-trigger {
  display: flex;
  align-items: center;
  gap: 8px;
  cursor: pointer;
  padding: 4px 8px;
  border-radius: 8px;
  transition: background .15s;
}
.user-trigger:hover {
  background: #f1f5f9;
}
.user-avatar {
  background: linear-gradient(135deg, #6366f1, #8b5cf6);
  color: #fff;
  font-weight: 600;
}
.user-name {
  font-size: 14px;
  font-weight: 500;
  color: #334155;
}

/* === Content === */
.main-content {
  padding: 28px;
  min-height: calc(100vh - 56px);
  overflow-y: auto;
}

/* === Transitions === */
.fade-enter-active, .fade-leave-active {
  transition: opacity .15s ease;
}
.fade-enter-from, .fade-leave-to {
  opacity: 0;
}
</style>
