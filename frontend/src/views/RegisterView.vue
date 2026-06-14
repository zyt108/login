<template>
  <div class="form-card">
    <h2>用户注册</h2>
    <form @submit.prevent="handleSubmit">
      <div class="form-group">
        <label>用户名</label>
        <input v-model="form.username" placeholder="2-50个字符" />
        <p v-if="errors.username" class="form-error">{{ errors.username }}</p>
      </div>
      <div class="form-group">
        <label>邮箱</label>
        <input v-model="form.email" type="email" placeholder="请输入邮箱" />
        <p v-if="errors.email" class="form-error">{{ errors.email }}</p>
      </div>
      <div class="form-group">
        <label>密码</label>
        <input v-model="form.password" type="password" placeholder="至少6位" />
        <p v-if="errors.password" class="form-error">{{ errors.password }}</p>
      </div>
      <button class="btn-primary btn-block" :disabled="submitting">{{ submitting ? '注册中...' : '注册' }}</button>
    </form>
    <p class="form-footer">已有账号？<router-link to="/login">去登录</router-link></p>
  </div>
</template>

<script setup>
import { ref, reactive } from 'vue'
import { useRouter } from 'vue-router'
import { authApi } from '../api'
import { useToastStore } from '../stores/toast'

const router = useRouter()
const toast = useToastStore()

const form = reactive({ username: '', email: '', password: '' })
const errors = reactive({ username: '', email: '', password: '' })
const submitting = ref(false)

function validate() {
  errors.username = ''
  errors.email = ''
  errors.password = ''
  if (!form.username || form.username.length < 2) errors.username = '用户名至少2个字符'
  if (!form.email) errors.email = '请输入邮箱'
  else if (!/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(form.email)) errors.email = '邮箱格式不正确'
  if (!form.password || form.password.length < 6) errors.password = '密码至少6位'
  return !errors.username && !errors.email && !errors.password
}

async function handleSubmit() {
  if (!validate()) return
  submitting.value = true
  try {
    await authApi.register(form)
    toast.success('注册成功，请登录')
    router.push('/login')
  } catch (e) {
    toast.error(e.message)
  } finally {
    submitting.value = false
  }
}
</script>
