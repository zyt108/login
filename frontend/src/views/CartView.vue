<template>
  <div class="container">
    <div class="page-header"><h1>购物车</h1></div>

    <div v-if="cartStore.loading" class="loading">加载中...</div>
    <div v-else-if="!items.length" class="empty-state card">
      <p>购物车是空的</p>
      <router-link to="/products" class="btn-primary">去逛逛</router-link>
    </div>
    <template v-else>
      <div class="card">
        <div v-for="item in items" :key="item.id" class="cart-item">
          <div class="cart-item-info">
            <div class="cart-item-name">{{ item.productName }}</div>
            <div class="cart-item-price">¥{{ Number(item.price).toFixed(2) }}</div>
          </div>
          <div class="qty-control">
            <button @click="updateQty(item, item.quantity - 1)" :disabled="item.quantity <= 1">-</button>
            <span>{{ item.quantity }}</span>
            <button @click="updateQty(item, item.quantity + 1)">+</button>
          </div>
          <div class="cart-item-price">¥{{ Number(item.subtotal).toFixed(2) }}</div>
          <button class="btn-text" @click="removeItem(item.id)">删除</button>
        </div>
        <div class="cart-summary">
          <div class="total">合计：¥{{ Number(cartStore.cart.totalPrice).toFixed(2) }}</div>
          <button class="btn-primary" @click="$router.push('/checkout')">去结算</button>
        </div>
      </div>
    </template>
  </div>
</template>

<script setup>
import { computed, onMounted } from 'vue'
import { useCartStore } from '../stores/cart'
import { useToastStore } from '../stores/toast'

const cartStore = useCartStore()
const toast = useToastStore()

const items = computed(() => cartStore.cart?.items || [])

onMounted(() => cartStore.fetchCart())

async function updateQty(item, qty) {
  if (qty < 1) return
  try {
    await cartStore.updateItem(item.id, qty)
  } catch (e) {
    toast.error(e.message)
  }
}

async function removeItem(id) {
  try {
    await cartStore.removeItem(id)
    toast.success('已移除')
  } catch (e) {
    toast.error(e.message)
  }
}
</script>
