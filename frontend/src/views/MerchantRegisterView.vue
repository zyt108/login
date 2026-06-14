<template>
  <div class="form-card" style="max-width:520px">
    <h2>商家入驻申请</h2>
    <form @submit.prevent="handleSubmit">
      <div class="form-group">
        <label>店铺名称</label>
        <input v-model="form.name" required placeholder="请输入店铺名称" />
        <p v-if="errors.name" class="form-error">{{ errors.name }}</p>
      </div>
      <div class="form-group">
        <label>联系邮箱</label>
        <input v-model="form.email" type="email" required />
        <p v-if="errors.email" class="form-error">{{ errors.email }}</p>
      </div>
      <div class="form-group">
        <label>登录密码</label>
        <input v-model="form.password" type="password" required placeholder="至少6位" />
        <p v-if="errors.password" class="form-error">{{ errors.password }}</p>
      </div>
      <div class="form-group">
        <label>联系人</label>
        <input v-model="form.contactName" required />
      </div>
      <div class="form-group">
        <label>联系电话</label>
        <input v-model="form.phone" required placeholder="11位手机号" />
        <p v-if="errors.phone" class="form-error">{{ errors.phone }}</p>
      </div>
      <div class="form-group">
        <label>经营地址</label>
        <input v-model="form.address" placeholder="选填" />
      </div>
      <div class="form-group">
        <label>营业执照号</label>
        <input v-model="form.businessLicense" placeholder="选填" />
      </div>
      <button class="btn-primary btn-block" :disabled="submitting">
        {{ submitting ? '提交中...' : '提交入驻申请' }}
      </button>
    </form>
    <p class="form-footer">已有商家账号？<router-link to="/merchant/login">去登录</router-link></p>
  </div>
</template>

<script setup>
import { reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { merchantApi } from '../api'
import { useToastStore } from '../stores/toast'

const router = useRouter()
const toast = useToastStore()
const submitting = ref(false)
const form = reactive({ name: '', email: '', password: '', contactName: '', phone: '', address: '', businessLicense: '' })
const errors = reactive({ name: '', email: '', password: '', phone: '' })

function validate() {
  Object.keys(errors).forEach(k => errors[k] = '')
  if (!form.name.trim()) errors.name = '请输入店铺名称'
  if (!form.email || !/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(form.email)) errors.email = '邮箱格式不正确'
  if (!form.password || form.password.length < 6) errors.password = '密码至少6位'
  if (!/^1[3-9]\d{9}$/.test(form.phone)) errors.phone = '手机号格式不正确'
  return !Object.values(errors).some(Boolean)
}

async function handleSubmit() {
  if (!validate()) return
  submitting.value = true
  try {
    await merchantApi.register(form)
    toast.success('入驻申请已提交，请等待审核')
    router.push('/merchant/login')
  } catch (e) {
    toast.error(e.message)
  } finally {
    submitting.value = false
  }
}
</script>
