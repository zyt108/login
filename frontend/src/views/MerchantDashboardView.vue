<template>

  <div class="container">

    <div class="page-header"><h1>商家中心</h1></div>



    <div v-if="loading" class="loading">加载中...</div>

    <div v-else-if="merchant">

      <div class="profile-grid" style="margin-bottom:24px">

        <div class="card profile-info">

          <div class="profile-avatar">{{ merchant.name?.[0] }}</div>

          <h2>{{ merchant.name }}</h2>

          <p style="color:var(--text-light)">{{ merchant.email }}</p>

          <span :class="['order-status', `status-${merchant.status}`]" style="margin-top:12px;display:inline-block">

            {{ statusText(merchant.status) }}

          </span>

          <p v-if="merchant.status === 'REJECTED' && merchant.rejectReason" class="form-error" style="margin-top:12px">

            拒绝原因：{{ merchant.rejectReason }}

          </p>

        </div>

        <div class="card" style="padding:24px">

          <h3 style="margin-bottom:16px">店铺信息</h3>

          <div class="form-group"><label>联系人</label><input :value="merchant.contactName" disabled /></div>

          <div class="form-group"><label>联系电话</label><input :value="merchant.phone" disabled /></div>

          <div class="form-group"><label>经营地址</label><input :value="merchant.address || '—'" disabled /></div>

          <div class="form-group"><label>营业执照</label><input :value="merchant.businessLicense || '—'" disabled /></div>

          <div class="form-group"><label>入驻时间</label><input :value="merchant.createdAt" disabled /></div>



          <div v-if="merchant.status === 'PENDING'" class="notice-box">

            您的入驻申请正在审核中，审核通过后即可正常经营。

          </div>

          <div v-if="merchant.status === 'APPROVED'" class="notice-box success">

            店铺已审核通过，欢迎使用商家中心。

          </div>

        </div>

      </div>



      <div v-if="merchant.status === 'APPROVED'">

        <div class="admin-tabs" style="margin-bottom:20px">

          <button :class="{ active: tab === 'overview' }" @click="switchTab('overview')">数据概览</button>
          <button :class="{ active: tab === 'products' }" @click="switchTab('products')">商品管理</button>
          <button :class="{ active: tab === 'orders' }" @click="switchTab('orders')">店铺订单</button>
          <button :class="{ active: tab === 'aftersales' }" @click="switchTab('aftersales')">售后处理</button>

        </div>



        <div v-if="tab === 'overview'" class="admin-section">
          <div v-if="statsLoading" class="loading">加载中...</div>
          <div v-else-if="stats" class="stats-grid">
            <div class="card stat-card">
              <span class="stat-label">在售商品</span>
              <strong class="stat-value">{{ stats.productCount }}</strong>
            </div>
            <div class="card stat-card">
              <span class="stat-label">相关订单</span>
              <strong class="stat-value">{{ stats.orderCount }}</strong>
            </div>
            <div class="card stat-card">
              <span class="stat-label">店铺成交额</span>
              <strong class="stat-value">¥{{ Number(stats.totalRevenue).toFixed(2) }}</strong>
            </div>
            <div class="card stat-card">
              <span class="stat-label">待处理售后</span>
              <strong class="stat-value">{{ stats.pendingAfterSales }}</strong>
            </div>
          </div>
        </div>



        <div v-if="tab === 'products'" class="admin-section">

          <div class="card" style="margin-bottom:20px">

            <h3>{{ editingProduct ? '编辑商品' : '新增商品' }}</h3>

            <form @submit.prevent="saveProduct" class="admin-form">

              <div class="form-group"><label>名称</label><input v-model="productForm.name" required /></div>

              <div class="form-group"><label>价格</label><input v-model.number="productForm.price" type="number" step="0.01" required /></div>

              <div class="form-group"><label>库存</label><input v-model.number="productForm.stock" type="number" required /></div>

              <div class="form-group">

                <label>分类</label>

                <select v-model="productForm.categoryId">

                  <option :value="null">无</option>

                  <option v-for="c in categories" :key="c.id" :value="c.id">
                    {{ c.icon ? `${c.icon} ` : '' }}{{ c.name }}
                  </option>

                </select>

              </div>

              <div class="form-group full"><label>描述</label><textarea v-model="productForm.description" rows="2" /></div>

              <div class="form-group full">
                <label>商品图片（每行一个 URL，支持多张）</label>
                <textarea v-model="productForm.imagesText" rows="3" placeholder="/demo/products/earbuds-1.jpg" />
                <ImageUpload v-model="productForm.uploadUrl" button-text="上传并追加图片" @update:modelValue="appendProductImage" />
                <ImageList v-if="parsedProductImages.length" :images="parsedProductImages" />
              </div>

              <button class="btn-primary" type="submit">{{ editingProduct ? '保存' : '添加' }}</button>

              <button v-if="editingProduct" class="btn-outline" type="button" @click="resetProduct">取消</button>

            </form>

          </div>

          <div class="card">

            <table class="data-table">

              <thead><tr><th>ID</th><th>名称</th><th>价格</th><th>库存</th><th>操作</th></tr></thead>

              <tbody>

                <tr v-for="p in products" :key="p.id">

                  <td>{{ p.id }}</td><td>{{ p.name }}</td><td>¥{{ Number(p.price).toFixed(2) }}</td><td>{{ p.stock }}</td>

                  <td>

                    <button class="btn-text" @click="editProduct(p)">编辑</button>

                    <button class="btn-text" style="color:var(--error)" @click="removeProduct(p.id)">删除</button>

                  </td>

                </tr>

                <tr v-if="products.length === 0"><td colspan="5" style="text-align:center;color:var(--text-light)">暂无商品</td></tr>

              </tbody>

            </table>

          </div>

        </div>

        <div v-if="tab === 'orders'" class="admin-section">
          <div class="card" style="margin-bottom:16px;display:flex;gap:12px;align-items:center;flex-wrap:wrap">
            <label>状态筛选</label>
            <select v-model="orderStatus" @change="orderPage = 0; loadOrders()">
              <option value="">全部</option>
              <option value="PENDING">待支付</option>
              <option value="PAID">已支付</option>
              <option value="SHIPPED">已发货</option>
              <option value="COMPLETED">已完成</option>
            </select>
            <button class="btn-outline btn-sm" @click="exportOrders">导出 CSV</button>
          </div>
          <div class="card">
            <table class="data-table">
              <thead><tr><th>订单号</th><th>金额</th><th>状态</th><th>商品</th><th>下单时间</th><th>操作</th></tr></thead>
              <tbody>
                <tr v-for="o in orders" :key="o.id">
                  <td>{{ o.id }}</td>
                  <td>¥{{ Number(o.totalAmount).toFixed(2) }}</td>
                  <td><span :class="['order-status', `status-${o.status}`]">{{ orderStatusText(o.status) }}</span></td>
                  <td>{{ o.items?.map(i => i.productName).join('、') }}</td>
                  <td>{{ o.createdAt }}</td>
                  <td>
                    <button class="btn-text" @click="viewOrder(o.id)">详情</button>
                    <button v-if="o.status === 'PAID'" class="btn-text" @click="shipOrder(o.id)">发货</button>
                  </td>
                </tr>
                <tr v-if="orders.length === 0"><td colspan="6" style="text-align:center;color:var(--text-light)">暂无相关订单</td></tr>
              </tbody>
            </table>
            <Pagination
              :page="orderPage"
              :total-pages="orderTotalPages"
              :total-elements="orderTotal"
              @change="changeOrderPage"
            />
          </div>
        </div>

        <div v-if="tab === 'aftersales'" class="admin-section">
          <div class="card" style="margin-bottom:16px;display:flex;gap:12px;align-items:center">
            <label>状态筛选</label>
            <select v-model="afterSaleStatus" @change="loadAfterSales">
              <option value="">全部</option>
              <option value="PENDING">待处理</option>
              <option value="APPROVED">已通过</option>
              <option value="REJECTED">已拒绝</option>
            </select>
          </div>
          <div class="card">
            <table class="data-table">
              <thead><tr><th>ID</th><th>订单号</th><th>类型</th><th>原因</th><th>状态</th><th>操作</th></tr></thead>
              <tbody>
                <tr v-for="a in afterSales" :key="a.id">
                  <td>{{ a.id }}</td>
                  <td>{{ a.orderId }}</td>
                  <td>{{ afterSaleTypeText(a.type) }}</td>
                  <td>{{ a.reason }}</td>
                  <td>{{ afterSaleStatusText(a.status) }}</td>
                  <td>
                    <template v-if="a.status === 'PENDING'">
                      <button class="btn-text" @click="processAfterSale(a.id, 'APPROVED')">通过</button>
                      <button class="btn-text" style="color:var(--error)" @click="processAfterSale(a.id, 'REJECTED')">拒绝</button>
                    </template>
                    <span v-else style="color:var(--text-light)">—</span>
                  </td>
                </tr>
                <tr v-if="afterSales.length === 0"><td colspan="6" style="text-align:center;color:var(--text-light)">暂无售后申请</td></tr>
              </tbody>
            </table>
          </div>
        </div>

      </div>

    </div>

  </div>

