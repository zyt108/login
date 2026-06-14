<template>

  <div class="container">

    <div class="page-header"><h1>我的评价</h1></div>



    <div v-if="loading" class="loading">加载中...</div>

    <div v-else-if="reviews.length === 0" class="empty-state card">

      <p>暂无评价记录</p>

      <router-link to="/orders" class="btn-primary">去订单评价</router-link>

    </div>

    <div v-else>

      <div v-for="review in reviews" :key="review.id" class="card" style="margin-bottom:16px;padding:20px">

        <div style="display:flex;justify-content:space-between;align-items:flex-start">

          <div>

            <router-link :to="`/products/${review.productId}`" style="font-weight:600">

              {{ review.productName || `商品 #${review.productId}` }}

            </router-link>

            <p style="color:var(--text-light);font-size:13px;margin-top:4px">订单号：{{ review.orderId }}</p>

          </div>

          <div style="text-align:right">

            <span style="color:#f5a623">{{ '★'.repeat(review.rating) }}{{ '☆'.repeat(5 - review.rating) }}</span>

            <p style="color:var(--text-light);font-size:12px;margin-top:4px">{{ review.createdAt }}</p>

          </div>

        </div>

        <p style="margin-top:12px;font-size:14px;line-height:1.6">{{ review.content || '（无文字评价）' }}</p>
        <ImageList :images="review.images" />

        <button class="btn-text" style="color:var(--error);margin-top:8px" @click="removeReview(review.id)">删除评价</button>

      </div>



      <div v-if="totalPages > 1" class="pagination">

        <button :disabled="page === 0" @click="changePage(page - 1)">上一页</button>

        <button class="active">{{ page + 1 }} / {{ totalPages }}</button>

        <button :disabled="page >= totalPages - 1" @click="changePage(page + 1)">下一页</button>

      </div>

    </div>

  </div>

</template>



<script setup>

import { ref, onMounted } from 'vue'

import { reviewApi } from '../api'

import { useToastStore } from '../stores/toast'

import ImageList from '../components/ImageList.vue'



const toast = useToastStore()

const reviews = ref([])

const loading = ref(true)

const page = ref(0)

const totalPages = ref(0)



async function fetchReviews() {

  loading.value = true

  try {

    const res = await reviewApi.userReviews({ page: page.value, size: 10 })

    reviews.value = res.data.content

    totalPages.value = res.data.totalPages

  } catch (e) {

    toast.error(e.message)

  } finally {

    loading.value = false

  }

}



function changePage(p) {

  page.value = p

  fetchReviews()

}



async function removeReview(id) {

  if (!confirm('确认删除该评价？')) return

  try {

    await reviewApi.remove(id)

    toast.success('已删除')

    fetchReviews()

  } catch (e) {

    toast.error(e.message)

  }

}



onMounted(fetchReviews)

</script>

