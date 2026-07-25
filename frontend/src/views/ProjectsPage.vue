<template>
  <div class="projects-page section">
    <!-- SVG filters for noise/grain texture -->
    <svg style="display:none">
      <filter id="noise">
        <feTurbulence type="fractalNoise" baseFrequency="0.65" numOctaves="3" stitchTiles="stitch"/>
        <feColorMatrix type="saturate" values="0"/>
        <feBlend in="SourceGraphic" mode="multiply" result="noise"/>
      </filter>
      <filter id="grain">
        <feTurbulence type="fractalNoise" baseFrequency="0.8" numOctaves="4" stitchTiles="stitch"/>
        <feColorMatrix type="saturate" values="0"/>
      </filter>
    </svg>

    <div class="container">
      <h2>往期项目</h2>
      <p class="subtitle" style="margin-bottom:var(--space-xl)">以下是我完成的一些项目和技术 Demo</p>
      <div class="project-grid">
        <a v-for="p in projects" :key="p.id"
           :href="p.isExternal ? p.url : undefined"
           :target="p.isExternal ? '_blank' : undefined"
           class="project-card"
           :class="cardClass(p.name)"
           @click.prevent="!p.isExternal && goToProject(p.url)">
          <!-- Background image layer -->
          <div class="card-bg" :style="{ backgroundImage: bgImage(p.name) }"></div>
          <!-- White hover overlay -->
          <div class="card-hover-overlay"></div>
          <!-- Grain texture overlay -->
          <div class="card-grain"></div>
          <!-- Geometric pattern -->
          <div class="card-geo"></div>
          <!-- Diagonal light beam -->
          <div class="card-light"></div>
          <!-- Edge glow -->
          <div class="card-glow"></div>
          <!-- Content -->
          <div class="project-card-content">
            <span class="card-tag">{{ tagFor(p.name) }}</span>
            <h4>{{ p.name }}</h4>
            <p class="project-desc">{{ p.description }}</p>
            <span class="project-link">
              查看项目
              <svg width="14" height="14" viewBox="0 0 14 14" style="margin-left:4px;vertical-align:middle;">
                <path d="M1 7h12M8 2l5 5-5 5" stroke="currentColor" stroke-width="1.5" fill="none" stroke-linecap="round" stroke-linejoin="round"/>
              </svg>
            </span>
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

const tags: Record<string, string> = {
  '图片分享': '全栈 · 社区',
  '视频': 'Vue3 · 流媒体',
  '物流': 'Spring Boot · 追踪',
}

function bgImage(name: string): string {
  for (const [key, val] of Object.entries(images)) {
    if (name.includes(key)) return `url(${val})`
  }
  return ''
}

function cardClass(name: string): string {
  if (name.includes('图片分享')) return 'theme-coral'
  if (name.includes('视频')) return 'theme-blue'
  if (name.includes('物流')) return 'theme-forest'
  return 'theme-default'
}

function tagFor(name: string): string {
  for (const [key, val] of Object.entries(tags)) {
    if (name.includes(key)) return val
  }
  return '项目'
}

function goToProject(url: string) { window.location.href = url }

onMounted(async () => {
  const res = await userApi.projects()
  projects.value = res.data.data
})
</script>

<style scoped>
.projects-page { padding: var(--space-section) 0; }
.project-grid { display: grid; grid-template-columns: repeat(auto-fill, minmax(340px, 1fr)); gap: var(--space-xl); }

/* ===== CARD BASE ===== */
.project-card {
  position: relative; border-radius: var(--radius-lg); overflow: hidden;
  min-height: 260px; display: flex; align-items: flex-end;
  text-decoration: none; color: #fff; cursor: pointer;
  transition: transform 0.4s cubic-bezier(0.25, 0.46, 0.45, 0.94),
              box-shadow 0.4s ease;
  box-shadow: 0 4px 20px rgba(0,0,0,0.12), 0 1px 3px rgba(0,0,0,0.08);
  isolation: isolate;
}

/* ===== BACKGROUND IMAGE ===== */
.card-bg {
  position: absolute; inset: 0; z-index: 0;
  background-size: cover; background-position: center;
  transition: transform 0.6s cubic-bezier(0.25, 0.46, 0.45, 0.94);
}
.project-card:hover .card-bg {
  transform: scale(1.06);
}

/* ===== HOVER WHITE OVERLAY ===== */
.card-hover-overlay {
  position: absolute; inset: 0; z-index: 6; pointer-events: none;
  background: rgba(255,255,255,0);
  transition: background 0.35s ease;
}
.project-card:hover .card-hover-overlay {
  background: rgba(255,255,255,0.8);
}

/* ===== NOISE / GRAIN ===== */
.card-grain {
  position: absolute; inset: -50%; z-index: 1; pointer-events: none;
  opacity: 0.04;
  background-image: url("data:image/svg+xml,%3Csvg viewBox='0 0 256 256' xmlns='http://www.w3.org/2000/svg'%3E%3Cfilter id='n'%3E%3CfeTurbulence type='fractalNoise' baseFrequency='0.75' numOctaves='4' stitchTiles='stitch'/%3E%3C/filter%3E%3Crect width='100%25' height='100%25' filter='url(%23n)' opacity='1'/%3E%3C/svg%3E");
  background-size: 256px 256px;
  animation: grain 8s steps(10) infinite;
}
@keyframes grain {
  0%, 100% { transform: translate(0, 0); }
  10% { transform: translate(-5%, -5%); }
  20% { transform: translate(-10%, 5%); }
  30% { transform: translate(5%, -10%); }
  40% { transform: translate(-5%, 15%); }
  50% { transform: translate(-10%, 5%); }
  60% { transform: translate(15%, 0); }
  70% { transform: translate(0, 10%); }
  80% { transform: translate(-15%, 0); }
  90% { transform: translate(10%, 5%); }
}

