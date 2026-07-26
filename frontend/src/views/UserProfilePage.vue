<template>
  <div class="profile-page" v-if="profile">
    <!-- Cover Banner -->
    <div class="cover-banner">
      <div class="cover-inner">
        <div class="avatar-section" @click="isOwnProfile && triggerUpload()">
          <div class="avatar-wrapper">
            <UserAvatar :username="profile.username" :src="profile.avatarUrl" :size="96" />
            <div v-if="isOwnProfile" class="avatar-overlay">
              <svg width="20" height="20" viewBox="0 0 20 20"><path d="M4 16l4-4H6a6 6 0 016-6 1 1 0 012 0 8 8 0 01-8 8v2l-4-4zm12-12l-4 4h2a6 6 0 01-6 6 1 1 0 01-2 0 8 8 0 018-8V4l4 4z" fill="currentColor"/></svg>
            </div>
          </div>
        </div>
        <h1>{{ profile.username }}</h1>
        <p class="bio-line">{{ profile.bio || '这个人很懒，什么都没写...' }}</p>
        <div class="stats-row">
          <div class="stat-item">
            <span class="stat-num">{{ profile.postCount }}</span>
            <span class="stat-label">文章</span>
          </div>
          <div class="stat-divider"></div>
          <div class="stat-item">
            <span class="stat-num">{{ totalViews }}</span>
            <span class="stat-label">阅读</span>
          </div>
          <div class="stat-divider"></div>
          <div class="stat-item">
            <span class="stat-num">{{ formatDate(profile.createdAt) }}</span>
            <span class="stat-label">加入</span>
          </div>
        </div>
        <button v-if="!isOwnProfile" class="btn-secondary-on-dark" style="margin-top:var(--space-lg);height:36px;padding:0 20px;font-size:14px;" @click="goToChat">发送私信</button>
      </div>
    </div>

    <!-- Content: 2-col layout -->
    <div class="profile-content container">
      <!-- Left: Articles -->
      <div class="content-main">
        <h3 class="section-title">TA 的文章</h3>
        <div class="article-list">
          <BlogCard v-for="post in posts" :key="post.id" :post="post" />
        </div>
        <div v-if="posts.length === 0" class="card empty-state" style="text-align:center;padding:var(--space-xxl);">
          <p class="text-muted">还没有发布文章</p>
        </div>
        <Pagination :current="page" :total="total" :page-size="size" @change="loadPosts"
                    style="margin-top:var(--space-xl);justify-content:center;" />
      </div>

      <!-- Right: Sidebar -->
      <aside class="content-side">
        <!-- Info Card -->
        <div class="card sidebar-card">
          <h4 class="sidebar-title">个人简介</h4>
          <p class="text-muted" style="font-size:13px;line-height:1.6;">
            {{ profile.bio || '这个人很懒，什么都没写...' }}
          </p>
          <div class="info-items">
            <div class="info-item">
              <svg width="16" height="16" viewBox="0 0 16 16"><rect x="2" y="4" width="12" height="10" rx="1" stroke="currentColor" stroke-width="1.3" fill="none"/><path d="M2 6l6 4 6-4" stroke="currentColor" stroke-width="1.3" fill="none"/></svg>
              <span>{{ profile.email }}</span>
            </div>
            <div class="info-item">
              <svg width="16" height="16" viewBox="0 0 16 16"><circle cx="8" cy="8" r="6" stroke="currentColor" stroke-width="1.3" fill="none"/><path d="M8 5v3l2 2" stroke="currentColor" stroke-width="1.3" fill="none"/></svg>
              <span>{{ formatDate(profile.createdAt) }} 加入</span>
            </div>
          </div>
        </div>

        <!-- Stats Card -->
        <div class="card sidebar-card">
          <h4 class="sidebar-title">数据统计</h4>
          <div class="sidebar-stats">
            <div class="sstat">
              <span class="sstat-num">{{ profile.postCount }}</span>
              <span class="sstat-label">原创文章</span>
            </div>
            <div class="sstat">
              <span class="sstat-num">{{ totalViews }}</span>
              <span class="sstat-label">总阅读量</span>
            </div>
            <div class="sstat">
              <span class="sstat-num">{{ totalComments }}</span>
              <span class="sstat-label">总评论</span>
            </div>
          </div>
        </div>
      </aside>
    </div>

    <input ref="fileInput" type="file" accept="image/*" style="display:none" @change="onFileChange" />
    <AvatarCropDialog v-model="cropVisible" :file="selectedFile" @cropped="handleCropped" />
  </div>
</template>

