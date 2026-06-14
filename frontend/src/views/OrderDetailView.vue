<template>
  <div class="container">
    <div v-if="loading" class="loading">加载中...</div>
    <div v-else-if="order" class="card">
      <div v-if="isAdminView || isMerchantView" style="margin-bottom:12px">
        <router-link :to="isMerchantView ? '/merchant' : '/admin'" class="btn-text">
          ← 返回{{ isMerchantView ? '商家中心' : '管理后台' }}
        </router-link>
      </div>
      <div class="order-header">
        <div>
          <h2>订单详情</h2>
          <p style="color:var(--text-light);font-size:14px">订单号：{{ order.id }}</p>
        </div>
        <span :class="['order-status', `status-${order.status}`]">{{ statusText(order.status) }}</span>
      </div>

      <div style="margin:16px 0;font-size:14px">
        <p>收货地址：{{ order.address }}</p>
        <p>联系电话：{{ order.phone }}</p>
        <p v-if="order.remark">备注：{{ order.remark }}</p>
        <p>下单时间：{{ order.createdAt }}</p>
        <p v-if="order.trackingNo">物流单号：{{ order.trackingNo }}</p>
        <p v-if="order.shippedAt">发货时间：{{ order.shippedAt }}</p>
      </div>

      <div v-if="logistics" class="card" style="margin-top:16px;padding:16px">
        <h3 style="margin-bottom:12px">物流跟踪</h3>
        <p style="font-size:14px;color:var(--text-light);margin-bottom:12px">
          {{ logistics.carrier }} · {{ logistics.status }}
        </p>
        <div v-for="(trace, idx) in logistics.traces" :key="idx" class="logistics-trace">
          <div class="trace-time">{{ trace.time }}</div>
          <div class="trace-desc">{{ trace.description }}</div>
          <div v-if="trace.location" class="trace-loc">{{ trace.location }}</div>
        </div>
      </div>

      <div v-for="item in order.items" :key="item.id" class="order-item-row" style="border-top:1px solid var(--border);padding:12px 0">
        <div>
          <strong>{{ item.productName }}</strong>
          <span style="color:var(--text-light);margin-left:8px">× {{ item.quantity }}</span>
        </div>
        <div style="display:flex;align-items:center;gap:12px">
          <span>¥{{ Number(item.price * item.quantity).toFixed(2) }}</span>
          <button
            v-if="!isAdminView && canReview(item)"
            class="btn-outline btn-sm"
            @click="openReview(item)"
          >评价</button>
          <button
            v-if="!isAdminView && canAfterSale"
            class="btn-text"
            @click="openAfterSale(item)"
          >申请售后</button>
        </div>
      </div>

      <div class="cart-summary">
        <div class="total">合计：¥{{ Number(order.totalAmount).toFixed(2) }}</div>
        <div style="display:flex;gap:12px;justify-content:flex-end">
          <button v-if="!isAdminView && order.status === 'PENDING'" class="btn-primary" @click="openPay">立即支付</button>
          <button v-if="!isAdminView && order.status === 'PENDING'" class="btn-outline" @click="handleCancel">取消订单</button>
          <button v-if="!isAdminView && order.status === 'SHIPPED'" class="btn-primary" @click="handleConfirm">确认收货</button>
          <button v-if="(isAdminView || isMerchantView) && order.status === 'PAID'" class="btn-secondary" @click="openShip">确认发货</button>
        </div>
      </div>
    </div>

    <!-- 评价弹窗 -->
    <div v-if="reviewItem" class="modal-overlay" @click.self="reviewItem = null">
      <div class="modal card">
        <h3>评价商品：{{ reviewItem.productName }}</h3>
        <div class="form-group">
          <label>评分（1-5星）</label>
          <select v-model="reviewForm.rating">
            <option v-for="n in 5" :key="n" :value="n">{{ n }} 星</option>
          </select>
        </div>
        <div class="form-group">
          <label>评价内容</label>
          <textarea v-model="reviewForm.content" rows="3" placeholder="分享您的使用体验"></textarea>
        </div>
        <div class="form-group">
          <label>评价图片</label>
          <ImageUpload v-model="reviewForm.images" multiple :max="3" button-text="上传图片" />
        </div>
        <div style="display:flex;gap:12px;margin-top:16px">
          <button class="btn-primary" @click="submitReview">提交评价</button>
          <button class="btn-outline" @click="reviewItem = null">取消</button>
        </div>
      </div>
    </div>

    <!-- 支付弹窗 -->
    <div v-if="showPay" class="modal-overlay" @click.self="showPay = false">
      <div class="modal card">
        <h3>选择支付方式</h3>
        <p style="color:var(--text-light);margin:8px 0 16px">应付金额：¥{{ Number(order?.totalAmount).toFixed(2) }}</p>
        <div class="form-group">
          <label>支付方式</label>
          <select v-model="paymentMethod">
            <option value="WECHAT">微信支付</option>
            <option value="ALIPAY">支付宝</option>
          </select>
        </div>
        <div v-if="pendingPayment" class="notice-box success" style="margin-bottom:12px">
          交易号：{{ pendingPayment.transactionId }}<br>
          <template v-if="pendingPayment.codeUrl && paymentMethod === 'WECHAT'">
            <p style="margin:8px 0 4px">请使用微信扫一扫完成支付：</p>
            <img
              :src="wechatQrUrl(pendingPayment.codeUrl)"
              alt="微信支付二维码"
              class="wechat-qr"
            />
            <p style="font-size:12px;color:var(--text-light);word-break:break-all">{{ pendingPayment.codeUrl }}</p>
          </template>
          <template v-else>
            收银台链接：{{ pendingPayment.paymentUrl }}
          </template>
        </div>
        <div style="display:flex;gap:12px;margin-top:16px">
          <button v-if="!pendingPayment" class="btn-primary" :disabled="paying" @click="initiatePay">
            {{ paying ? '创建中...' : '前往支付' }}
          </button>
          <button v-else class="btn-primary" :disabled="paying" @click="confirmPay">
            {{ paying ? '确认中...' : '确认支付完成' }}
          </button>
          <button v-if="pendingPayment && paymentMethod === 'WECHAT'" class="btn-outline" :disabled="paying" @click="simulateWechatNotify">
            模拟微信扫码支付
          </button>
          <button v-else-if="pendingPayment" class="btn-outline" :disabled="paying" @click="simulateCallback">
            模拟网关回调
          </button>
          <button class="btn-outline" @click="showPay = false">取消</button>
        </div>
      </div>
    </div>

    <!-- 发货弹窗 -->
    <div v-if="showShip" class="modal-overlay" @click.self="showShip = false">
      <div class="modal card">
        <h3>填写物流信息</h3>
        <div class="form-group">
          <label>物流单号</label>
          <input v-model="trackingNo" placeholder="例如 SF1234567890" required />
        </div>
        <div style="display:flex;gap:12px;margin-top:16px">
          <button class="btn-primary" :disabled="shipping" @click="handleShip">
            {{ shipping ? '提交中...' : '确认发货' }}
          </button>
          <button class="btn-outline" @click="showShip = false">取消</button>
        </div>
      </div>
    </div>

    <!-- 售后弹窗 -->
    <div v-if="afterSaleItem" class="modal-overlay" @click.self="afterSaleItem = null">
      <div class="modal card">
        <h3>申请售后：{{ afterSaleItem.productName }}</h3>
        <div class="form-group">
          <label>售后类型</label>
          <select v-model="afterSaleForm.type">
            <option value="REFUND">退款</option>
            <option value="RETURN">退货退款</option>
            <option value="EXCHANGE">换货</option>
          </select>
        </div>
        <div class="form-group">
          <label>原因说明</label>
          <textarea v-model="afterSaleForm.reason" rows="3" required></textarea>
        </div>
        <div class="form-group">
          <label>凭证图片</label>
          <ImageUpload v-model="afterSaleForm.images" multiple :max="3" button-text="上传凭证" />
        </div>
        <div style="display:flex;gap:12px;margin-top:16px">
          <button class="btn-primary" @click="submitAfterSale">提交申请</button>
          <button class="btn-outline" @click="afterSaleItem = null">取消</button>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted } from 'vue'
