<template>
  <div class="detail-layout" v-if="post">
    <!-- Center: Article -->
    <article class="detail-main">
      <header class="post-header">
        <h1>{{ post.title }}</h1>
        <div class="post-meta">
          <span @click="$router.push(`/user/${post.authorId}`)" class="author-link">
            <UserAvatar :username="authorName" :src="authorAvatar" :size="32" />
            <span class="author-name">{{ authorName }}</span>
          </span>
          <span class="meta-divider">·</span>
          <span>{{ formatDate(post.createdAt) }}</span>
          <span class="meta-divider">·</span>
          <span>{{ readingTime }} 分钟阅读</span>
          <span class="meta-divider">·</span>
          <span>{{ views }} 次浏览</span>
        </div>
      </header>

      <div ref="contentRef" class="post-content" v-html="post.content"></div>

      <div class="share-bar">
        <button class="btn-secondary" style="height:36px;padding:0 16px;font-size:13px;" @click="copyLink">复制链接</button>
        <router-link to="/" class="btn-text" style="font-size:13px;">← 返回首页</router-link>
      </div>
    </article>

    <!-- Right Sidebar -->
    <aside class="detail-side">
      <!-- Author Card -->
      <div class="side-author card card-cream">
        <div class="side-author-inner" @click="$router.push(`/user/${post.authorId}`)" style="cursor:pointer;">
          <UserAvatar :username="authorName" :src="authorAvatar" :size="48" />
          <div>
            <span class="side-author-name">{{ authorName }}</span>
            <span class="side-author-bio">{{ authorBio || '这个人很懒，什么都没写...' }}</span>
          </div>
        </div>
      </div>

      <!-- TOC -->
      <div class="side-toc card" v-if="tocItems.length > 0">
        <h4 class="toc-title">目录</h4>
        <nav class="toc-nav">
          <a v-for="item in tocItems" :key="item.id"
             :class="['toc-link', `toc-level-${item.level}`, { active: activeToc === item.id }]"
             @click.prevent="scrollTo(item.id)">
            {{ item.text }}
          </a>
        </nav>
      </div>
    </aside>

    <!-- Comments (full width, distinct background) -->
    <div class="detail-comments">
      <CommentSection :postId="post.id" :authorId="post.authorId" />
    </div>
  </div>
  <div v-else class="loading"><div class="card" style="padding:var(--space-xxl);text-align:center;color:var(--muted);">加载中...</div></div>
</template>

<script setup lang="ts">
import { ref, computed, onMounted, nextTick } from 'vue'
import { useRoute } from 'vue-router'
import { blogApi } from '@/api/blog'
import { userApi } from '@/api/user'
import CommentSection from '@/components/CommentSection.vue'
import UserAvatar from '@/components/UserAvatar.vue'

const route = useRoute()
const post = ref<any>(null)
const authorName = ref('')
const authorAvatar = ref('')
const authorBio = ref('')
const contentRef = ref<HTMLElement>()
const tocItems = ref<{ id: string; text: string; level: number }[]>([])
const activeToc = ref('')

async function load() {
  const id = Number(route.params.id)
  const res = await blogApi.detail(id)
  post.value = res.data.data
  try {
    const u = await userApi.profile(post.value.authorId)
    authorName.value = u.data.data.username
    authorAvatar.value = u.data.data.avatarUrl
    authorBio.value = u.data.data.bio || ''
  } catch {}
  await nextTick()
  buildToc()
}

function buildToc() {
  // v-html needs extra time to render into DOM
  setTimeout(() => {
    if (!contentRef.value) return
    const headings = contentRef.value.querySelectorAll('h1, h2, h3, h4')
    const items: { id: string; text: string; level: number }[] = []
    headings.forEach((h, i) => {
      const id = `heading-${i}`
      h.id = id
      items.push({ id, text: h.textContent || '', level: parseInt(h.tagName[1]) })
    })
    tocItems.value = items

    const observer = new IntersectionObserver((entries) => {
      for (const e of entries) {
        if (e.isIntersecting) { activeToc.value = e.target.id; break }
      }
    }, { rootMargin: '-80px 0px -60% 0px' })
    headings.forEach(h => observer.observe(h))
  }, 100)
}

function scrollTo(id: string) {
  const el = document.getElementById(id)
  if (el) el.scrollIntoView({ behavior: 'smooth', block: 'start' })
}

const views = computed(() => post.value?.viewCount || 0)
const readingTime = computed(() => {
  const text = post.value?.content?.replace(/<[^>]+>/g, '') || ''
  return Math.max(1, Math.ceil(text.length / 500))
})

function formatDate(d: string) { return new Date(d).toLocaleDateString('zh-CN') }
function copyLink() { navigator.clipboard.writeText(window.location.href); alert('链接已复制') }

onMounted(load)
</script>

