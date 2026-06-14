<template>
  <div v-if="banners.length" class="banner-carousel">
    <div class="banner-track" :style="{ transform: `translateX(-${current * 100}%)` }">
      <a
        v-for="banner in banners"
        :key="banner.id"
        class="banner-slide"
        :href="banner.linkUrl || '#'"
        @click.prevent="goLink(banner.linkUrl)"
      >
        <img :src="banner.imageUrl" :alt="banner.title" />
        <div class="banner-caption">
          <h2>{{ banner.title }}</h2>
          <p>{{ banner.description }}</p>
        </div>
      </a>
    </div>
    <button v-if="banners.length > 1" class="banner-nav prev" @click="prev">‹</button>
    <button v-if="banners.length > 1" class="banner-nav next" @click="next">›</button>
    <div v-if="banners.length > 1" class="banner-dots">
      <span
        v-for="(_, i) in banners"
        :key="i"
        :class="{ active: i === current }"
        @click="current = i"
      />
    </div>
  </div>
</template>

<script setup>
import { ref, onMounted, onUnmounted } from 'vue'
import { useRouter } from 'vue-router'
import { bannerApi } from '../api'

const router = useRouter()
const banners = ref([])
const current = ref(0)
let timer = null

onMounted(async () => {
  try {
    const res = await bannerApi.list(false)
    banners.value = res.data || []
    if (banners.value.length > 1) {
      timer = setInterval(() => next(), 5000)
    }
  } catch { /* ignore */ }
})

onUnmounted(() => clearInterval(timer))

function next() {
  current.value = (current.value + 1) % banners.value.length
}

function prev() {
  current.value = (current.value - 1 + banners.value.length) % banners.value.length
}

function goLink(url) {
  if (!url) return
  if (url.startsWith('http')) window.open(url, '_blank')
  else router.push(url)
}
</script>
