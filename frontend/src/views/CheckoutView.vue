<template>
  <div class="container">
    <div class="page-header"><h1>确认订单</h1></div>

    <div class="checkout-layout">
      <div class="card">
        <h3 style="margin-bottom:16px">收货信息</h3>

        <div v-if="addresses.length" class="address-select-list">
          <label
            v-for="addr in addresses"
            :key="addr.id"
            class="address-option"
            :class="{ selected: selectedAddressId === addr.id }"
          >
            <input type="radio" :value="addr.id" v-model="selectedAddressId" />
            <div>
              <strong>{{ addr.name }}</strong> {{ addr.phone }}
              <span v-if="addr.isDefault" class="default-tag">默认</span>
              <p>{{ fullAddress(addr) }}</p>
            </div>
          </label>
        </div>
        <p v-else style="color:var(--text-light);margin-bottom:12px">
          暂无保存地址，
          <router-link to="/addresses" style="color:var(--primary)">去添加</router-link>
        </p>

        <div v-if="!selectedAddressId" style="margin-top:12px">
          <div class="form-group">
            <label>收货地址</label>
            <input v-model="form.address" placeholder="请输入详细地址" />
            <p v-if="errors.address" class="form-error">{{ errors.address }}</p>
          </div>
          <div class="form-group">
            <label>联系电话</label>
            <input v-model="form.phone" placeholder="请输入手机号" />
            <p v-if="errors.phone" class="form-error">{{ errors.phone }}</p>
          </div>
        </div>

        <div class="form-group" style="margin-top:12px">
          <label>备注（选填）</label>
          <textarea v-model="form.remark" rows="2"></textarea>
        </div>
      </div>

      <div class="card">
        <h3 style="margin-bottom:16px">优惠券</h3>
        <div v-if="coupons.length" class="coupon-select-list">
          <label class="address-option" :class="{ selected: !selectedCouponId }">
            <input type="radio" :value="null" v-model="selectedCouponId" />
            <span>不使用优惠券</span>
          </label>
          <label
            v-for="c in coupons"
            :key="c.id"
            class="address-option"
            :class="{ selected: selectedCouponId === c.id, disabled: !canUseCoupon(c) }"
          >
            <input type="radio" :value="c.id" v-model="selectedCouponId" :disabled="!canUseCoupon(c)" />
            <div>
              <strong>{{ c.name }}</strong>
              <p>{{ c.description }} · {{ c.minAmount > 0 ? `满${c.minAmount}可用` : '无门槛' }}</p>
            </div>
          </label>
        </div>
        <p v-else style="color:var(--text-light)">暂无可用优惠券</p>

        <div class="cart-summary" style="margin-top:20px;border-top:1px solid var(--border);padding-top:16px">
          <p>商品数量：{{ cartStore.cart?.totalCount || 0 }} 件</p>
          <p>商品金额：¥{{ subtotal.toFixed(2) }}</p>
          <p v-if="discount > 0" style="color:var(--success)">优惠：-¥{{ discount.toFixed(2) }}</p>
          <p class="total">应付金额：¥{{ payable.toFixed(2) }}</p>
        </div>

        <button class="btn-primary btn-block" :disabled="submitting" @click="handleSubmit">
          {{ submitting ? '提交中...' : '提交订单' }}
        </button>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { orderApi, addressApi, couponApi } from '../api'
import { useCartStore } from '../stores/cart'
import { useToastStore } from '../stores/toast'

const router = useRouter()
const cartStore = useCartStore()
const toast = useToastStore()

const form = reactive({ address: '', phone: '', remark: '' })
const errors = reactive({ address: '', phone: '' })
const submitting = ref(false)
const addresses = ref([])
const coupons = ref([])
const selectedAddressId = ref(null)
const selectedCouponId = ref(null)

const subtotal = computed(() => Number(cartStore.cart?.totalPrice || 0))

const selectedCoupon = computed(() => coupons.value.find(c => c.id === selectedCouponId.value))

const discount = computed(() => {
  const c = selectedCoupon.value
  if (!c || !canUseCoupon(c)) return 0
  if (c.discountType === 'PERCENT') return subtotal.value * Number(c.discountValue) / 100
  return Math.min(Number(c.discountValue), subtotal.value)
})

const payable = computed(() => Math.max(subtotal.value - discount.value, 0))

function fullAddress(addr) {
  return [addr.province, addr.city, addr.district, addr.detail].filter(Boolean).join(' ')
}

function canUseCoupon(c) {
  return subtotal.value >= Number(c.minAmount || 0)
}

onMounted(async () => {
  await cartStore.fetchCart()
  try {
    const [addrRes, couponRes] = await Promise.all([
      addressApi.list(),
      couponApi.my()
    ])
    addresses.value = addrRes.data
    coupons.value = couponRes.data.map(uc => uc.coupon).filter(Boolean)
    const defaultAddr = addresses.value.find(a => a.isDefault)
    if (defaultAddr) selectedAddressId.value = defaultAddr.id
    else if (addresses.value.length) selectedAddressId.value = addresses.value[0].id
  } catch { /* ignore */ }
})

function validate() {
  errors.address = ''
  errors.phone = ''
  if (selectedAddressId.value) return true
  if (!form.address.trim()) errors.address = '请输入收货地址'
  if (!form.phone.trim()) errors.phone = '请输入联系电话'
  else if (!/^1[3-9]\d{9}$/.test(form.phone)) errors.phone = '手机号格式不正确'
  return !errors.address && !errors.phone
}

function buildOrderData() {
  const data = { remark: form.remark }
  if (selectedAddressId.value) {
    const addr = addresses.value.find(a => a.id === selectedAddressId.value)
    data.address = fullAddress(addr)
    data.phone = addr.phone
  } else {
    data.address = form.address
    data.phone = form.phone
  }
  if (selectedCouponId.value) data.couponId = selectedCouponId.value
  return data
}

async function handleSubmit() {
  if (!validate()) return
  submitting.value = true
  try {
    const res = await orderApi.create(buildOrderData())
    cartStore.cart = null
    toast.success('订单创建成功，请完成支付')
    router.push(`/orders/${res.data.id}`)
  } catch (e) {
    toast.error(e.message)
  } finally {
    submitting.value = false
  }
}
</script>
