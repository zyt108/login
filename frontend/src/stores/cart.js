import { defineStore } from 'pinia'
import { ref } from 'vue'
import { cartApi } from '../api'

export const useCartStore = defineStore('cart', () => {
  const cart = ref(null)
  const loading = ref(false)

  async function fetchCart() {
    loading.value = true
    try {
      const res = await cartApi.get()
      cart.value = res.data
    } finally {
      loading.value = false
    }
  }

  async function addItem(productId, quantity = 1) {
    const res = await cartApi.add({ productId, quantity })
    cart.value = res.data
    return res
  }

  async function updateItem(itemId, quantity) {
    const res = await cartApi.update(itemId, { quantity })
    cart.value = res.data
    return res
  }

  async function removeItem(itemId) {
    const res = await cartApi.remove(itemId)
    cart.value = res.data
    return res
  }

  return { cart, loading, fetchCart, addItem, updateItem, removeItem }
})
