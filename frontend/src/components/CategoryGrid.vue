<template>
  <section class="category-section">
    <div class="page-header">
      <h2>商品分类</h2>
      <p>按类型浏览精选好物</p>
    </div>
    <div v-if="loading" class="loading">加载分类...</div>
    <div v-else class="category-grid">
      <router-link
        v-for="cat in categories"
        :key="cat.id"
        :to="{ path: '/products', query: { categoryId: cat.id } }"
        class="category-card"
      >
        <img :src="cover(cat)" :alt="cat.name" class="category-cover" loading="lazy" />
        <div class="category-meta">
          <span class="category-icon">{{ cat.icon || '📦' }}</span>
          <div>
            <h3>{{ cat.name }}</h3>
            <p>{{ cat.description || '点击查看商品' }}</p>
          </div>
        </div>
      </router-link>
    </div>
  </section>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { categoryApi } from '../api'
import { categoryCover } from '../utils/productImage'

const categories = ref([])
const loading = ref(true)

function cover(cat) {
  return categoryCover(cat)
}

onMounted(async () => {
  try {
    const res = await categoryApi.list()
    categories.value = res.data || []
  } finally {
    loading.value = false
  }
})
</script>