</template>



<script setup>

import { ref, reactive, onMounted, computed } from 'vue'
import { useRouter } from 'vue-router'
import { merchantApi, categoryApi } from '../api'
import { useToastStore } from '../stores/toast'
import ImageUpload from '../components/ImageUpload.vue'
import ImageList from '../components/ImageList.vue'
import Pagination from '../components/Pagination.vue'

const router = useRouter()



const toast = useToastStore()

const merchant = ref(null)

const loading = ref(true)

const tab = ref('overview')
const orders = ref([])
const orderStatus = ref('')
const orderPage = ref(0)
const orderTotalPages = ref(0)
const orderTotal = ref(0)
const afterSales = ref([])
const afterSaleStatus = ref('')
const stats = ref(null)
const statsLoading = ref(false)

const products = ref([])

const categories = ref([])

const editingProduct = ref(null)

const productForm = reactive({
  name: '', description: '', price: 0, stock: 0, categoryId: null, imagesText: '', uploadUrl: ''
})

function parseImagesText(text) {
  return (text || '').split('\n').map((s) => s.trim()).filter(Boolean)
}

const parsedProductImages = computed(() => parseImagesText(productForm.imagesText))

function appendProductImage(url) {
  if (!url) return
  const lines = parseImagesText(productForm.imagesText)
  if (!lines.includes(url)) lines.push(url)
  productForm.imagesText = lines.join('\n')
  productForm.uploadUrl = ''
}



