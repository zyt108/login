<template>
  <div class="container">
    <div class="page-header">
      <h1>收货地址</h1>
      <button class="btn-primary btn-sm" @click="showForm = !showForm">
        {{ showForm ? '取消' : '新增地址' }}
      </button>
    </div>

    <div v-if="showForm" class="card" style="margin-bottom:20px">
      <h3 style="margin-bottom:16px">{{ editing ? '编辑地址' : '新增地址' }}</h3>
      <form @submit.prevent="handleSave" style="display:grid;grid-template-columns:1fr 1fr;gap:12px">
        <div class="form-group">
          <label>收货人</label>
          <input v-model="form.name" required />
        </div>
        <div class="form-group">
          <label>手机号</label>
          <input v-model="form.phone" required />
        </div>
        <div class="form-group">
          <label>省份</label>
          <input v-model="form.province" />
        </div>
        <div class="form-group">
          <label>城市</label>
          <input v-model="form.city" />
        </div>
        <div class="form-group">
          <label>区县</label>
          <input v-model="form.district" />
        </div>
        <div class="form-group">
          <label>详细地址</label>
          <input v-model="form.detail" required />
        </div>
        <div class="form-group" style="grid-column:1/-1">
          <label><input type="checkbox" v-model="form.isDefault" /> 设为默认地址</label>
        </div>
        <div style="grid-column:1/-1">
          <button class="btn-primary" type="submit">保存</button>
        </div>
      </form>
    </div>

    <div v-if="loading" class="loading">加载中...</div>
    <div v-else-if="addresses.length === 0" class="empty-state card">
      <p>暂无收货地址</p>
    </div>
    <div v-else class="address-list">
      <div v-for="addr in addresses" :key="addr.id" class="card address-card">
        <div class="address-info">
          <span v-if="addr.isDefault" class="default-tag">默认</span>
          <strong>{{ addr.name }}</strong> {{ addr.phone }}
          <p>{{ fullAddress(addr) }}</p>
        </div>
        <div class="address-actions">
          <button class="btn-text" @click="editAddress(addr)">编辑</button>
          <button class="btn-text" style="color:var(--error)" @click="removeAddress(addr.id)">删除</button>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { addressApi } from '../api'
import { useToastStore } from '../stores/toast'

const toast = useToastStore()
const addresses = ref([])
const loading = ref(true)
const showForm = ref(false)
const editing = ref(null)
const form = reactive({ name: '', phone: '', province: '', city: '', district: '', detail: '', isDefault: false })

function fullAddress(addr) {
  return [addr.province, addr.city, addr.district, addr.detail].filter(Boolean).join(' ')
}

async function fetchAddresses() {
  loading.value = true
  try {
    const res = await addressApi.list()
    addresses.value = res.data
  } finally {
    loading.value = false
  }
}

function resetForm() {
  editing.value = null
  Object.assign(form, { name: '', phone: '', province: '', city: '', district: '', detail: '', isDefault: false })
}

function editAddress(addr) {
  editing.value = addr.id
  showForm.value = true
  Object.assign(form, { name: addr.name, phone: addr.phone, province: addr.province || '', city: addr.city || '', district: addr.district || '', detail: addr.detail, isDefault: addr.isDefault })
}

async function handleSave() {
  try {
    if (editing.value) await addressApi.update(editing.value, form)
    else await addressApi.create(form)
    toast.success('保存成功')
    showForm.value = false
    resetForm()
    fetchAddresses()
  } catch (e) {
    toast.error(e.message)
  }
}

async function removeAddress(id) {
  if (!confirm('确认删除？')) return
  try {
    await addressApi.remove(id)
    toast.success('已删除')
    fetchAddresses()
  } catch (e) {
    toast.error(e.message)
  }
}

onMounted(fetchAddresses)
</script>
