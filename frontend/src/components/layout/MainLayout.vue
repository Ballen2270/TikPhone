<template>
  <div class="main-layout">
    <AppSidebar />
    <div class="main-content">
      <router-view />
    </div>
  </div>
</template>

<script setup lang="ts">
import { onMounted } from 'vue'
import { useAuthStore } from '@/stores/auth'
import AppSidebar from './AppSidebar.vue'

const authStore = useAuthStore()

onMounted(async () => {
  if (authStore.isLoggedIn && !authStore.user) {
    await authStore.fetchCurrentUser()
  }
})
</script>

<style scoped lang="scss">
.main-layout {
  display: flex;
  width: 100%;
  height: 100vh;
  overflow: hidden;
}

.main-content {
  flex: 1;
  overflow-y: auto;
  background-color: #f0f2f5;
}
</style>
