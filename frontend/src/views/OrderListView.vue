<template>
  <div class="container">
    <div class="page-header"><h1>我的订单</h1></div>

    <div class="card" style="margin-bottom:16px;display:flex;gap:12px;align-items:center">
      <label>订单状态</label>
      <select v-model="statusFilter" @change="onFilterChange">
        <option value="">全部</option>
        <option value="PENDING">待支付</option>
        <option value="PAID">已支付</option>
        <option value="SHIPPED">已发货</option>
        <option value="COMPLETED">已完成</option>
        <option value="CANCELLED">已取消</option>
      </select>
    </div>

    <div v-if="loading" class="loading">加载中...</div>
    <div v-else-if="orders.length === 0" class="empty-state card">
      <p>暂无订单</p>
      <router-link to="/products" class="btn-primary">去购物</router-link>
    </div>
    <div v-else>
      <div v-for="order in orders" :key="order.id" class="card order-card" @click="goDetail(order.id)" style="cursor:pointer">
        <div class="order-header">
          <span>订单号：{{ order.id }}</span>
          <span :class="['order-status', `status-${order.status}`]">{{ statusText(order.status) }}</span>
        </div>
        <p v-if="order.trackingNo" style="font-size:13px;color:var(--text-light);margin-bottom:8px">物流：{{ order.trackingNo }}</p>
        <div v-for="item in order.items" :key="item.id || item.productId" class="order-item-row">
          <span>{{ item.productName }} × {{ item.quantity }}</span>
          <span>¥{{ Number(item.price * item.quantity).toFixed(2) }}</span>
        </div>
        <div class="cart-summary" @click.stop>
          <div class="total">合计：¥{{ Number(order.totalAmount).toFixed(2) }}</div>
          <div style="display:flex;gap:8px">
            <router-link :to="`/orders/${order.id}`" class="btn-outline btn-sm">查看详情</router-link>
            <button v-if="order.status === 'PENDING'" class="btn-primary btn-sm" @click="handlePay(order.id)">立即支付</button>
          </div>
        </div>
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
import { useRouter } from 'vue-router'
import { orderApi } from '../api'
import { useToastStore } from '../stores/toast'

const router = useRouter()
const toast = useToastStore()
const orders = ref([])
const loading = ref(true)
const page = ref(0)
const totalPages = ref(0)
const statusFilter = ref('')

const statusMap = { PENDING: '待支付', PAID: '已支付', SHIPPED: '已发货', COMPLETED: '已完成', CANCELLED: '已取消' }
function statusText(s) { return statusMap[s] || s }

function goDetail(id) { router.push(`/orders/${id}`) }

async function fetchOrders() {
  loading.value = true
  try {
    const params = { page: page.value, size: 10 }
    if (statusFilter.value) params.status = statusFilter.value
    const res = await orderApi.list(params)
    orders.value = res.data.content
    totalPages.value = res.data.totalPages
  } catch (e) {
    toast.error(e.message || '加载订单失败')
    orders.value = []
    totalPages.value = 0
  } finally {
    loading.value = false
  }
}

function onFilterChange() {
  page.value = 0
  fetchOrders()
}

function changePage(p) { page.value = p; fetchOrders() }

function handlePay(id) {
  router.push(`/orders/${id}`)
}

onMounted(fetchOrders)
</script>
