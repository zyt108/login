<template>
  <div class="image-upload">
    <div v-if="!multiple && modelValue" class="preview-wrap">
      <img :src="modelValue" alt="preview" class="preview-img" />
      <button type="button" class="btn-text remove-btn" @click="clearSingle">移除</button>
    </div>

    <div v-if="multiple && images.length" class="preview-list">
      <div v-for="(url, index) in images" :key="url + index" class="preview-item">
        <img :src="url" alt="preview" />
        <button type="button" class="remove-dot" @click="removeAt(index)">×</button>
      </div>
    </div>

    <label v-if="canAddMore" class="upload-trigger">
      <input
        type="file"
        accept="image/jpeg,image/png,image/gif,image/webp"
        :multiple="multiple"
        hidden
        @change="onFileChange"
      />
      {{ uploading ? '上传中...' : buttonText }}
    </label>
    <p v-if="hint" class="upload-hint">{{ hint }}</p>
  </div>
</template>

<script setup>
import { computed, ref } from 'vue'
import { uploadApi } from '../api'
import { useToastStore } from '../stores/toast'

const props = defineProps({
  modelValue: {
    type: [String, Array],
    default: ''
  },
  multiple: {
    type: Boolean,
    default: false
  },
  max: {
    type: Number,
    default: 5
  },
  buttonText: {
    type: String,
    default: '上传图片'
  },
  hint: {
    type: String,
    default: '支持 JPG/PNG/GIF/WebP，最大 5MB'
  }
})

const emit = defineEmits(['update:modelValue'])
const toast = useToastStore()
const uploading = ref(false)

const images = computed(() => (Array.isArray(props.modelValue) ? props.modelValue : []))

const canAddMore = computed(() => {
  if (!props.multiple) return !props.modelValue
  return images.value.length < props.max
})

async function onFileChange(event) {
  const files = Array.from(event.target.files || [])
  event.target.value = ''
  if (!files.length) return

  const selected = props.multiple
    ? files.slice(0, props.max - images.value.length)
    : files.slice(0, 1)

  uploading.value = true
  try {
    const urls = []
    for (const file of selected) {
      const res = await uploadApi.image(file)
      urls.push(res.data.url)
    }
    if (props.multiple) {
      emit('update:modelValue', [...images.value, ...urls])
    } else {
      emit('update:modelValue', urls[0] || '')
    }
  } catch (e) {
    toast.error(e.message)
  } finally {
    uploading.value = false
  }
}

function clearSingle() {
  emit('update:modelValue', '')
}

function removeAt(index) {
  const next = [...images.value]
  next.splice(index, 1)
  emit('update:modelValue', next)
}
</script>

<style scoped>
.image-upload {
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.preview-wrap {
  display: flex;
  align-items: center;
  gap: 12px;
}

.preview-img {
  width: 120px;
  height: 120px;
  object-fit: cover;
  border-radius: 8px;
  border: 1px solid var(--border);
}

.preview-list {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}

.preview-item {
  position: relative;
}

.preview-item img {
  width: 80px;
  height: 80px;
  object-fit: cover;
  border-radius: 8px;
  border: 1px solid var(--border);
}

.remove-dot {
  position: absolute;
  top: -6px;
  right: -6px;
  width: 20px;
  height: 20px;
  border-radius: 50%;
  border: none;
  background: var(--error);
  color: #fff;
  cursor: pointer;
  line-height: 1;
}

.upload-trigger {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  padding: 8px 16px;
  border: 1px dashed var(--border);
  border-radius: 8px;
  cursor: pointer;
  color: var(--primary);
  width: fit-content;
}

.upload-hint {
  font-size: 12px;
  color: var(--text-light);
  margin: 0;
}
</style>
