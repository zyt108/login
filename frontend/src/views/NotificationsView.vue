<template>
  <div class="container">
    <div class="page-header" style="display:flex;justify-content:space-between;align-items:center">
      <h1>消息通知</h1>
      <button v-if="notifications.length" class="btn-text" @click="markAllRead">全部已读</button>
    </div>

    <div v-if="loading" class="loading">加载中...</div>
    <div v-else-if="notifications.length === 0" class="empty-state card">
      <p>暂无消息</p>
      <router-link to="/orders" class="btn-primary">查看订单</router-link>
    </div>
    <div v-else>
      <div
        v-for="item in notifications"
        :key="item.id"
        class="card notification-item"
        :class="{ unread: !item.read }"
        @click="openNotification(item)"
      >
        <div class="notification-header">
          <strong>{{ item.title }}</strong>
          <span class="notification-meta">{{ channelText(item.channel) }} · {{ formatTime(item.createdAt) }}</span>
        </div>
        <p class="notification-content">{{ item.content }}</p>
        <router-link
          v-if="item.orderId"
          :to="`/orders/${item.orderId}`"
          class="btn-text"
          @click.stop
        >
          查看订单
        </router-link>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { notificationApi } from '../api'
import { useToastStore } from '../stores/toast'

const toast = useToastStore()
const notifications = ref([])
const loading = ref(true)

const channelMap = { IN_APP: '站内信', SMS: '短信' }

function channelText(channel) {
  return channelMap[channel] || channel
}

function formatTime(value) {
  if (!value) return ''
  return value.replace('T', ' ').replace('Z', '')
}

async function loadNotifications() {
  loading.value = true
  try {
    const res = await notificationApi.list({ page: 0, size: 50 })
    notifications.value = (res.data.content || []).filter(item => item.channel === 'IN_APP')
  } finally {
    loading.value = false
  }
}

async function openNotification(item) {
  if (item.read) return
  try {
    await notificationApi.markRead(item.id)
    item.read = true
  } catch (e) {
    toast.error(e.message)
  }
}

async function markAllRead() {
  try {
    await notificationApi.markAllRead()
    notifications.value.forEach(item => { item.read = true })
    toast.success('已全部标记为已读')
  } catch (e) {
    toast.error(e.message)
  }
}

onMounted(loadNotifications)
</script>

<style scoped>
.notification-item {
  margin-bottom: 12px;
  cursor: pointer;
  transition: box-shadow 0.2s;
}

.notification-item.unread {
  border-left: 4px solid var(--primary);
}

.notification-header {
  display: flex;
  justify-content: space-between;
  gap: 12px;
  align-items: center;
  margin-bottom: 8px;
}

.notification-meta {
  font-size: 12px;
  color: var(--text-light);
  white-space: nowrap;
}

.notification-content {
  font-size: 14px;
  color: var(--text);
  margin-bottom: 8px;
}
</style>
