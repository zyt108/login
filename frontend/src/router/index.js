import { createRouter, createWebHistory } from 'vue-router'
import { useAuthStore } from '../stores/auth'

const routes = [
  { path: '/', name: 'home', component: () => import('../views/HomeView.vue') },
  { path: '/products', name: 'products', component: () => import('../views/ProductListView.vue') },
  { path: '/products/:id', name: 'product-detail', component: () => import('../views/ProductDetailView.vue') },
  { path: '/login', name: 'login', component: () => import('../views/LoginView.vue'), meta: { guest: true } },
  { path: '/forgot-password', name: 'forgot-password', component: () => import('../views/ForgotPasswordView.vue'), meta: { guest: true } },
  { path: '/register', name: 'register', component: () => import('../views/RegisterView.vue'), meta: { guest: true } },
  { path: '/merchant/login', name: 'merchant-login', component: () => import('../views/MerchantLoginView.vue'), meta: { guest: true } },
  { path: '/merchant/register', name: 'merchant-register', component: () => import('../views/MerchantRegisterView.vue'), meta: { guest: true } },
  { path: '/merchant', name: 'merchant', component: () => import('../views/MerchantDashboardView.vue'), meta: { requiresAuth: true, requiresMerchant: true } },
  { path: '/cart', name: 'cart', component: () => import('../views/CartView.vue'), meta: { requiresAuth: true, requiresUser: true } },
  { path: '/checkout', name: 'checkout', component: () => import('../views/CheckoutView.vue'), meta: { requiresAuth: true, requiresUser: true } },
  { path: '/orders', name: 'orders', component: () => import('../views/OrderListView.vue'), meta: { requiresAuth: true, requiresUser: true } },
  { path: '/orders/:id', name: 'order-detail', component: () => import('../views/OrderDetailView.vue'), meta: { requiresAuth: true, requiresUser: true } },
  { path: '/admin/orders/:id', name: 'admin-order-detail', component: () => import('../views/OrderDetailView.vue'), meta: { requiresAuth: true, requiresAdmin: true, adminOrder: true } },
  { path: '/merchant/orders/:id', name: 'merchant-order-detail', component: () => import('../views/OrderDetailView.vue'), meta: { requiresAuth: true, requiresMerchant: true, merchantOrder: true } },
  { path: '/addresses', name: 'addresses', component: () => import('../views/AddressView.vue'), meta: { requiresAuth: true, requiresUser: true } },
  { path: '/after-sales', name: 'after-sales', component: () => import('../views/AfterSaleListView.vue'), meta: { requiresAuth: true, requiresUser: true } },
  { path: '/reviews', name: 'reviews', component: () => import('../views/ReviewsView.vue'), meta: { requiresAuth: true, requiresUser: true } },
  { path: '/coupons', name: 'coupons', component: () => import('../views/CouponsView.vue') },
  { path: '/profile', name: 'profile', component: () => import('../views/ProfileView.vue'), meta: { requiresAuth: true, requiresUser: true } },
  { path: '/notifications', name: 'notifications', component: () => import('../views/NotificationsView.vue'), meta: { requiresAuth: true, requiresUser: true } },
  { path: '/admin', name: 'admin', component: () => import('../views/AdminView.vue'), meta: { requiresAuth: true, requiresAdmin: true } }
]

const router = createRouter({
  history: createWebHistory(),
  routes,
  scrollBehavior: () => ({ top: 0 })
})

router.beforeEach((to) => {
  const auth = useAuthStore()
  if (to.meta.requiresAuth && !auth.isLoggedIn) {
    return { name: 'login', query: { redirect: to.fullPath } }
  }
  if (to.meta.requiresAdmin && !auth.isAdmin) {
    return { name: 'home' }
  }
  if (to.meta.requiresMerchant && !auth.isMerchant) {
    return { name: 'home' }
  }
  if (to.meta.requiresUser && auth.isLoggedIn && !auth.isUser) {
    return auth.isMerchant ? { name: 'merchant' } : { name: 'home' }
  }
  if (to.meta.guest && auth.isLoggedIn) {
    if (auth.isMerchant) return { name: 'merchant' }
    if (auth.isUser) return { name: 'home' }
  }
})

export default router
