<template>
  <div v-if="totalPages > 1" class="pagination">
    <button :disabled="page === 0" @click="$emit('change', page - 1)">上一页</button>
    <button class="active">{{ page + 1 }} / {{ totalPages }}</button>
    <button :disabled="page >= totalPages - 1" @click="$emit('change', page + 1)">下一页</button>
    <span class="pagination-total">共 {{ totalElements }} 条</span>
  </div>
</template>

<script setup>
defineProps({
  page: { type: Number, required: true },
  totalPages: { type: Number, required: true },
  totalElements: { type: Number, default: 0 }
})
defineEmits(['change'])
</script>

<style scoped>
.pagination-total {
  margin-left: 12px;
  font-size: 13px;
  color: var(--text-light);
}
</style>
