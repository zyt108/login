<template>
  <div class="container">
    <div class="page-header"><h1>个人中心</h1></div>
    <div class="profile-grid">
      <div class="card profile-info">
        <div class="profile-avatar">{{ auth.user?.username?.[0]?.toUpperCase() }}</div>
        <h2>{{ auth.user?.username }}</h2>
        <p style="color:var(--text-light)">{{ auth.user?.email }}</p>
        <span class="role-badge">{{ roleText }}</span>
      </div>
      <div class="card profile-menu">
        <router-link to="/orders" class="menu-item">📦 我的订单</router-link>
        <router-link to="/cart" class="menu-item">🛒 购物车</router-link>
        <router-link to="/addresses" class="menu-item">📍 收货地址</router-link>
        <router-link to="/after-sales" class="menu-item">🔧 我的售后</router-link>
        <router-link to="/reviews" class="menu-item">⭐ 我的评价</router-link>
        <router-link to="/coupons" class="menu-item">🎫 优惠券</router-link>
        <router-link to="/notifications" class="menu-item">🔔 消息通知</router-link>
        <router-link v-if="auth.isAdmin" to="/admin" class="menu-item">⚙️ 管理后台</router-link>
      </div>
    </div>

    <div v-if="auth.isUser" class="profile-forms">
      <div class="card" style="margin-top:20px">
        <h3>修改昵称</h3>
        <form @submit.prevent="saveProfile" class="admin-form" style="margin-top:12px">
          <div class="form-group">
            <label>用户名</label>
            <input v-model="profileForm.username" required minlength="2" maxlength="50" />
          </div>
          <button class="btn-primary" type="submit" :disabled="profileSaving">
            {{ profileSaving ? '保存中...' : '保存资料' }}
          </button>
        </form>
      </div>

      <div class="card" style="margin-top:20px">
        <h3>修改密码</h3>
        <form @submit.prevent="savePassword" class="admin-form" style="margin-top:12px">
          <div class="form-group">
            <label>当前密码</label>
            <input v-model="passwordForm.oldPassword" type="password" required />
          </div>
          <div class="form-group">
            <label>新密码</label>
            <input v-model="passwordForm.newPassword" type="password" required minlength="6" />
          </div>
          <button class="btn-primary" type="submit" :disabled="passwordSaving">
            {{ passwordSaving ? '提交中...' : '修改密码' }}
          </button>
        </form>
      </div>
    </div>
  </div>
</template>

<script setup>
import { computed, reactive, ref, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { useAuthStore } from '../stores/auth'
import { authApi } from '../api'
import { useToastStore } from '../stores/toast'

const auth = useAuthStore()
const toast = useToastStore()
const router = useRouter()

const profileForm = reactive({ username: '' })
const passwordForm = reactive({ oldPassword: '', newPassword: '' })
const profileSaving = ref(false)
const passwordSaving = ref(false)

const roleText = computed(() => {
  const map = { USER: '普通用户', ADMIN: '管理员', MERCHANT: '商家' }
  return map[auth.user?.role] || auth.user?.role
})

onMounted(() => {
  profileForm.username = auth.user?.username || ''
})

async function saveProfile() {
  profileSaving.value = true
  try {
    const res = await authApi.updateProfile({ username: profileForm.username.trim() })
    auth.user = res.data
    localStorage.setItem('user', JSON.stringify(res.data))
    toast.success('资料已更新')
  } catch (e) {
    toast.error(e.message)
  } finally {
    profileSaving.value = false
  }
}

async function savePassword() {
  passwordSaving.value = true
  try {
    await authApi.changePassword({
      oldPassword: passwordForm.oldPassword,
      newPassword: passwordForm.newPassword
    })
    passwordForm.oldPassword = ''
    passwordForm.newPassword = ''
    toast.success('密码修改成功，请重新登录')
    auth.logout()
    router.push('/login')
  } catch (e) {
    toast.error(e.message)
  } finally {
    passwordSaving.value = false
  }
}
</script>

<style scoped>
.profile-forms {
  max-width: 480px;
}
</style>
