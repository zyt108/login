<template>
  <div class="container">
    <BannerCarousel />

    <section class="hero" v-if="!hasBanners">
      <h1>欢迎来到 ShopMall</h1>
      <p>精选好物，品质生活从这里开始</p>
      <router-link to="/products" class="btn-primary">立即选购</router-link>
    </section>

    <CategoryGrid />

    <section class="quick-links">
      <router-link to="/coupons" class="quick-link-card">
        <span class="quick-icon">🎫</span>
        <span>优惠券</span>
      </router-link>
      <router-link to="/products" class="quick-link-card">
        <span class="quick-icon">🛍️</span>
        <span>全部商品</span>
      </router-link>
    </section>

    <section>
      <div class="page-header">
        <h1>热门商品</h1>
        <p>为您推荐精选商品</p>
      </div>
      <div v-if="loading" class="loading">加载中...</div>
      <div v-else class="product-grid">
        <ProductCard v-for="p in products" :key="p.id" :product="p" />
      </div>
    </section>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { productApi, bannerApi } from '../api'
import ProductCard from '../components/ProductCard.vue'
import BannerCarousel from '../components/BannerCarousel.vue'
import CategoryGrid from '../components/CategoryGrid.vue'

const products = ref([])
const loading = ref(true)
const hasBanners = ref(false)

onMounted(async () => {
  try {
    const [prodRes, bannerRes] = await Promise.all([
      productApi.list({ page: 0, size: 8 }),
      bannerApi.list(false).catch(() => ({ data: [] }))
    ])
    products.value = prodRes.data.content
    hasBanners.value = (bannerRes.data || []).length > 0
  } finally {
    loading.value = false
  }
})
</script>
