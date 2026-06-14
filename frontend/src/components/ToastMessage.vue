<template>
  <Transition name="toast">
    <div v-if="toast.message" class="toast" :class="toast.type">
      {{ toast.message }}
    </div>
  </Transition>
</template>

<script setup>
import { useToastStore } from '../stores/toast'
const toast = useToastStore()
</script>
