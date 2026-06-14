<template>

  <div class="container">

    <div class="page-header">

      <h1>优惠券中心</h1>

      <p>领取后可在结算时使用</p>

    </div>



    <div v-if="auth.isLoggedIn && myCoupons.length" class="card" style="margin-bottom:24px;padding:20px">

      <h3 style="margin-bottom:12px">我的券包（{{ myCoupons.length }}）</h3>

      <div class="coupon-grid">

        <div v-for="uc in myCoupons" :key="uc.id" class="coupon-card claimed">

          <div class="coupon-value">

            <template v-if="uc.coupon?.discountType === 'PERCENT'">{{ uc.coupon.discountValue }}<small>%</small></template>

            <template v-else>¥{{ uc.coupon?.discountValue }}</template>

          </div>

          <div class="coupon-info">

            <h3>{{ uc.coupon?.name }}</h3>

            <p>已领取 · {{ uc.coupon?.minAmount > 0 ? `满${uc.coupon.minAmount}可用` : '无门槛' }}</p>

          </div>

        </div>

      </div>

    </div>



    <div v-if="loading" class="loading">加载中...</div>

    <div v-else-if="coupons.length === 0" class="empty-state card">

      <p>暂无可用优惠券</p>

    </div>

    <div v-else class="coupon-grid">

      <div v-for="c in coupons" :key="c.id" class="coupon-card">

        <div class="coupon-value">

          <template v-if="c.discountType === 'PERCENT'">{{ c.discountValue }}<small>%</small></template>

          <template v-else>¥{{ c.discountValue }}</template>

        </div>

        <div class="coupon-info">

          <h3>{{ c.name }}</h3>

          <p>{{ c.description }}</p>

          <p class="coupon-meta">

            {{ c.minAmount > 0 ? `满${c.minAmount}可用` : '无门槛' }}

            · 剩余 {{ c.totalQuantity - c.usedQuantity }} 张

            · 每人限领 {{ c.perUserLimit }} 张

          </p>

          <button

            v-if="auth.isLoggedIn"

            class="btn-primary btn-sm"

            style="margin-top:8px"

            :disabled="claiming === c.id"

            @click="claimCoupon(c.id)"

          >{{ claiming === c.id ? '领取中...' : '立即领取' }}</button>

          <router-link v-else to="/login" class="btn-outline btn-sm" style="margin-top:8px;display:inline-block">登录领取</router-link>

        </div>

      </div>

    </div>

  </div>

</template>



<script setup>

import { ref, onMounted } from 'vue'

import { couponApi } from '../api'

import { useAuthStore } from '../stores/auth'

import { useToastStore } from '../stores/toast'



const auth = useAuthStore()

const toast = useToastStore()

const coupons = ref([])

const myCoupons = ref([])

const loading = ref(true)

const claiming = ref(null)



async function loadData() {

  loading.value = true

  try {

    const tasks = [couponApi.available().then(r => { coupons.value = r.data })]

    if (auth.isLoggedIn) {

      tasks.push(couponApi.my().then(r => { myCoupons.value = r.data }))

    }

    await Promise.all(tasks)

  } finally {

    loading.value = false

  }

}



async function claimCoupon(id) {

  claiming.value = id

  try {

    await couponApi.claim(id)

    toast.success('领取成功')

    await loadData()

  } catch (e) {

    toast.error(e.message)

  } finally {

    claiming.value = null

  }

}



onMounted(loadData)

</script>

