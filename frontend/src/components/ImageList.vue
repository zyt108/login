<template>
  <div v-if="images && images.length" class="image-list">
    <a
      v-for="(url, index) in images"
      :key="url + index"
      :href="url"
      target="_blank"
      rel="noopener noreferrer"
    >
      <img :src="url" alt="图片" />
    </a>
  </div>
</template>

<script setup>
defineProps({
  images: {
    type: Array,
    default: () => []
  }
})
</script>

<style scoped>
.image-list {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  margin-top: 8px;
}

.image-list img {
  width: 72px;
  height: 72px;
  object-fit: cover;
  border-radius: 6px;
  border: 1px solid var(--border);
}
</style>
