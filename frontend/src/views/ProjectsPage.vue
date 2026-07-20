<template>
  <div class="projects-page">
    <h2>往期项目</h2>
    <p class="subtitle">以下是我完成的一些项目和技术 Demo</p>
    <div class="project-grid">
      <el-card v-for="p in projects" :key="p.id" class="project-card" shadow="hover">
        <template v-if="p.iconUrl">
          <img :src="p.iconUrl" class="project-icon" />
        </template>
        <h3>{{ p.name }}</h3>
        <p>{{ p.description }}</p>
        <a v-if="p.isExternal" :href="p.url" target="_blank" rel="noopener">
          <el-button type="primary" size="small">查看项目</el-button>
        </a>
        <router-link v-else :to="p.url">
          <el-button type="primary" size="small">查看项目</el-button>
        </router-link>
      </el-card>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted } from 'vue'
import { userApi } from '@/api/user'

const projects = ref<any[]>([])

onMounted(async () => {
  const res = await userApi.projects()
  projects.value = res.data.data
})
</script>

<style scoped>
.projects-page { max-width: 1000px; margin: 0 auto; }
.subtitle { color: #666; margin-bottom: 32px; }
.project-grid { display: grid; grid-template-columns: repeat(auto-fill, minmax(280px, 1fr)); gap: 20px; }
.project-card h3 { margin: 12px 0 8px; }
.project-card p { color: #666; font-size: 14px; margin-bottom: 12px; }
.project-icon { width: 100%; height: 160px; object-fit: cover; border-radius: 4px; }
</style>