<script setup lang="ts">
import { ref, computed, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { userApi } from '@/api/user'
import { blogApi } from '@/api/blog'
import { useAuthStore } from '@/stores/auth'
import BlogCard from '@/components/BlogCard.vue'
import UserAvatar from '@/components/UserAvatar.vue'
import AvatarCropDialog from '@/components/AvatarCropDialog.vue'
import Pagination from '@/components/Pagination.vue'

const route = useRoute()
const auth = useAuthStore()
const profile = ref<any>(null)
const posts = ref<any[]>([])
const page = ref(1)
const size = 10
const total = ref(0)
const totalViews = ref(0)
const totalComments = ref(0)
const isOwnProfile = computed(() => profile.value && auth.user && profile.value.id === auth.user.id)
const fileInput = ref<HTMLInputElement>()
const selectedFile = ref<File | null>(null)
const cropVisible = ref(false)
const router = useRouter()
function goToChat() {
  if (!profile.value) return
  router.push(`/messages?to=${encodeURIComponent(profile.value.username)}&uid=${profile.value.id}`)
}

function triggerUpload() { fileInput.value?.click() }
function onFileChange(e: Event) {
  const input = e.target as HTMLInputElement; const file = input.files?.[0]
  if (!file) return
  selectedFile.value = file; cropVisible.value = true; input.value = ''
}
async function handleCropped(blob: Blob) {
  try {
    const res = await blogApi.uploadImage(new File([blob], 'avatar.jpg', { type: 'image/jpeg' }))
    const url = res.data.data.url
    await userApi.updateProfile({ avatarUrl: url })
    profile.value.avatarUrl = url
    if (auth.user) auth.setAuth(localStorage.getItem('accessToken')!, auth.user.id, auth.user.username, url)
  } catch { alert('上传失败') }
}

function calcStats(records: any[]) {
  let views = 0; let comments = 0
  for (const p of records) {
    views += p.viewCount || 0
    comments += p.commentCount || 0
  }
  totalViews.value = views
  totalComments.value = comments
}

async function loadProfile() {
  const res = await userApi.profile(Number(route.params.id))
  profile.value = res.data.data
}
async function loadPosts(p: number) {
  page.value = p
  const res = await blogApi.userPosts(Number(route.params.id), p, size)
  posts.value = res.data.data.records
  total.value = res.data.data.total
  calcStats(posts.value)
}
function formatDate(d: string) { return new Date(d).toLocaleDateString('zh-CN') }
onMounted(async () => { await loadProfile(); await loadPosts(1) })
</script>

<style scoped>
.profile-page { }

/* ===== COVER BANNER ===== */
.cover-banner {
  background: linear-gradient(135deg, var(--ink) 0%, #2d3340 40%, #1d1f25 100%);
  padding: var(--space-section) 0 var(--space-xxl);
  position: relative; overflow: hidden;
}
.cover-banner::before {
  content: ''; position: absolute; inset: 0;
  background: radial-gradient(ellipse at 20% 50%, rgba(170,45,0,0.12) 0%, transparent 60%),
              radial-gradient(ellipse at 80% 30%, rgba(27,97,201,0.08) 0%, transparent 50%);
  pointer-events: none;
}
.cover-inner {
  display: flex; flex-direction: column; align-items: center; text-align: center;
  position: relative; z-index: 1;
}
.avatar-section { margin-bottom: var(--space-lg); cursor: pointer; }
.avatar-wrapper { position: relative; border-radius: var(--radius-full); display: inline-flex; }
.avatar-wrapper:hover .avatar-overlay { opacity: 1; }
.avatar-overlay {
  position: absolute; inset: 0; border-radius: var(--radius-full);
  background: rgba(0,0,0,0.45); display: flex; align-items: center; justify-content: center;
  opacity: 0; transition: opacity 0.2s; color: #fff; pointer-events: none;
}
.cover-inner h1 { color: #fff; font-size: 28px; font-weight: var(--weight-display); margin-bottom: 8px; }
.bio-line { color: rgba(255,255,255,0.65); font-size: var(--text-body); max-width: 400px; line-height: 1.5; margin-bottom: var(--space-xl); }

/* ===== STATS ROW ===== */
.stats-row { display: flex; align-items: center; gap: var(--space-xl); }
.stat-item { display: flex; flex-direction: column; align-items: center; gap: 2px; }
.stat-num { color: #fff; font-size: 20px; font-weight: var(--weight-display); }
.stat-label { color: rgba(255,255,255,0.5); font-size: 12px; letter-spacing: 0.04em; }
.stat-divider { width: 1px; height: 28px; background: rgba(255,255,255,0.15); }

/* ===== CONTENT LAYOUT ===== */
.profile-content { display: flex; gap: var(--space-xl); padding: var(--space-xl) 0 var(--space-section); }
.content-main { flex: 1; min-width: 0; }
.content-side { width: 280px; flex-shrink: 0; }
.section-title { margin-bottom: var(--space-lg); }

.article-list { display: flex; flex-direction: column; gap: var(--space-md); }
.empty-state { }

/* ===== SIDEBAR ===== */
.sidebar-card { margin-bottom: var(--space-md); }
.sidebar-title { font-size: var(--text-label); margin-bottom: var(--space-md); padding-bottom: var(--space-sm); border-bottom: 1px solid var(--hairline); }
.info-items { margin-top: var(--space-md); display: flex; flex-direction: column; gap: var(--space-sm); }
.info-item { display: flex; align-items: center; gap: 8px; font-size: 13px; color: var(--body); }
.info-item svg { color: var(--muted); flex-shrink: 0; }
.sidebar-stats { display: grid; grid-template-columns: repeat(3, 1fr); gap: var(--space-sm); text-align: center; }
.sstat { }
.sstat-num { display: block; font-size: 20px; font-weight: var(--weight-display); color: var(--ink); }
.sstat-label { display: block; font-size: 11px; color: var(--muted); margin-top: 2px; }

@media (max-width: 768px) {
  .profile-content { flex-direction: column; }
  .content-side { width: 100%; }
  .cover-banner { padding: var(--space-xxl) 0; }
  .cover-inner h1 { font-size: 22px; }
  .stats-row { gap: var(--space-lg); }
  .stat-num { font-size: 16px; }
}
</style>
