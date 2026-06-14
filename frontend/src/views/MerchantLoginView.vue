<template>
  <div class="form-card">
    <h2>商家登录</h2>
    <form @submit.prevent="handleSubmit">
      <div class="form-group">
        <label>邮箱</label>
        <input v-model="form.email" type="email" required />
      </div>
      <div class="form-group">
        <label>密码</label>
        <input v-model="form.password" type="password" required />
      </div>
      <button class="btn-primary btn-block" :disabled="submitting">
        {{ submitting ? '登录中...' : '登录' }}
      </button>
    </form>
    <p class="form-footer">还没有商家账号？<router-link to="/merchant/register">申请入驻</router-link></p>
    <p class="form-footer" style="font-size:12px;margin-top:8px">测试账号：merchant@example.com / merchant123</p>
  </div>
</template>

<script setup>
import { reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { merchantApi } from '../api'
import { useAuthStore } from '../stores/auth'
import { useToastStore } from '../stores/toast'

const router = useRouter()
const auth = useAuthStore()
const toast = useToastStore()
const form = reactive({ email: '', password: '' })
const submitting = ref(false)

async function handleSubmit() {
  submitting.value = true
  try {
    const res = await merchantApi.login(form)
    auth.setAuth(res.data)
    toast.success('登录成功')
    router.push('/merchant')
  } catch (e) {
    toast.error(e.message)
  } finally {
    submitting.value = false
  }
}
</script>
