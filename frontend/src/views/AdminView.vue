<template>
  <div class="container">
    <div class="page-header">
      <h1>管理后台</h1>
      <p>平台运营管理</p>
    </div>

    <div class="admin-tabs">
      <button v-for="t in tabs" :key="t.key" :class="{ active: tab === t.key }" @click="switchTab(t.key)">{{ t.label }}</button>
    </div>

    <!-- 数据概览 -->
    <div v-if="tab === 'overview'" class="admin-section">
      <div v-if="statsLoading" class="loading">加载中...</div>
      <div v-else-if="stats" class="stats-grid">
        <div class="card stat-card">
          <span class="stat-label">注册用户</span>
          <strong class="stat-value">{{ stats.totalUsers }}</strong>
        </div>
        <div class="card stat-card">
          <span class="stat-label">在售商品</span>
          <strong class="stat-value">{{ stats.totalProducts }}</strong>
        </div>
        <div class="card stat-card">
          <span class="stat-label">订单总数</span>
          <strong class="stat-value">{{ stats.totalOrders }}</strong>
        </div>
        <div class="card stat-card">
          <span class="stat-label">成交总额</span>
          <strong class="stat-value">¥{{ Number(stats.totalRevenue).toFixed(2) }}</strong>
        </div>
        <div class="card stat-card">
          <span class="stat-label">待处理售后</span>
          <strong class="stat-value">{{ stats.pendingAfterSales }}</strong>
        </div>
        <div class="card stat-card">
          <span class="stat-label">待审核商家</span>
          <strong class="stat-value">{{ stats.pendingMerchants }}</strong>
        </div>
        <div class="card stat-card" :class="{ warn: stats.lowStockProducts > 0 }">
          <span class="stat-label">低库存商品</span>
          <strong class="stat-value">{{ stats.lowStockProducts }}</strong>
        </div>
      </div>
      <div v-if="stats?.lowStockItems?.length" class="card" style="margin-top:20px">
        <h3>库存预警</h3>
        <table class="data-table">
          <thead><tr><th>商品</th><th>库存</th><th>价格</th></tr></thead>
          <tbody>
            <tr v-for="p in stats.lowStockItems" :key="p.id">
              <td>{{ p.name }}</td><td>{{ p.stock }}</td><td>¥{{ Number(p.price).toFixed(2) }}</td>
            </tr>
          </tbody>
        </table>
      </div>
      <div v-if="stats" class="card" style="margin-top:20px">
        <h3>订单状态分布</h3>
        <div class="stats-status-list">
          <div v-for="(count, status) in stats.ordersByStatus" :key="status" class="stats-status-item">
            <span>{{ orderStatusText(status) }}</span>
            <strong>{{ count }}</strong>
          </div>
        </div>
      </div>
    </div>

    <!-- 商品管理 -->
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
          </tbody>
        </table>
      </div>
    </div>

    <!-- 分类管理 -->
    <div v-if="tab === 'categories'" class="admin-section">
      <div class="card" style="margin-bottom:20px">
        <h3>{{ editingCategory ? '编辑分类' : '新增分类' }}</h3>
        <form @submit.prevent="saveCategory" class="admin-form">
          <div class="form-group"><label>名称</label><input v-model="categoryForm.name" required /></div>
          <div class="form-group"><label>图标</label><input v-model="categoryForm.icon" placeholder="如 📱" /></div>
          <div class="form-group"><label>排序</label><input v-model.number="categoryForm.sortOrder" type="number" min="0" /></div>
          <div class="form-group full"><label>描述</label><input v-model="categoryForm.description" /></div>
          <div class="form-group full">
            <label>封面图 URL</label>
            <input v-model="categoryForm.coverImage" placeholder="/demo/categories/electronics.jpg" />
            <ImageUpload v-model="categoryForm.coverImage" button-text="上传封面图" />
          </div>
          <button class="btn-primary" type="submit">保存</button>
        </form>
      </div>
      <div class="card">
        <table class="data-table">
          <thead><tr><th>ID</th><th>图标</th><th>名称</th><th>排序</th><th>描述</th><th>操作</th></tr></thead>
          <tbody>
            <tr v-for="c in categories" :key="c.id">
              <td>{{ c.id }}</td><td>{{ c.icon || '-' }}</td><td>{{ c.name }}</td><td>{{ c.sortOrder ?? 0 }}</td><td>{{ c.description }}</td>
              <td>
                <button class="btn-text" @click="editCategory(c)">编辑</button>
                <button class="btn-text" style="color:var(--error)" @click="removeCategory(c.id)">删除</button>
              </td>
            </tr>
          </tbody>
        </table>
      </div>
    </div>

    <!-- 轮播图管理 -->
    <div v-if="tab === 'banners'" class="admin-section">
      <div class="card" style="margin-bottom:20px">
        <h3>{{ editingBanner ? '编辑轮播图' : '新增轮播图' }}</h3>
        <form @submit.prevent="saveBanner" class="admin-form">
          <div class="form-group"><label>标题</label><input v-model="bannerForm.title" required /></div>
          <div class="form-group"><label>排序</label><input v-model.number="bannerForm.sortOrder" type="number" /></div>
          <div class="form-group full"><label>轮播图片</label><ImageUpload v-model="bannerForm.imageUrl" button-text="上传轮播图" /></div>
          <div class="form-group full"><label>链接</label><input v-model="bannerForm.linkUrl" placeholder="/products" /></div>
          <div class="form-group full"><label>描述</label><input v-model="bannerForm.description" /></div>
          <div class="form-group">
            <label>状态</label>
            <select v-model="bannerForm.enabled">
              <option :value="true">启用</option>
              <option :value="false">禁用</option>
            </select>
          </div>
          <button class="btn-primary" type="submit">{{ editingBanner ? '保存' : '添加' }}</button>
          <button v-if="editingBanner" class="btn-outline" type="button" @click="resetBanner">取消</button>
        </form>
      </div>
      <div class="card">
        <table class="data-table">
          <thead><tr><th>ID</th><th>标题</th><th>排序</th><th>状态</th><th>操作</th></tr></thead>
          <tbody>
            <tr v-for="b in banners" :key="b.id">
              <td>{{ b.id }}</td><td>{{ b.title }}</td><td>{{ b.sortOrder }}</td>
              <td>{{ b.enabled ? '启用' : '禁用' }}</td>
              <td>
                <button class="btn-text" @click="editBanner(b)">编辑</button>
                <button class="btn-text" style="color:var(--error)" @click="removeBanner(b.id)">删除</button>
              </td>
            </tr>
          </tbody>
        </table>
      </div>
    </div>

    <!-- 优惠券管理 -->
    <div v-if="tab === 'coupons'" class="admin-section">
      <div class="card" style="margin-bottom:20px">
        <h3>{{ editingCoupon ? '编辑优惠券' : '新增优惠券' }}</h3>
        <form @submit.prevent="saveCoupon" class="admin-form">
          <div class="form-group"><label>名称</label><input v-model="couponForm.name" required /></div>
          <div class="form-group">
            <label>类型</label>
            <select v-model="couponForm.discountType">
              <option value="FIXED">满减</option>
              <option value="PERCENT">折扣</option>
            </select>
          </div>
          <div class="form-group"><label>优惠值</label><input v-model.number="couponForm.discountValue" type="number" step="0.01" required /></div>
          <div class="form-group"><label>门槛金额</label><input v-model.number="couponForm.minAmount" type="number" step="0.01" /></div>
          <div class="form-group"><label>发放数量</label><input v-model.number="couponForm.totalQuantity" type="number" /></div>
          <div class="form-group full"><label>描述</label><input v-model="couponForm.description" /></div>
          <div class="form-group">
            <label>状态</label>
            <select v-model="couponForm.enabled">
              <option :value="true">启用</option>
              <option :value="false">禁用</option>
            </select>
          </div>
          <button class="btn-primary" type="submit">{{ editingCoupon ? '保存' : '添加' }}</button>
          <button v-if="editingCoupon" class="btn-outline" type="button" @click="resetCoupon">取消</button>
        </form>
      </div>
      <div class="card">
        <table class="data-table">
          <thead><tr><th>ID</th><th>名称</th><th>类型</th><th>已用/总量</th><th>操作</th></tr></thead>
          <tbody>
            <tr v-for="c in coupons" :key="c.id">
              <td>{{ c.id }}</td><td>{{ c.name }}</td><td>{{ c.discountType }}</td>
              <td>{{ c.usedQuantity }}/{{ c.totalQuantity }}</td>
              <td>
                <button class="btn-text" @click="editCoupon(c)">编辑</button>
                <button class="btn-text" style="color:var(--error)" @click="removeCoupon(c.id)">禁用</button>
              </td>
            </tr>
          </tbody>
        </table>
      </div>
    </div>

    <!-- 商家审核 -->
    <div v-if="tab === 'merchants'" class="admin-section">
      <div class="card">
        <table class="data-table">
          <thead><tr><th>ID</th><th>店铺名</th><th>联系人</th><th>电话</th><th>状态</th><th>操作</th></tr></thead>
          <tbody>
            <tr v-for="m in merchants" :key="m.id">
              <td>{{ m.id }}</td><td>{{ m.name }}</td><td>{{ m.contactName }}</td><td>{{ m.phone }}</td>
              <td>{{ merchantStatus(m.status) }}</td>
              <td>
                <button v-if="m.status === 'PENDING'" class="btn-text" @click="approveMerchant(m.id)">通过</button>
                <button v-if="m.status === 'PENDING'" class="btn-text" style="color:var(--error)" @click="rejectMerchant(m.id)">拒绝</button>
              </td>
            </tr>
          </tbody>
        </table>
      </div>
    </div>

    <!-- 订单管理 -->
    <div v-if="tab === 'orders'" class="admin-section">
      <div class="card" style="margin-bottom:16px;display:flex;gap:12px;align-items:center;flex-wrap:wrap">
        <label>状态筛选</label>
        <select v-model="orderStatus" @change="orderPage = 0; loadOrders()">
          <option value="">全部</option>
          <option value="PENDING">待支付</option>
          <option value="PAID">已支付</option>
          <option value="SHIPPED">已发货</option>
          <option value="COMPLETED">已完成</option>
          <option value="CANCELLED">已取消</option>
        </select>
        <button class="btn-outline btn-sm" @click="exportOrders">导出 CSV</button>
      </div>
      <div class="card">
        <table class="data-table">
          <thead><tr><th>订单号</th><th>用户ID</th><th>金额</th><th>状态</th><th>下单时间</th><th>操作</th></tr></thead>
          <tbody>
            <tr v-for="o in orders" :key="o.id">
              <td>{{ o.id }}</td><td>{{ o.userId }}</td><td>¥{{ Number(o.totalAmount).toFixed(2) }}</td>
              <td><span :class="['order-status', `status-${o.status}`]">{{ orderStatusText(o.status) }}</span></td>
              <td>{{ o.createdAt }}</td>
              <td>
                <button v-if="o.status === 'PAID'" class="btn-text" @click="shipOrder(o.id)">发货</button>
                <button class="btn-text" @click="viewOrder(o.id)">详情</button>
              </td>
            </tr>
            <tr v-if="orders.length === 0"><td colspan="6" style="text-align:center;color:var(--text-light)">暂无订单</td></tr>
          </tbody>
        </table>
        <Pagination :page="orderPage" :total-pages="orderTotalPages" :total-elements="orderTotal" @change="changeOrderPage" />
      </div>
    </div>

    <!-- 用户管理 -->
    <div v-if="tab === 'users'" class="admin-section">
      <div class="card" style="margin-bottom:16px;display:flex;gap:12px;align-items:center">
        <label>角色筛选</label>
        <select v-model="userRole" @change="userPage = 0; loadUsers()">
          <option value="">全部</option>
          <option value="USER">普通用户</option>
          <option value="ADMIN">管理员</option>
        </select>
      </div>
      <div class="card">
        <table class="data-table">
          <thead><tr><th>ID</th><th>用户名</th><th>邮箱</th><th>角色</th><th>注册时间</th><th>操作</th></tr></thead>
          <tbody>
            <tr v-for="u in users" :key="u.id">
              <td>{{ u.id }}</td><td>{{ u.username }}</td><td>{{ u.email }}</td><td>{{ u.role }}</td><td>{{ u.createdAt }}</td>
              <td>
                <button v-if="u.role !== 'ADMIN'" class="btn-text" style="color:var(--error)" @click="disableUser(u.id)">禁用</button>
              </td>
            </tr>
            <tr v-if="users.length === 0"><td colspan="6" style="text-align:center;color:var(--text-light)">暂无用户</td></tr>
          </tbody>
        </table>
        <Pagination :page="userPage" :total-pages="userTotalPages" :total-elements="userTotal" @change="changeUserPage" />
      </div>
    </div>

    <!-- 售后管理 -->
    <div v-if="tab === 'aftersales'" class="admin-section">
      <div class="card">
        <table class="data-table">
          <thead><tr><th>ID</th><th>订单号</th><th>类型</th><th>原因</th><th>状态</th><th>操作</th></tr></thead>
          <tbody>
            <tr v-for="a in afterSales" :key="a.id">
              <td>{{ a.id }}</td><td>{{ a.orderId }}</td><td>{{ a.type }}</td>
              <td>
                <div>{{ a.reason }}</div>
                <ImageList :images="a.images" />
              </td><td>{{ a.status }}</td>
              <td>
                <button v-if="a.status === 'PENDING'" class="btn-text" @click="approveAfterSale(a.id)">通过</button>
                <button v-if="a.status === 'PENDING'" class="btn-text" style="color:var(--error)" @click="rejectAfterSale(a.id)">拒绝</button>
              </td>
            </tr>
          </tbody>
        </table>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted, watch, computed } from 'vue'