const statusMap = { PENDING: '待审核', APPROVED: '已通过', REJECTED: '已拒绝' }

function statusText(s) { return statusMap[s] || s }

const orderStatusMap = { PENDING: '待支付', PAID: '已支付', SHIPPED: '已发货', COMPLETED: '已完成', CANCELLED: '已取消' }
function orderStatusText(s) { return orderStatusMap[s] || s }

const afterSaleStatusMap = { PENDING: '待处理', APPROVED: '已通过', REJECTED: '已拒绝', REFUNDED: '已退款' }
const afterSaleTypeMap = { REFUND: '退款', RETURN: '退货退款', EXCHANGE: '换货' }
function afterSaleStatusText(s) { return afterSaleStatusMap[s] || s }
function afterSaleTypeText(t) { return afterSaleTypeMap[t] || t }

async function loadStats() {
  statsLoading.value = true
  try {
    const res = await merchantApi.stats()
    stats.value = res.data
  } finally {
    statsLoading.value = false
  }
}

async function loadAfterSales() {
  const params = { page: 0, size: 50 }
  if (afterSaleStatus.value) params.status = afterSaleStatus.value
  afterSales.value = (await merchantApi.afterSales(params)).data.content
}

async function processAfterSale(id, status) {
  const reply = status === 'APPROVED' ? '商家审核通过' : '商家审核拒绝'
  try {
    await merchantApi.processAfterSale(id, status, reply)
    toast.success(status === 'APPROVED' ? '已通过' : '已拒绝')
    loadAfterSales()
  } catch (e) {
    toast.error(e.message)
  }
}