import { useRoute } from 'vue-router'
import { orderApi, merchantApi, reviewApi, afterSaleApi } from '../api'
import { useAuthStore } from '../stores/auth'
import { useToastStore } from '../stores/toast'
import ImageUpload from '../components/ImageUpload.vue'

const route = useRoute()
const auth = useAuthStore()
const toast = useToastStore()

const isAdminView = computed(() => route.meta.adminOrder === true)
const isMerchantView = computed(() => route.meta.merchantOrder === true)

const order = ref(null)
const logistics = ref(null)
const loading = ref(true)
const reviewItem = ref(null)
const afterSaleItem = ref(null)
const reviewedItems = ref(new Set())
const showPay = ref(false)
const showShip = ref(false)
const shipping = ref(false)
const trackingNo = ref('')
const paying = ref(false)
const paymentMethod = ref('WECHAT')
const pendingPayment = ref(null)

const reviewForm = reactive({ rating: 5, content: '', images: [] })
const afterSaleForm = reactive({ type: 'REFUND', reason: '', images: [] })

const statusMap = { PENDING: '待支付', PAID: '已支付', SHIPPED: '已发货', COMPLETED: '已完成', CANCELLED: '已取消' }
function statusText(s) { return statusMap[s] || s }

const canAfterSale = computed(() => ['PAID', 'SHIPPED', 'COMPLETED'].includes(order.value?.status))