import { useRouter } from 'vue-router'
import { productApi, categoryApi, bannerApi, couponApi, afterSaleApi, merchantApi, orderApi, adminApi } from '../api'
import { useToastStore } from '../stores/toast'
import ImageUpload from '../components/ImageUpload.vue'
import ImageList from '../components/ImageList.vue'
import Pagination from '../components/Pagination.vue'

const router = useRouter()

const toast = useToastStore()
const tab = ref('overview')
const tabs = [
  { key: 'overview', label: '概览' },
  { key: 'products', label: '商品' },
  { key: 'categories', label: '分类' },
  { key: 'banners', label: '轮播图' },
  { key: 'coupons', label: '优惠券' },
  { key: 'merchants', label: '商家' },
  { key: 'orders', label: '订单' },
  { key: 'users', label: '用户' },
  { key: 'aftersales', label: '售后' }
]

const products = ref([])
const categories = ref([])
const banners = ref([])
const coupons = ref([])
const afterSales = ref([])
const merchants = ref([])
const orders = ref([])
const orderStatus = ref('')
const orderPage = ref(0)
const orderTotalPages = ref(0)
const orderTotal = ref(0)
const users = ref([])
const userRole = ref('')
const userPage = ref(0)
const userTotalPages = ref(0)
const userTotal = ref(0)
const stats = ref(null)
const statsLoading = ref(false)

