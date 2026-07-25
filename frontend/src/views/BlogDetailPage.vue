<template>
  <div class="detail-page" v-if="post">
    <article>
      <header class="post-header">
        <h1>{{ post.title }}</h1>
        <div class="post-meta">
          <span @click="$router.push(`/user/${post.authorId}`)" class="author-link">
            <UserAvatar :username="authorName" :src="authorAvatar" :size="36" />
            <div class="author-text">
              <span class="author-name">{{ authorName }}</span>
              <span class="meta-info">{{ formatDate(post.createdAt) }} · {{ readingTime }} 分钟阅读 · {{ views }} 次浏览</span>
            </div>
          </span>
        </div>
      </header>
      <div class="post-content" v-html="post.content"></div>

      <!-- Author Card -->
      <div class="author-card card card-cream" style="margin-top:var(--space-xxl);">
        <div class="author-card-inner">
          <UserAvatar :username="authorName" :src="authorAvatar" :size="56" />
          <div>
            <h4>{{ authorName }}</h4>
            <p class="text-muted" style="font-size:13px;margin-top:4px;">{{ authorBio || '这个人很懒，什么都没写...' }}</p>
          </div>
          <router-link :to="`/user/${post.authorId}`" class="btn-text" style="margin-left:auto;white-space:nowrap;">查看主页 →</router-link>
        </div>
      </div>

      <!-- Share Bar -->
      <div class="share-bar">
        <button class="btn-secondary" style="height:36px;padding:0 16px;font-size:13px;" @click="copyLink">复制链接</button>
        <router-link to="/" class="btn-text" style="font-size:13px;">← 返回首页</router-link>
      </div>
    </article>

    <hr class="divider" />
    <CommentSection :postId="post.id" />
  </div>
  <div v-else class="loading"><div class="card" style="padding:var(--space-xxl);text-align:center;color:var(--muted);">加载中...</div></div>
</template>

<script setup lang="ts">
import { ref, computed, onMounted } from 'vue'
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
}

const views = computed(() => post.value?.viewCount || 0)
const readingTime = computed(() => {
  const text = post.value?.content?.replace(/<[^>]+>/g, '') || ''
  return Math.max(1, Math.ceil(text.length / 500))
})

function formatDate(d: string) { return new Date(d).toLocaleDateString('zh-CN') }
function copyLink() {
  navigator.clipboard.writeText(window.location.href)
  alert('链接已复制')
}

onMounted(load)
</script>

<style scoped>
.detail-page { max-width: 720px; margin: 0 auto; padding: var(--space-section) 0; }
.post-header { margin-bottom: var(--space-xxl); }
.post-header h1 { font-size: var(--text-display-md); margin-bottom: var(--space-lg); }
.post-meta { display: flex; align-items: flex-start; }
.author-link { display: flex; align-items: center; gap: 12px; cursor: pointer; color: var(--body); }
.author-text { display: flex; flex-direction: column; }
.author-name { font-weight: var(--weight-title); font-size: var(--text-label); color: var(--ink); }
.meta-info { font-size: 13px; color: var(--muted); margin-top: 2px; }
.author-card { margin-top: var(--space-xxl); }
.author-card-inner { display: flex; align-items: center; gap: var(--space-md); }
.share-bar { display: flex; align-items: center; justify-content: space-between; margin-top: var(--space-xl); padding-top: var(--space-lg); border-top: 1px solid var(--hairline); }

.post-content { font-size: var(--text-body); line-height: var(--lh-body); color: var(--body); }
.post-content :deep(h1), .post-content :deep(h2), .post-content :deep(h3) {
  margin-top: var(--space-xxl); margin-bottom: var(--space-md); color: var(--ink);
}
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

.divider { border: none; border-top: 1px solid var(--hairline); margin: var(--space-xxl) 0; }
.loading { max-width: 720px; margin: 0 auto; padding: var(--space-section) 0; }
</style>
