<template>
  <div class="form-card">
    <h2>用户登录</h2>
    <form @submit.prevent="handleSubmit">
      <div class="form-group">
        <label>邮箱</label>
        <input v-model="form.email" type="email" placeholder="请输入邮箱" />
        <p v-if="errors.email" class="form-error">{{ errors.email }}</p>
      </div>
      <div class="form-group">
        <label>密码</label>
        <input v-model="form.password" type="password" placeholder="请输入密码" />
        <p v-if="errors.password" class="form-error">{{ errors.password }}</p>
      </div>
      <button class="btn-primary btn-block" :disabled="submitting">{{ submitting ? '登录中...' : '登录' }}</button>
    </form>
    <p class="form-footer">还没有账号？<router-link to="/register">立即注册</router-link></p>
    <p class="form-footer" style="margin-top:8px"><router-link to="/forgot-password">忘记密码？</router-link></p>
    <p class="form-footer" style="margin-top:8px;font-size:12px">测试账号：user@example.com / user123</p>
  </div>
</template>

<script setup>
import { ref, reactive } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import { authApi } from '../api'
import { useAuthStore } from '../stores/auth'
import { useCartStore } from '../stores/cart'
import { useToastStore } from '../stores/toast'

const router = useRouter()
const route = useRoute()
const auth = useAuthStore()
const cartStore = useCartStore()
const toast = useToastStore()

const form = reactive({ email: '', password: '' })
const errors = reactive({ email: '', password: '' })
const submitting = ref(false)

function validate() {
  errors.email = ''
  errors.password = ''
  if (!form.email) errors.email = '请输入邮箱'
  else if (!/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(form.email)) errors.email = '邮箱格式不正确'
  if (!form.password) errors.password = '请输入密码'
  else if (form.password.length < 6) errors.password = '密码至少6位'
  return !errors.email && !errors.password
}

async function handleSubmit() {
  if (!validate()) return
  submitting.value = true
  try {
    const res = await authApi.login(form)
    auth.setAuth(res.data)
    await cartStore.fetchCart().catch(() => {})
    toast.success('登录成功')
    router.push(route.query.redirect || '/')
  } catch (e) {
    toast.error(e.message)
  } finally {
    submitting.value = false
  }
}
</script>