async function loadStats() {
  statsLoading.value = true
  try {
    const res = await adminApi.stats()
    stats.value = res.data
  } finally {
    statsLoading.value = false
  }
}

function switchTab(key) {
  tab.value = key
  if (key === 'overview') loadStats()
  else if (key === 'orders') loadOrders()
  else if (key === 'users') loadUsers()
}

const editingProduct = ref(null)
const editingCategory = ref(null)
const editingBanner = ref(null)
const editingCoupon = ref(null)
const productForm = reactive({
  name: '', description: '', price: 0, stock: 0, categoryId: null, imagesText: '', uploadUrl: ''
})
const categoryForm = reactive({ name: '', description: '', icon: '', sortOrder: 0, coverImage: '' })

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
const bannerForm = reactive({ title: '', description: '', imageUrl: '', linkUrl: '/products', sortOrder: 0, enabled: true })
const couponForm = reactive({ name: '', description: '', discountType: 'FIXED', discountValue: 10, minAmount: 0, totalQuantity: 100, perUserLimit: 1, enabled: true })

async function loadProducts() {
  const [p, c] = await Promise.all([productApi.list({ page: 0, size: 50 }), categoryApi.list()])
  products.value = p.data.content
  categories.value = c.data
}

async function loadBanners() { banners.value = (await bannerApi.list(true)).data }
async function loadCoupons() { coupons.value = (await couponApi.list({ page: 0, size: 50, all: true })).data.content }
async function loadAfterSales() { afterSales.value = (await afterSaleApi.adminList({ page: 0, size: 50 })).data.content }
async function loadMerchants() { merchants.value = (await merchantApi.adminList({ page: 0, size: 50 })).data.content }
async function loadOrders() {
  const params = { page: orderPage.value, size: 10 }
  if (orderStatus.value) params.status = orderStatus.value
  const res = await orderApi.adminList(params)
  orders.value = res.data.content
  orderTotalPages.value = res.data.totalPages
  orderTotal.value = res.data.totalElements
}

