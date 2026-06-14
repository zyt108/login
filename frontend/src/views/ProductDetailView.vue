<template>
  <div class="container">
    <div v-if="loading" class="loading">加载中...</div>
    <template v-else-if="product">
      <div class="detail-layout">
        <ProductGallery
          :images="galleryImages"
          :fallback="fallbackImage"
          :alt="product.name"
        />
        <div class="detail-info">
          <h1>{{ product.name }}</h1>
          <p v-if="product.merchantName" class="desc">商家：{{ product.merchantName }}</p>
          <p v-if="product.category" class="desc">
            分类：{{ product.category.icon || '📦' }} {{ product.category.name }}
          </p>
          <p class="price">¥{{ Number(product.price).toFixed(2) }}</p>
          <p class="desc">{{ product.description || '暂无描述' }}</p>
          <p class="desc">库存：{{ product.stock }} 件</p>
          <div style="display:flex;gap:12px;margin-top:20px">
            <div class="qty-control">
              <button @click="quantity > 1 && quantity--">-</button>
              <span>{{ quantity }}</span>
              <button @click="quantity < product.stock && quantity++">+</button>
            </div>
            <button class="btn-primary" :disabled="product.stock <= 0" @click="handleAdd">加入购物车</button>
          </div>
        </div>
      </div>

      <section class="reviews-section card" style="margin-top:24px">
        <h2 style="margin-bottom:16px">商品评价（{{ reviewTotal }}）</h2>
        <div v-if="reviewsLoading" class="loading">加载评价...</div>
        <div v-else-if="reviews.length === 0" class="empty-state" style="padding:20px">
          <p>暂无评价</p>
        </div>
        <div v-else>
          <div v-for="r in reviews" :key="r.id" class="review-item">
            <div class="review-header">
              <span class="review-rating">{{ '★'.repeat(r.rating) }}{{ '☆'.repeat(5 - r.rating) }}</span>
              <span class="review-date">{{ r.createdAt }}</span>
            </div>
            <p>{{ r.content || '用户未填写评价内容' }}</p>
            <ImageList :images="r.images" />
          </div>
        </div>
      </section>
    </template>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { productApi, reviewApi } from '../api'
import { useAuthStore } from '../stores/auth'
import { useCartStore } from '../stores/cart'
import { useToastStore } from '../stores/toast'
import ProductGallery from '../components/ProductGallery.vue'
import ImageList from '../components/ImageList.vue'
import { productCover, productGallery } from '../utils/productImage'

const route = useRoute()
const router = useRouter()
const auth = useAuthStore()
const cartStore = useCartStore()
const toast = useToastStore()

const product = ref(null)
const loading = ref(true)
const quantity = ref(1)
const reviews = ref([])
const reviewTotal = ref(0)
const reviewsLoading = ref(true)

const galleryImages = computed(() =>
  product.value ? productGallery(product.value.images, product.value.id) : []
)
const fallbackImage = computed(() =>
  product.value ? productCover(product.value.images, product.value.id) : ''
)

onMounted(async () => {
  try {
    const res = await productApi.detail(route.params.id)
    product.value = res.data
    const reviewRes = await reviewApi.productReviews(route.params.id, { page: 0, size: 10 })
    reviews.value = reviewRes.data.content
    reviewTotal.value = reviewRes.data.totalElements
  } finally {
    loading.value = false
    reviewsLoading.value = false
  }
})

async function handleAdd() {
  if (!auth.isLoggedIn) {
    router.push({ name: 'login', query: { redirect: route.fullPath } })
    return
  }
  try {
    await cartStore.addItem(product.value.id, quantity.value)
    toast.success('已加入购物车')
  } catch (e) {
    toast.error(e.message)
  }
}
</script>
