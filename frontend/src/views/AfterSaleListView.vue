<template>
  <div class="container">
    <div class="page-header"><h1>我的售后</h1></div>

    <div v-if="loading" class="loading">加载中...</div>
    <div v-else-if="afterSales.length === 0" class="empty-state card">
      <p>暂无售后申请</p>
      <router-link to="/orders" class="btn-primary">查看订单</router-link>
    </div>
    <div v-else>
      <div v-for="item in afterSales" :key="item.id" class="card" style="margin-bottom:12px">
        <div class="order-header">
          <span>售后单 #{{ item.id }}</span>
          <span :class="['order-status', statusClass(item.status)]">{{ statusText(item.status) }}</span>
        </div>
        <p style="font-size:14px;margin:8px 0">订单号：{{ item.orderId }} · 类型：{{ typeText(item.type) }}</p>
        <p style="font-size:14px;color:var(--text-light)">原因：{{ item.reason }}</p>
        <ImageList :images="item.images" />
        <p v-if="item.reply" style="font-size:14px;margin-top:8px">平台回复：{{ item.reply }}</p>
        <p style="font-size:13px;color:var(--text-light);margin-top:8px">
          退款金额：¥{{ Number(item.refundAmount).toFixed(2) }} · {{ item.createdAt }}
        </p>
      </div>
      <Pagination :page="page" :total-pages="totalPages" :total-elements="total" @change="changePage" />
    </div>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { afterSaleApi } from '../api'
import ImageList from '../components/ImageList.vue'
import Pagination from '../components/Pagination.vue'

const afterSales = ref([])
const loading = ref(true)
const page = ref(0)
const totalPages = ref(0)
const total = ref(0)

const statusMap = { PENDING: '待处理', APPROVED: '已通过', REJECTED: '已拒绝', REFUNDED: '已退款' }
const typeMap = { REFUND: '退款', RETURN: '退货退款', EXCHANGE: '换货' }

function statusText(s) { return statusMap[s] || s }
function typeText(t) { return typeMap[t] || t }
function statusClass(s) {
  if (s === 'APPROVED') return 'status-PAID'
  if (s === 'REJECTED') return 'status-PENDING'
  return 'status-PENDING'
}

async function loadAfterSales() {
  loading.value = true
  try {
    const res = await afterSaleApi.userList({ page: page.value, size: 10 })
    afterSales.value = res.data.content
    totalPages.value = res.data.totalPages
    total.value = res.data.totalElements
  } finally {
    loading.value = false
  }
}

function changePage(p) {
  page.value = p
  loadAfterSales()
}

onMounted(loadAfterSales)
</script>