async function loadUsers() {
  const params = { page: userPage.value, size: 10 }
  if (userRole.value) params.role = userRole.value
  const res = await adminApi.users(params)
  users.value = res.data.content
  userTotalPages.value = res.data.totalPages
  userTotal.value = res.data.totalElements
}

function changeOrderPage(p) { orderPage.value = p; loadOrders() }
function changeUserPage(p) { userPage.value = p; loadUsers() }

async function disableUser(id) {
  if (!confirm('确认禁用该用户？')) return
  try {
    await adminApi.disableUser(id)
    toast.success('用户已禁用')
    loadUsers()
  } catch (e) {
    toast.error(e.message)
  }
}

const orderStatusMap = { PENDING: '待支付', PAID: '已支付', SHIPPED: '已发货', COMPLETED: '已完成', CANCELLED: '已取消' }
function orderStatusText(s) { return orderStatusMap[s] || s }

async function shipOrder(id) {
  const trackingNo = window.prompt('请输入物流单号')
  if (!trackingNo?.trim()) {
    toast.error('请填写物流单号')
    return
  }
  try {
    await orderApi.ship(id, { trackingNo: trackingNo.trim() })
    toast.success('已发货')
    loadOrders()
  } catch (e) {
    toast.error(e.message)
  }
}

function viewOrder(id) { router.push(`/admin/orders/${id}`) }

