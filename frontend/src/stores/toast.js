import { defineStore } from 'pinia'
import { ref } from 'vue'

export const useToastStore = defineStore('toast', () => {
  const message = ref('')
  const type = ref('info')
  let timer = null

  function show(msg, msgType = 'info') {
    message.value = msg
    type.value = msgType
    clearTimeout(timer)
    timer = setTimeout(() => {
      message.value = ''
    }, 3000)
  }

  function success(msg) { show(msg, 'success') }
  function error(msg) { show(msg, 'error') }

  return { message, type, show, success, error }
})
