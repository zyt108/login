import { createApp } from 'vue'
import { createPinia } from 'pinia'
import App from './App.vue'
import router from './router'
import './assets/style.css'
import { useAuthStore } from './stores/auth'

const app = createApp(App)
const pinia = createPinia()
app.use(pinia)
app.use(router)

async function bootstrap() {
  const auth = useAuthStore()
  if (auth.token) {
    try {
      await auth.initSession()
    } catch {
      auth.logout()
    }
  }
  app.mount('#app')
}

bootstrap()