async function exportOrders() {
  try {
    const params = {}
    if (orderStatus.value) params.status = orderStatus.value
    const blob = await orderApi.exportAdmin(params)
    const url = URL.createObjectURL(blob)
    const link = document.createElement('a')
    link.href = url
    link.download = 'orders.csv'
    link.click()
    URL.revokeObjectURL(url)
    toast.success('订单已导出')
  } catch (e) {
    toast.error(e.message)
  }
}

const merchantStatusMap = { PENDING: '待审核', APPROVED: '已通过', REJECTED: '已拒绝' }
function merchantStatus(s) { return merchantStatusMap[s] || s }

watch(tab, (t) => {
  if (t === 'overview') loadStats()
  else if (t === 'products' || t === 'categories') loadProducts()
  else if (t === 'banners') loadBanners()
  else if (t === 'coupons') loadCoupons()
  else if (t === 'merchants') loadMerchants()
  else if (t === 'orders') loadOrders()
  else if (t === 'users') loadUsers()
  else if (t === 'aftersales') loadAfterSales()
})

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
    if (editingProduct.value) await productApi.update(editingProduct.value, data)
    else await productApi.create(data)
    toast.success('保存成功')
    resetProduct()
    loadProducts()
  } catch (e) { toast.error(e.message) }
}

async function removeProduct(id) {
  if (!confirm('确认删除？')) return
  try { await productApi.remove(id); toast.success('已删除'); loadProducts() }
  catch (e) { toast.error(e.message) }
}

function editCategory(c) {
  editingCategory.value = c.id
  Object.assign(categoryForm, {
    name: c.name,
    description: c.description || '',
    icon: c.icon || '',
    sortOrder: c.sortOrder ?? 0,
    coverImage: c.coverImage || ''
  })
}

