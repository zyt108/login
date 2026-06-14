<template>
  <div class="container">
    <div class="page-header">
      <h1>{{ pageTitle }}</h1>
      <p>共 {{ total }} 件商品</p>
    </div>

    <div class="category-tabs">
      <button class="category-tab" :class="{ active: !categoryId }" @click="selectCategory(null)">全部</button>
      <button
        v-for="cat in categories"
        :key="cat.id"
        class="category-tab"
        :class="{ active: categoryId === cat.id }"
        @click="selectCategory(cat.id)"
      >
        {{ cat.icon ? `${cat.icon} ` : '' }}{{ cat.name }}
      </button>
    </div>

    <div class="card" style="margin-bottom:16px;padding:12px 16px;display:flex;gap:12px;align-items:center">
      <label>排序</label>
      <select v-model="sortBy" @change="onSortChange">
        <option value="createdAt-DESC">最新上架</option>
        <option value="price-ASC">价格从低到高</option>
        <option value="price-DESC">价格从高到低</option>
        <option value="name-ASC">名称 A-Z</option>
      </select>
    </div>

    <div v-if="loading" class="loading">加载中...</div>
    <div v-else-if="products.length === 0" class="empty-state">
      <p>暂无商品</p>
      <router-link to="/products" class="btn-primary">查看全部</router-link>
    </div>
    <div v-else class="product-grid">
      <ProductCard v-for="p in products" :key="p.id" :product="p" />
    </div>

    <div v-if="totalPages > 1" class="pagination">
      <button :disabled="page === 0" @click="changePage(page - 1)">上一页</button>
      <button class="active">{{ page + 1 }} / {{ totalPages }}</button>
      <button :disabled="page >= totalPages - 1" @click="changePage(page + 1)">下一页</button>
    </div>
  </div>
</template>

<script setup>
import { ref, watch, onMounted, computed } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { productApi, categoryApi } from '../api'
import ProductCard from '../components/ProductCard.vue'

const route = useRoute()
const router = useRouter()

const products = ref([])
const categories = ref([])
const loading = ref(true)
const page = ref(0)
const total = ref(0)
const totalPages = ref(0)
const categoryId = ref(null)
const keyword = ref('')
const sortBy = ref('createdAt-DESC')

const pageTitle = computed(() => {
  if (keyword.value) return `搜索: ${keyword.value}`
  if (categoryId.value) {
    const cat = categories.value.find((c) => c.id === categoryId.value)
    return cat ? `${cat.icon || ''} ${cat.name}`.trim() : '分类商品'
  }
  return '全部商品'
})

function sortParams() {
  const [sort, dir] = sortBy.value.split('-')
  return { sortBy: sort, sortDir: dir }
}

async function fetchProducts() {
  loading.value = true
  try {
    const params = { page: page.value, size: 12, ...sortParams() }
    let res
    if (keyword.value) {
      res = await productApi.search({ ...params, keyword: keyword.value })
    } else if (categoryId.value) {
      res = await productApi.list({ ...params, categoryId: categoryId.value })
    } else {
      res = await productApi.list(params)
    }
    products.value = res.data.content
    total.value = res.data.totalElements
    totalPages.value = res.data.totalPages
  } finally {
    loading.value = false
  }
}

function selectCategory(id) {
  categoryId.value = id
  page.value = 0
  keyword.value = ''
  router.replace({ query: id ? { categoryId: id } : {} })
  fetchProducts()
}

function changePage(p) {
  page.value = p
  fetchProducts()
}

function onSortChange() {
  page.value = 0
  fetchProducts()
}

watch(() => route.query, (q) => {
  keyword.value = q.keyword || ''
  categoryId.value = q.categoryId ? Number(q.categoryId) : null
  page.value = 0
  fetchProducts()
}, { immediate: true })

onMounted(async () => {
  const res = await categoryApi.list()
  categories.value = res.data
})
</script>
