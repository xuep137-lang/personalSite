<template>
  <div class="projects-page section">
    <div class="container">
      <h2>往期项目</h2>
      <p class="subtitle" style="margin-bottom:var(--space-xl)">以下是我完成的一些项目和技术 Demo</p>
      <div class="project-grid">
        <a v-for="p in projects" :key="p.id"
           :href="p.isExternal ? p.url : undefined"
           :target="p.isExternal ? '_blank' : undefined"
           class="project-card"
           :style="{ backgroundImage: bgImage(p.name) }"
           @click.prevent="!p.isExternal && goToProject(p.url)">
          <div class="project-card-content">
            <h4>{{ p.name }}</h4>
            <p class="project-desc">{{ p.description }}</p>
            <span class="project-link">查看项目 →</span>
          </div>
        </a>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted } from 'vue'
import { userApi } from '@/api/user'
import pinterestBg from '@/assets/pinterest.png'
import bilibiliBg from '@/assets/bilibili.png'
import logisticsBg from '@/assets/logistics.png'

const projects = ref<any[]>([])

const images: Record<string, string> = {
  '图片分享': pinterestBg,
  '视频': bilibiliBg,
  '物流': logisticsBg,
}

function bgImage(name: string): string {
  for (const [key, val] of Object.entries(images)) {
    if (name.includes(key)) return `linear-gradient(180deg, rgba(0,0,0,0.1) 0%, rgba(0,0,0,0.55) 100%), url(${val})`
  }
  return 'linear-gradient(135deg, var(--ink) 0%, #2d3340 50%, #3d4454 100%)'
}

function goToProject(url: string) { window.location.href = url }

onMounted(async () => {
  const res = await userApi.projects()
  projects.value = res.data.data
})
</script>

<style scoped>
.projects-page { padding: var(--space-section) 0; }
.project-grid { display: grid; grid-template-columns: repeat(auto-fill, minmax(320px, 1fr)); gap: var(--space-lg); }

.project-card {
  position: relative; border-radius: var(--radius-lg); overflow: hidden;
  min-height: 240px; display: flex; align-items: flex-end;
  text-decoration: none; color: var(--on-dark); cursor: pointer;
  background-size: cover; background-position: center;
  transition: transform 0.3s ease, box-shadow 0.3s ease;
  box-shadow: 0 2px 8px rgba(0,0,0,0.1);
}
.project-card::after {
  content: ''; position: absolute; inset: 0;
  background: linear-gradient(180deg, transparent 40%, rgba(0,0,0,0.3) 100%);
  transition: opacity 0.3s ease; pointer-events: none;
}
.project-card::before {
  content: ''; position: absolute; inset: 0;
  background: linear-gradient(135deg, rgba(255,255,255,0.06) 0%, transparent 50%);
  pointer-events: none; z-index: 1;
}
.project-card:hover {
  transform: translateY(-4px);
  box-shadow: 0 12px 32px rgba(0,0,0,0.15);
}
.project-card-content {
  position: relative; z-index: 1; padding: var(--space-xl);
  width: 100%;
}
.project-card h4 { font-size: var(--text-title-sm); font-weight: var(--weight-title); margin-bottom: 4px; color: #fff; }
.project-desc { font-size: 13px; opacity: 0.85; line-height: 1.5; margin-bottom: var(--space-sm); display: -webkit-box; -webkit-line-clamp: 2; -webkit-box-orient: vertical; overflow: hidden; }
.project-link { font-size: 13px; font-weight: var(--weight-title); opacity: 0.7; transition: opacity 0.2s; }
.project-card:hover .project-link { opacity: 1; }

@media (max-width: 768px) {
  .project-grid { grid-template-columns: 1fr; }
}
</style>