async function saveCategory() {
  try {
    if (editingCategory.value) await categoryApi.update(editingCategory.value, categoryForm)
    else await categoryApi.create(categoryForm)
    toast.success('保存成功')
    editingCategory.value = null
    Object.assign(categoryForm, { name: '', description: '', icon: '', sortOrder: 0, coverImage: '' })
    loadProducts()
  } catch (e) { toast.error(e.message) }
}

async function removeCategory(id) {
  if (!confirm('确认删除？')) return
  try { await categoryApi.remove(id); toast.success('已删除'); loadProducts() }
  catch (e) { toast.error(e.message) }
}

function resetBanner() {
  editingBanner.value = null
  Object.assign(bannerForm, { title: '', description: '', imageUrl: '', linkUrl: '/products', sortOrder: 0, enabled: true })
}

function editBanner(b) {
  editingBanner.value = b.id
  Object.assign(bannerForm, {
    title: b.title,
    description: b.description || '',
    imageUrl: b.imageUrl,
    linkUrl: b.linkUrl || '/products',
    sortOrder: b.sortOrder || 0,
    enabled: b.enabled
  })
}

async function saveBanner() {
  try {
    if (editingBanner.value) await bannerApi.update(editingBanner.value, bannerForm)
    else await bannerApi.create(bannerForm)
    toast.success('保存成功')
    resetBanner()
    loadBanners()
  } catch (e) { toast.error(e.message) }
}

async function removeBanner(id) {
  if (!confirm('确认删除？')) return
  try { await bannerApi.remove(id); toast.success('已删除'); loadBanners() }
  catch (e) { toast.error(e.message) }
}

function resetCoupon() {
  editingCoupon.value = null
  Object.assign(couponForm, { name: '', description: '', discountType: 'FIXED', discountValue: 10, minAmount: 0, totalQuantity: 100, perUserLimit: 1, enabled: true })
}

function editCoupon(c) {
  editingCoupon.value = c.id
  Object.assign(couponForm, {
    name: c.name,
    description: c.description || '',
    discountType: c.discountType,
    discountValue: Number(c.discountValue),
    minAmount: Number(c.minAmount || 0),
    totalQuantity: c.totalQuantity,
    perUserLimit: c.perUserLimit || 1,
    enabled: c.enabled
  })
}

async function saveCoupon() {
  const now = new Date()
  const data = editingCoupon.value
    ? { ...couponForm }
    : {
        ...couponForm,
        startTime: now.toISOString().slice(0, 19),
        endTime: new Date(now.getTime() + 90 * 86400000).toISOString().slice(0, 19)
      }
  try {
    if (editingCoupon.value) await couponApi.update(editingCoupon.value, data)
    else await couponApi.create(data)
    toast.success('保存成功')
    resetCoupon()
    loadCoupons()
  } catch (e) { toast.error(e.message) }
}

async function removeCoupon(id) {
  try { await couponApi.remove(id); toast.success('已禁用'); loadCoupons() }
  catch (e) { toast.error(e.message) }
}

async function approveAfterSale(id) {
  try { await afterSaleApi.process(id, 'APPROVED', '审核通过'); toast.success('已通过'); loadAfterSales() }
  catch (e) { toast.error(e.message) }
}

async function rejectAfterSale(id) {
  try { await afterSaleApi.process(id, 'REJECTED', '审核拒绝'); toast.success('已拒绝'); loadAfterSales() }
  catch (e) { toast.error(e.message) }
}

async function approveMerchant(id) {
  try { await merchantApi.approve(id); toast.success('已通过'); loadMerchants() }
  catch (e) { toast.error(e.message) }
}

async function rejectMerchant(id) {
  const reason = prompt('请输入拒绝原因：')
  if (!reason) return
  try { await merchantApi.reject(id, reason); toast.success('已拒绝'); loadMerchants() }
  catch (e) { toast.error(e.message) }
}

onMounted(() => {
  loadStats()
  loadProducts()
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

.stats-status-list {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(140px, 1fr));
  gap: 12px;
  margin-top: 16px;
}

.stats-status-item {
  display: flex;
  justify-content: space-between;
  padding: 10px 12px;
  background: var(--bg);
  border-radius: 8px;
  font-size: 14px;
}
</style>
