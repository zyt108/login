<template>
  <div class="product-gallery">
    <img class="detail-image" :src="activeImage" :alt="alt" />
    <div v-if="images.length > 1" class="gallery-thumbs">
      <button
        v-for="(url, index) in images"
        :key="url + index"
        type="button"
        :class="{ active: url === activeImage }"
        @click="activeImage = url"
      >
        <img :src="url" :alt="`${alt}-${index + 1}`" />
      </button>
    </div>
  </div>
</template>

<script setup>
import { ref, watch } from 'vue'

const props = defineProps({
  images: {
    type: Array,
    default: () => []
  },
  fallback: {
    type: String,
    required: true
  },
  alt: {
    type: String,
    default: '商品图片'
  }
})

const activeImage = ref(props.images[0] || props.fallback)

watch(() => props.images, (value) => {
  activeImage.value = (value && value.length > 0) ? value[0] : props.fallback
}, { immediate: true })

watch(() => props.fallback, (value) => {
  if (!props.images || props.images.length === 0) {
    activeImage.value = value
  }
})
</script>

<style scoped>
.product-gallery {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.gallery-thumbs {
  display: flex;
  gap: 8px;
  flex-wrap: wrap;
}

.gallery-thumbs button {
  padding: 0;
  border: 2px solid transparent;
  border-radius: 8px;
  background: none;
  cursor: pointer;
}

.gallery-thumbs button.active {
  border-color: var(--primary);
}

.gallery-thumbs img {
  width: 64px;
  height: 64px;
  object-fit: cover;
  border-radius: 6px;
  display: block;
}
</style>
