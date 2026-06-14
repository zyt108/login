<template>
  <div class="app">
    <NavBar />
    <main class="main-content">
      <router-view />
    </main>
    <footer class="footer">
      <p>电商购物平台 · 课程设计演示项目</p>
    </footer>
    <ToastMessage />
  </div>
</template>

<script setup>
import NavBar from './components/NavBar.vue'
import ToastMessage from './components/ToastMessage.vue'
</script>