<style scoped>
.detail-layout {
  max-width: 1120px; margin: 0 auto; padding: var(--space-section) 0;
  display: grid; grid-template-columns: 1fr 280px;
  grid-template-rows: auto auto;
  gap: var(--space-xl);
}
.detail-main { grid-column: 1; grid-row: 1 / 3; min-width: 0; }
.detail-side { grid-column: 2; grid-row: 1; }
.detail-comments { grid-column: 1; grid-row: 2; }

.post-header { margin-bottom: var(--space-xxl); }
.post-header h1 { font-size: var(--text-display-md); margin-bottom: var(--space-lg); }
.post-meta { display: flex; align-items: center; gap: 8px; color: var(--muted); font-size: var(--text-body); flex-wrap: wrap; }
.meta-divider { color: var(--hairline); }
.author-link { display: flex; align-items: center; gap: 8px; cursor: pointer; color: var(--body); }
.author-name { font-weight: var(--weight-title); }
.share-bar { display: flex; align-items: center; justify-content: space-between; margin-top: var(--space-xl); padding-top: var(--space-lg); border-top: 1px solid var(--hairline); }

/* Post content */
.post-content { font-size: var(--text-body); line-height: var(--lh-body); color: var(--body); }
.post-content :deep(h1), .post-content :deep(h2), .post-content :deep(h3) { margin-top: var(--space-xxl); margin-bottom: var(--space-md); color: var(--ink); scroll-margin-top: 80px; }
.post-content :deep(h2) { font-size: 24px; }
.post-content :deep(h3) { font-size: 20px; }
.post-content :deep(p) { margin-bottom: var(--space-md); }
.post-content :deep(img) { max-width: 100%; border-radius: var(--radius-md); margin: var(--space-lg) 0; }
.post-content :deep(pre) { background: var(--surface-soft); padding: var(--space-lg); border-radius: var(--radius-md); overflow-x: auto; font-size: 13px; margin: var(--space-lg) 0; border: 1px solid var(--hairline); }
.post-content :deep(blockquote) { border-left: 3px solid var(--coral); padding-left: var(--space-lg); color: var(--muted); margin: var(--space-lg) 0; }
.post-content :deep(code) { font-size: 13px; background: var(--surface-soft); padding: 2px 6px; border-radius: 4px; }
.post-content :deep(table) { width: 100%; border-collapse: collapse; margin: var(--space-lg) 0; font-size: 14px; }
.post-content :deep(th), .post-content :deep(td) { border: 1px solid var(--hairline); padding: 8px 12px; text-align: left; }
.post-content :deep(th) { background: var(--surface-soft); font-weight: var(--weight-title); }
.post-content :deep(hr) { border: none; border-top: 1px solid var(--hairline); margin: var(--space-xl) 0; }
.post-content :deep(ul), .post-content :deep(ol) { margin: var(--space-md) 0; padding-left: 24px; }
.post-content :deep(li) { margin-bottom: 4px; }
.post-content :deep(a) { color: var(--link); }

/* Sidebar */
.detail-side { position: sticky; top: 88px; align-self: start; display: flex; flex-direction: column; gap: var(--space-md); }

.side-author { padding: var(--space-md); }
.side-author-inner { display: flex; align-items: center; gap: var(--space-sm); }
.side-author-name { font-weight: var(--weight-title); font-size: var(--text-label); color: var(--ink); display: block; }
.side-author-bio { font-size: 12px; color: var(--muted); display: block; margin-top: 2px; max-width: 160px; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }

.side-toc { padding: var(--space-md); background: var(--surface-soft); border: 1px solid var(--hairline); }
.toc-title { font-size: 13px; font-weight: 600; color: var(--muted); margin-bottom: var(--space-sm); letter-spacing: 0.04em; text-transform: uppercase; }
.toc-nav { display: flex; flex-direction: column; gap: 2px; }
.toc-link { font-size: 13px; color: var(--body); text-decoration: none; padding: 4px 8px; border-radius: var(--radius-sm); transition: all 0.15s; display: block; line-height: 1.4; }
.toc-link:hover { color: var(--ink); background: rgba(0,0,0,0.04); }
.toc-link.active { color: var(--coral); font-weight: 500; }
.toc-level-2 { padding-left: 8px; }
.toc-level-3 { padding-left: 20px; font-size: 12px; }
.toc-level-4 { padding-left: 32px; font-size: 12px; }

/* Comments section */
.detail-comments {
  background: var(--surface-soft); border-radius: var(--radius-md);
  padding: var(--space-xl); border: 1px solid var(--hairline);
}

.loading { max-width: 720px; margin: 0 auto; padding: var(--space-section) 0; }

@media (max-width: 1024px) {
  .detail-layout { grid-template-columns: 1fr; }
  .detail-main, .detail-side, .detail-comments { grid-column: 1; }
  .detail-side { position: static; }
  .detail-comments { grid-row: 3; }
}
</style>
