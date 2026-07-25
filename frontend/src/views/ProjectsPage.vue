<template>
  <div class="projects-page section">
    <div class="container">
      <h2>往期项目</h2>
      <p class="subtitle" style="margin-bottom:var(--space-xl)">以下是我完成的一些项目和技术 Demo</p>
      <div class="project-grid">
        <a v-for="p in projects" :key="p.id" :href="p.isExternal ? p.url : undefined"
           :target="p.isExternal ? '_blank' : undefined"
           class="card project-card"
           @click.prevent="!p.isExternal && goToProject(p.url)">
          <template v-if="p.iconUrl">
            <img :src="p.iconUrl" class="project-img" />
          </template>
          <h4>{{ p.name }}</h4>
          <p class="text-muted" style="font-size:13px;">{{ p.description }}</p>
          <span class="btn-text" style="margin-top:var(--space-sm);display:inline-block;">查看项目 →</span>
        </a>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted } from 'vue'
import { userApi } from '@/api/user'
const projects = ref<any[]>([])
function goToProject(url: string) { window.location.href = url }
onMounted(async () => {
  const res = await userApi.projects()
  projects.value = res.data.data
})
</script>

<style scoped>
.projects-page { padding: var(--space-section) 0; }
.project-grid { display: grid; grid-template-columns: repeat(auto-fill, minmax(300px, 1fr)); gap: var(--space-lg); }
.project-card { text-decoration: none; color: inherit; cursor: pointer; transition: border-color 0.15s; display: block; }
.project-card:hover { border-color: var(--border-strong); }
.project-card h4 { margin: var(--space-sm) 0 4px; }
.project-img { width: 100%; height: 180px; object-fit: cover; border-radius: var(--radius-sm); margin-bottom: var(--space-sm); }
</style>
