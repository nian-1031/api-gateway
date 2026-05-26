import { createRouter, createWebHistory } from 'vue-router'
import { useAuthStore } from '../stores/auth'

const router = createRouter({
  history: createWebHistory(),
  routes: [
    // Public routes
    { path: '/', name: 'landing', component: () => import('../views/public/LandingPage.vue') },
    { path: '/pricing', name: 'pricing', component: () => import('../views/public/PricingPage.vue') },
    { path: '/setup', name: 'setup', component: () => import('../views/public/SetupPage.vue') },
    { path: '/login', name: 'login', component: () => import('../views/public/LoginPage.vue') },
    { path: '/register', name: 'register', component: () => import('../views/public/RegisterPage.vue') },
    { path: '/status', name: 'status', component: () => import('../views/public/StatusPage.vue') },
    { path: '/oauth/callback/:provider', name: 'oauthCallback', component: () => import('../views/public/OAuthCallbackPage.vue') },

    // User routes (requires auth)
    { path: '/dashboard', name: 'dashboard', component: () => import('../views/dashboard/DashboardPage.vue'), meta: { requiresAuth: true } },
    { path: '/tokens', name: 'tokens', component: () => import('../views/tokens/TokenListPage.vue'), meta: { requiresAuth: true } },
    { path: '/playground', name: 'playground', component: () => import('../views/playground/PlaygroundPage.vue'), meta: { requiresAuth: true } },
    { path: '/logs', name: 'logs', component: () => import('../views/logs/LogListPage.vue'), meta: { requiresAuth: true } },
    { path: '/logs/:id', name: 'logDetail', component: () => import('../views/logs/LogDetailPage.vue'), meta: { requiresAuth: true } },
    { path: '/profile', name: 'profile', component: () => import('../views/profile/ProfilePage.vue'), meta: { requiresAuth: true } },
    { path: '/wallet', name: 'wallet', component: () => import('../views/wallet/WalletPage.vue'), meta: { requiresAuth: true } },
    { path: '/wallet/checkout', name: 'checkout', component: () => import('../views/wallet/CheckoutPage.vue'), meta: { requiresAuth: true } },
    { path: '/subscription', name: 'subscription', component: () => import('../views/subscription/SubscriptionPage.vue'), meta: { requiresAuth: true } },
    { path: '/invite', name: 'invite', component: () => import('../views/profile/InvitePage.vue'), meta: { requiresAuth: true } },

    // Admin routes
    { path: '/admin/channels', name: 'channels', component: () => import('../views/channels/ChannelListPage.vue'), meta: { requiresAuth: true, requiresAdmin: true } },
    { path: '/admin/users', name: 'users', component: () => import('../views/users/UserListPage.vue'), meta: { requiresAuth: true, requiresAdmin: true } },
    { path: '/admin/redemptions', name: 'redemptions', component: () => import('../views/admin/RedemptionPage.vue'), meta: { requiresAuth: true, requiresAdmin: true } },
    { path: '/admin/models', name: 'models', component: () => import('../views/admin/ModelMetaPage.vue'), meta: { requiresAuth: true, requiresAdmin: true } },
    { path: '/admin/topups', name: 'topups', component: () => import('../views/admin/TopUpPage.vue'), meta: { requiresAuth: true, requiresAdmin: true } },
    { path: '/admin/subscriptions', name: 'subPlans', component: () => import('../views/admin/SubscriptionPlanPage.vue'), meta: { requiresAuth: true, requiresAdmin: true } },

    // Root routes
    { path: '/admin/settings', name: 'settings', component: () => import('../views/system/SettingsPage.vue'), meta: { requiresAuth: true, requiresRoot: true } },
    { path: '/admin/oauth', name: 'customOAuth', component: () => import('../views/admin/CustomOAuthPage.vue'), meta: { requiresAuth: true, requiresRoot: true } },

    // Catch-all
    { path: '/:pathMatch(.*)*', redirect: '/' },
  ],
})

router.beforeEach(async (to, _from, next) => {
  const auth = useAuthStore()
  // Fetch user on first load
  if (!auth.user) {
    await auth.fetchSelf()
  }

  if (to.meta.requiresAuth && !auth.loggedIn) {
    return next('/login')
  }
  if (to.meta.requiresAdmin && !auth.isAdmin) {
    return next('/dashboard')
  }
  if (to.meta.requiresRoot && !auth.isRoot) {
    return next('/dashboard')
  }
  // Redirect logged-in users away from login/register
  if (auth.loggedIn && (to.path === '/login' || to.path === '/register' || to.path === '/setup')) {
    return next('/dashboard')
  }
  next()
})

export default router
