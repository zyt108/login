<template>
  <header class="navbar">
    <div class="container navbar-inner">
      <router-link to="/" class="logo">ShopMall</router-link>

      <form class="search-box" @submit.prevent="handleSearch">
        <input v-model="keyword" type="text" placeholder="搜索商品..." />
        <button type="submit">搜索</button>
      </form>

      <nav class="nav-links">
        <router-link to="/products">商品</router-link>
        <router-link to="/coupons">优惠券</router-link>
        <template v-if="auth.isUser">
          <router-link to="/cart" class="cart-link">
            购物车
            <span v-if="cartCount" class="badge">{{ cartCount }}</span>
          </router-link>
          <router-link to="/orders">订单</router-link>
          <router-link to="/notifications" class="cart-link">
            消息
            <span v-if="unreadCount" class="badge">{{ unreadCount }}</span>
          </router-link>
        </template>
        <router-link v-if="auth.isMerchant" to="/merchant">商家中心</router-link>
        <router-link v-if="auth.isAdmin" to="/admin">管理</router-link>

        <template v-if="auth.isLoggedIn">
          <router-link :to="auth.isMerchant ? '/merchant' : '/profile'" class="user-link">{{ auth.user?.username }}</router-link>
          <button class="btn-text" @click="handleLogout">退出</button>
        </template>
        <template v-else>
          <router-link to="/login">登录</router-link>
          <router-link to="/register" class="btn-primary btn-sm">注册</router-link>
          <router-link to="/merchant/register" class="btn-text">商家入驻</router-link>
        </template>
      </nav>
    </div>
  </header>
</template>

<script setup>
import { ref, computed, watch, onMounted, onUnmounted } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import { useAuthStore } from '../stores/auth'
import { useCartStore } from '../stores/cart'
import { notificationApi } from '../api'

const router = useRouter()
const route = useRoute()
const auth = useAuthStore()
const cartStore = useCartStore()
const keyword = ref('')
const unreadCount = ref(0)

const cartCount = computed(() => cartStore.cart?.totalCount || 0)

async function fetchUnreadCount() {
  if (!auth.isUser) {
    unreadCount.value = 0
    return
  }
  try {
    const res = await notificationApi.unreadCount()
    unreadCount.value = res.data.count || 0
  } catch {
    unreadCount.value = 0
  }
}

watch(() => auth.isUser, (isUser) => {
  if (isUser) {
    cartStore.fetchCart().catch(() => {})
    fetchUnreadCount()
  } else {
    cartStore.cart = null
    unreadCount.value = 0
  }
}, { immediate: true })

watch(() => route.fullPath, () => {
  if (auth.isUser) fetchUnreadCount()
})

let unreadTimer = null

onMounted(() => {
  if (route.query.keyword) keyword.value = route.query.keyword
  unreadTimer = setInterval(() => {
    if (auth.isUser) fetchUnreadCount()
  }, 30000)
})

onUnmounted(() => {
  if (unreadTimer) clearInterval(unreadTimer)
})

function handleSearch() {
  if (!keyword.value.trim()) return
  router.push({ name: 'products', query: { keyword: keyword.value.trim() } })
}

function handleLogout() {
  auth.logout()
  cartStore.cart = null
  router.push('/')
}
</script>