/* ===== GEOMETRIC PATTERN ===== */
.card-geo {
  position: absolute; inset: 0; z-index: 2; pointer-events: none; opacity: 0.07;
  background:
    /* diagonal lines */
    repeating-linear-gradient(45deg, transparent, transparent 2px, rgba(255,255,255,0.5) 2px, rgba(255,255,255,0.5) 3px),
    /* subtle grid */
    linear-gradient(rgba(255,255,255,0.08) 1px, transparent 1px),
    linear-gradient(90deg, rgba(255,255,255,0.08) 1px, transparent 1px);
  background-size: 40px 40px, 60px 60px, 60px 60px;
  transition: opacity 0.3s ease;
}
.project-card:hover .card-geo { opacity: 0.12; }

/* ===== DIAGONAL LIGHT BEAM ===== */
.card-light {
  position: absolute; top: -50%; left: -50%; width: 200%; height: 200%; z-index: 3; pointer-events: none;
  background: radial-gradient(ellipse at 30% 20%, rgba(255,255,255,0.12) 0%, transparent 50%),
              radial-gradient(ellipse at 80% 80%, rgba(255,255,255,0.04) 0%, transparent 40%);
  transition: transform 0.6s cubic-bezier(0.25, 0.46, 0.45, 0.94);
}
.project-card:hover .card-light {
  transform: translate(5%, -5%);
}

/* ===== GRADIENT OVERLAY (bottom dark fade) ===== */
.project-card::after {
  content: ''; position: absolute; inset: 0; z-index: 4; pointer-events: none;
  background: linear-gradient(180deg,
    transparent 25%,
    rgba(0,0,0,0.15) 55%,
    rgba(0,0,0,0.65) 100%);
}

/* ===== EDGE GLOW ON HOVER ===== */
.card-glow {
  position: absolute; inset: 0; z-index: 5; pointer-events: none; border-radius: var(--radius-lg);
  box-shadow: inset 0 0 0 1px rgba(255,255,255,0);
  transition: box-shadow 0.4s ease;
}
.project-card:hover .card-glow {
  box-shadow: inset 0 0 0 1px rgba(255,255,255,0.15);
}

/* ===== HOVER LIFT ===== */
.project-card:hover {
  transform: translateY(-6px);
  box-shadow: 0 20px 48px rgba(0,0,0,0.18), 0 4px 12px rgba(0,0,0,0.1);
}

/* ===== CONTENT ===== */
.project-card-content {
  position: relative; z-index: 10; padding: var(--space-xxl) var(--space-xl) var(--space-xl);
  width: 100%;
}
.card-tag {
  display: inline-block; font-size: 11px; font-weight: 600; letter-spacing: 0.08em; text-transform: uppercase;
  padding: 4px 10px; border-radius: var(--radius-pill);
  background: rgba(255,255,255,0.15); backdrop-filter: blur(8px);
  margin-bottom: var(--space-sm); color: rgba(255,255,255,0.9);
  transition: background 0.35s ease, color 0.35s ease;
}
.project-card h4 {
  font-size: var(--text-title-lg); font-weight: var(--weight-display);
  margin-bottom: 4px; letter-spacing: -0.01em; line-height: 1.2;
  transition: color 0.35s ease;
}
.project-desc {
  font-size: 13px; opacity: 0.8; line-height: 1.5; margin-bottom: var(--space-md);
  display: -webkit-box; -webkit-line-clamp: 2; -webkit-box-orient: vertical; overflow: hidden;
  max-width: 320px; transition: opacity 0.35s ease, color 0.35s ease;
}
.project-link {
  font-size: 13px; font-weight: 600; opacity: 0; transform: translateY(8px);
  transition: opacity 0.35s ease, transform 0.35s ease, color 0.35s ease;
  display: inline-flex; align-items: center;
}
.project-card:hover .project-link {
  opacity: 1; transform: translateY(0);
}

/* Text darkens on hover (over white overlay) */
.project-card:hover h4 { color: var(--ink); }
.project-card:hover .project-desc { color: var(--body); opacity: 1; }
.project-card:hover .project-link { color: var(--ink); }
.project-card:hover .card-tag { background: rgba(0,0,0,0.06); color: var(--ink); }

/* ===== THEME ACCENTS ===== */
.theme-coral .card-glow { background: radial-gradient(ellipse at 0% 100%, rgba(170,45,0,0.25) 0%, transparent 60%); }
.theme-blue .card-glow { background: radial-gradient(ellipse at 100% 100%, rgba(15,52,96,0.3) 0%, transparent 60%); }
.theme-forest .card-glow { background: radial-gradient(ellipse at 50% 100%, rgba(10,46,14,0.3) 0%, transparent 60%); }
.theme-default .card-glow { background: radial-gradient(ellipse at 0% 100%, rgba(24,29,38,0.25) 0%, transparent 60%); }

@media (max-width: 768px) {
  .project-grid { grid-template-columns: 1fr; }
  .project-card { min-height: 220px; }
}
</style>
