<template>
  <div class="product-card" @click="goDetail">
    <div class="product-image">
      <img :src="imageUrl" :alt="product.name" />
      <span v-if="product.stock <= 0" class="sold-out">售罄</span>
    </div>
    <div class="product-info">
      <span v-if="product.category" class="category-badge">
        {{ product.category.icon || '📦' }} {{ product.category.name }}
      </span>
      <h3 class="product-name">{{ product.name }}</h3>
      <p class="product-desc">{{ product.description || '暂无描述' }}</p>
      <div class="product-footer">
        <span class="price">¥{{ formatPrice(product.price) }}</span>
        <span class="stock">库存 {{ product.stock }}</span>
      </div>
      <button
        class="btn-primary btn-block"
        :disabled="product.stock <= 0"
        @click.stop="handleAdd"
      >
        加入购物车
      </button>
    </div>
  </div>
</template>

<script setup>
import { computed } from 'vue'
import { productCover } from '../utils/productImage'
import { useRouter } from 'vue-router'
import { useAuthStore } from '../stores/auth'
import { useCartStore } from '../stores/cart'
import { useToastStore } from '../stores/toast'

const props = defineProps({ product: { type: Object, required: true } })
const router = useRouter()
const auth = useAuthStore()
const cartStore = useCartStore()
const toast = useToastStore()

const imageUrl = computed(() => productCover(props.product.images, props.product.id))

function formatPrice(price) {
  return Number(price).toFixed(2)
}

function goDetail() {
  router.push(`/products/${props.product.id}`)
}

async function handleAdd() {
  if (!auth.isLoggedIn) {
    router.push({ name: 'login', query: { redirect: `/products/${props.product.id}` } })
    return
  }
  try {
    await cartStore.addItem(props.product.id, 1)
    toast.success('已加入购物车')
  } catch (e) {
    toast.error(e.message)
  }
}
</script>
