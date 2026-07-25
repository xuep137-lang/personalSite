<template>
  <TopBar />
  <main class="main-content">
    <router-view />
  </main>
</template>

<script setup lang="ts">
import TopBar from '@/components/TopBar.vue'
</script>

<style>
.main-content {
  margin-top: 64px;
  min-height: calc(100vh - 64px);
}
</style>
