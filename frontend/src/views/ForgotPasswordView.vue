<template>
  <div class="form-card">
    <h2>{{ step === 1 ? '忘记密码' : '重置密码' }}</h2>

    <form v-if="step === 1" @submit.prevent="sendCode">
      <div class="form-group">
        <label>注册邮箱</label>
        <input v-model="email" type="email" placeholder="请输入注册邮箱" />
        <p v-if="errors.email" class="form-error">{{ errors.email }}</p>
      </div>
      <p class="form-hint">验证码将模拟发送至邮箱；开发环境会在下方直接显示验证码。</p>
      <p v-if="devCode" class="dev-code">开发验证码：<strong>{{ devCode }}</strong></p>
      <button class="btn-primary btn-block" :disabled="submitting">
        {{ submitting ? '发送中...' : '发送验证码' }}
      </button>
    </form>

    <form v-else @submit.prevent="resetPassword">
      <div class="form-group">
        <label>邮箱</label>
        <input v-model="email" type="email" readonly />
      </div>
      <div class="form-group">
        <label>验证码</label>
        <input v-model="code" placeholder="6位验证码" maxlength="6" />
        <p v-if="errors.code" class="form-error">{{ errors.code }}</p>
      </div>
      <div class="form-group">
        <label>新密码</label>
        <input v-model="newPassword" type="password" placeholder="至少6位" />
        <p v-if="errors.newPassword" class="form-error">{{ errors.newPassword }}</p>
      </div>
      <button class="btn-primary btn-block" :disabled="submitting">
        {{ submitting ? '提交中...' : '重置密码' }}
      </button>
      <button type="button" class="btn-outline btn-block" style="margin-top:12px" @click="step = 1">
        重新发送验证码
      </button>
    </form>

    <p class="form-footer"><router-link to="/login">返回登录</router-link></p>
  </div>
</template>

<script setup>
import { ref, reactive } from 'vue'
import { useRouter } from 'vue-router'
import { authApi } from '../api'
import { useToastStore } from '../stores/toast'

const router = useRouter()
const toast = useToastStore()

const step = ref(1)
const email = ref('')
const code = ref('')
const newPassword = ref('')
const errors = reactive({ email: '', code: '', newPassword: '' })
const submitting = ref(false)
const devCode = ref('')

function validateEmail() {
  errors.email = ''
  if (!email.value) errors.email = '请输入邮箱'
  else if (!/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(email.value)) errors.email = '邮箱格式不正确'
  return !errors.email
}

function validateReset() {
  errors.code = ''
  errors.newPassword = ''
  if (!code.value) errors.code = '请输入验证码'
  if (!newPassword.value) errors.newPassword = '请输入新密码'
  else if (newPassword.value.length < 6) errors.newPassword = '密码至少6位'
  return !errors.code && !errors.newPassword
}

async function sendCode() {
  if (!validateEmail()) return
  submitting.value = true
  try {
    const res = await authApi.forgotPassword({ email: email.value })
    devCode.value = res.data?.devCode || ''
    toast.success(devCode.value ? `验证码：${devCode.value}` : '验证码已发送')
    step.value = 2
  } catch (e) {
    toast.error(e.message)
  } finally {
    submitting.value = false
  }
}

async function resetPassword() {
  if (!validateReset()) return
  submitting.value = true
  try {
    await authApi.resetPassword({
      email: email.value,
      code: code.value.trim(),
      newPassword: newPassword.value
    })
    toast.success('密码重置成功，请登录')
    router.push('/login')
  } catch (e) {
    toast.error(e.message)
  } finally {
    submitting.value = false
  }
}
</script>

<style scoped>
.form-hint {
  font-size: 12px;
  color: var(--text-light);
  margin-bottom: 16px;
  line-height: 1.5;
}
.dev-code {
  padding: 12px;
  margin-bottom: 16px;
  background: #f0fdf4;
  border: 1px solid #86efac;
  border-radius: 8px;
  font-size: 14px;
}
</style>