function canReview(item) {
  return ['PAID', 'SHIPPED', 'COMPLETED'].includes(order.value?.status) && item.id && !reviewedItems.value.has(item.id)
}

async function fetchOrder() {
  loading.value = true
  try {
    let res
    if (isAdminView.value) res = await orderApi.adminDetail(route.params.id)
    else if (isMerchantView.value) res = await merchantApi.orderDetail(route.params.id)
    else res = await orderApi.detail(route.params.id)
    order.value = res.data
    await fetchLogistics()
  } catch (e) {
    toast.error(e.message || '加载订单失败')
  } finally {
    loading.value = false
  }
}

async function fetchLogistics() {
  if (!order.value?.trackingNo) {
    logistics.value = null
    return
  }
  if (!['SHIPPED', 'COMPLETED'].includes(order.value.status)) {
    logistics.value = null
    return
  }
  try {
    let res
    if (isAdminView.value) res = await orderApi.adminLogistics(order.value.id)
    else if (isMerchantView.value) res = await merchantApi.orderLogistics(order.value.id)
    else res = await orderApi.logistics(order.value.id)
    logistics.value = res.data
  } catch {
    logistics.value = null
  }
}

function openReview(item) {
  reviewItem.value = item
  reviewForm.rating = 5
  reviewForm.content = ''
  reviewForm.images = []
}

function openAfterSale(item) {
  afterSaleItem.value = item
  afterSaleForm.type = 'REFUND'
  afterSaleForm.reason = ''
  afterSaleForm.images = []
}

async function submitReview() {
  try {
    await reviewApi.create({
      orderItemId: reviewItem.value.id,
      rating: reviewForm.rating,
      content: reviewForm.content,
      images: reviewForm.images
    })
    reviewedItems.value.add(reviewItem.value.id)
    toast.success('评价成功')
    reviewItem.value = null
  } catch (e) {
    toast.error(e.message)
  }
}

