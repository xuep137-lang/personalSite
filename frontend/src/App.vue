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
  margin-top: 60px;
  min-height: calc(100vh - 60px);
  padding: 24px;
  max-width: 1200px;
  margin-inline: auto;
}
</style>