async function loadOrders() {
  const params = { page: orderPage.value, size: 10 }
  if (orderStatus.value) params.status = orderStatus.value
  const res = await merchantApi.orders(params)
  orders.value = res.data.content
  orderTotalPages.value = res.data.totalPages
  orderTotal.value = res.data.totalElements
}

function changeOrderPage(p) {
  orderPage.value = p
  loadOrders()
}

function viewOrder(id) {
  router.push(`/merchant/orders/${id}`)
}

async function shipOrder(id) {
  const trackingNo = window.prompt('请输入物流单号')
  if (!trackingNo?.trim()) {
    toast.error('请填写物流单号')
    return
  }
  try {
    await merchantApi.shipOrder(id, { trackingNo: trackingNo.trim() })
    toast.success('已发货')
    loadOrders()
  } catch (e) {
    toast.error(e.message)
  }
}

async function exportOrders() {
  try {
    const params = {}
    if (orderStatus.value) params.status = orderStatus.value
    const blob = await merchantApi.exportOrders(params)
    const url = URL.createObjectURL(blob)
    const link = document.createElement('a')
    link.href = url
    link.download = 'merchant-orders.csv'
    link.click()
    URL.revokeObjectURL(url)
    toast.success('订单已导出')
  } catch (e) {
    toast.error(e.message)
  }
}

function switchTab(name) {
  tab.value = name
  if (name === 'overview') loadStats()
  else if (name === 'orders') loadOrders()
  else if (name === 'aftersales') loadAfterSales()
  else if (name === 'products') loadProducts()
}

async function loadProducts() {

  const [p, c] = await Promise.all([

    merchantApi.products({ page: 0, size: 50 }),

    categoryApi.list()

  ])

  products.value = p.data.content

  categories.value = c.data

}



function resetProduct() {

  editingProduct.value = null

  Object.assign(productForm, { name: '', description: '', price: 0, stock: 0, categoryId: null, imagesText: '', uploadUrl: '' })

}



function editProduct(p) {

  editingProduct.value = p.id

  Object.assign(productForm, {

    name: p.name,

    description: p.description || '',

    price: Number(p.price),

    stock: p.stock,

    categoryId: p.category?.id || null,

    imagesText: (p.images || []).join('\n'),

    uploadUrl: ''

  })

}



async function saveProduct() {

  const data = {
    name: productForm.name,
    description: productForm.description,
    price: productForm.price,
    stock: productForm.stock,
    categoryId: productForm.categoryId,
    images: parseImagesText(productForm.imagesText)
  }

  try {

    if (editingProduct.value) await merchantApi.updateProduct(editingProduct.value, data)

    else await merchantApi.createProduct(data)

    toast.success('保存成功')

    resetProduct()

    loadProducts()

  } catch (e) {

    toast.error(e.message)

  }

}



async function removeProduct(id) {

  if (!confirm('确认删除该商品？')) return

  try {

    await merchantApi.removeProduct(id)

    toast.success('已删除')

    loadProducts()

  } catch (e) {

    toast.error(e.message)

  }

}



onMounted(async () => {

  try {

    const res = await merchantApi.me()

    merchant.value = res.data

    if (merchant.value?.status === 'APPROVED') {

      await Promise.all([loadStats(), loadProducts()])

    }

  } catch (e) {

    toast.error(e.message)

  } finally {

    loading.value = false

  }

})

</script>

<style scoped>
.stats-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(160px, 1fr));
  gap: 16px;
}

.stat-card {
  padding: 20px;
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.stat-label {
  font-size: 13px;
  color: var(--text-light);
}

.stat-value {
  font-size: 24px;
}
</style>