async function submitAfterSale() {
  if (!afterSaleForm.reason.trim()) {
    toast.error('请填写原因')
    return
  }
  try {
    await afterSaleApi.create({
      orderItemId: afterSaleItem.value.id,
      type: afterSaleForm.type,
      reason: afterSaleForm.reason,
      images: afterSaleForm.images
    })
    toast.success('售后申请已提交')
    afterSaleItem.value = null
  } catch (e) {
    toast.error(e.message)
  }
}

function openPay() {
  pendingPayment.value = null
  paymentMethod.value = 'WECHAT'
  showPay.value = true
}

async function initiatePay() {
  paying.value = true
  try {
    const res = await orderApi.pay(order.value.id, { paymentMethod: paymentMethod.value })
    pendingPayment.value = res.data
    toast.success('支付单已创建，请确认支付')
  } catch (e) {
    toast.error(e.message)
  } finally {
    paying.value = false
  }
}

async function confirmPay() {
  paying.value = true
  try {
    await orderApi.confirmPay(order.value.id, { transactionId: pendingPayment.value.transactionId })
    toast.success('支付成功')
    showPay.value = false
    fetchOrder()
  } catch (e) {
    toast.error(e.message)
  } finally {
    paying.value = false
  }
}

function wechatQrUrl(codeUrl) {
  return `https://api.qrserver.com/v1/create-qr-code/?size=180x180&data=${encodeURIComponent(codeUrl)}`
}

async function simulateWechatNotify() {
  paying.value = true
  try {
    await orderApi.wechatSimulateNotify(pendingPayment.value.transactionId)
    toast.success('微信扫码支付成功')
    showPay.value = false
    fetchOrder()
  } catch (e) {
    toast.error(e.message)
  } finally {
    paying.value = false
  }
}

async function simulateCallback() {
  paying.value = true
  try {
    await orderApi.paymentCallback({
      transactionId: pendingPayment.value.transactionId,
      signature: 'simulated-signature'
    })
    toast.success('网关回调成功，订单已支付')
    showPay.value = false
    fetchOrder()
  } catch (e) {
    toast.error(e.message)
  } finally {
    paying.value = false
  }
}

function openShip() {
  trackingNo.value = ''
  showShip.value = true
}

async function handleShip() {
  if (!trackingNo.value.trim()) {
    toast.error('请填写物流单号')
    return
  }
  shipping.value = true
  try {
    if (isMerchantView.value) {
      await merchantApi.shipOrder(order.value.id, { trackingNo: trackingNo.value.trim() })
    } else {
      await orderApi.ship(order.value.id, { trackingNo: trackingNo.value.trim() })
    }
    toast.success('已发货')
    showShip.value = false
    fetchOrder()
  } catch (e) {
    toast.error(e.message)
  } finally {
    shipping.value = false
  }
}

async function handleCancel() {
  if (!confirm('确认取消该订单？库存将自动恢复。')) return
  try {
    await orderApi.cancel(order.value.id)
    toast.success('订单已取消')
    fetchOrder()
  } catch (e) {
    toast.error(e.message)
  }
}

async function handleConfirm() {
  if (!confirm('确认已收到商品？')) return
  try {
    await orderApi.confirm(order.value.id)
    toast.success('确认收货成功')
    fetchOrder()
  } catch (e) {
    toast.error(e.message)
  }
}

onMounted(fetchOrder)
</script>

<style scoped>
.logistics-trace {
  padding: 10px 0 10px 12px;
  border-left: 2px solid var(--primary, #2563eb);
  margin-bottom: 8px;
}
.trace-time {
  font-size: 12px;
  color: var(--text-light);
}
.trace-desc {
  font-size: 14px;
  margin-top: 4px;
}
.trace-loc {
  font-size: 12px;
  color: var(--text-light);
  margin-top: 2px;
}
.wechat-qr {
  display: block;
  width: 180px;
  height: 180px;
  margin: 8px auto;
  border: 1px solid var(--border);
  border-radius: 8px;
  background: #fff;
}
</style>
