<template>
  <div class="detail-page" v-if="post">
    <article>
      <header class="post-header">
        <h1>{{ post.title }}</h1>
        <div class="post-meta">
          <span @click="$router.push(`/user/${post.authorId}`)" class="author-link">
            <UserAvatar :username="authorName" :src="authorAvatar" :size="36" />
            <span class="author-name">{{ authorName }}</span>
          </span>
          <span class="meta-divider">·</span>
          <span>{{ formatDate(post.createdAt) }}</span>
          <span class="meta-divider">·</span>
          <span>{{ views }} 阅读</span>
        </div>
      </header>
      <div class="post-content" v-html="post.content"></div>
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

async function load() {
  const id = Number(route.params.id)
  const res = await blogApi.detail(id)
  post.value = res.data.data
  try {
    const u = await userApi.profile(post.value.authorId)
    authorName.value = u.data.data.username
    authorAvatar.value = u.data.data.avatarUrl
  } catch {}
}
const views = computed(() => post.value?.viewCount || 0)
function formatDate(d: string) { return new Date(d).toLocaleDateString('zh-CN') }
onMounted(load)
</script>

<style scoped>
.detail-page { max-width: 720px; margin: 0 auto; padding: var(--space-section) 0; }
.post-header { margin-bottom: var(--space-xxl); }
.post-header h1 { font-size: var(--text-display-md); margin-bottom: var(--space-lg); }
.post-meta { display: flex; align-items: center; gap: 8px; color: var(--muted); font-size: var(--text-body); }
.meta-divider { color: var(--hairline); }
.author-link { display: flex; align-items: center; gap: 8px; cursor: pointer; color: var(--body); }
.author-name { font-weight: var(--weight-title); }
.post-content { font-size: var(--text-body); line-height: var(--lh-body); color: var(--body); }
.post-content :deep(h1), .post-content :deep(h2), .post-content :deep(h3) {
  margin-top: var(--space-xxl); margin-bottom: var(--space-md); color: var(--ink);
}
.post-content :deep(p) { margin-bottom: var(--space-md); }
.post-content :deep(img) { max-width: 100%; border-radius: var(--radius-md); margin: var(--space-lg) 0; }
.post-content :deep(pre) { background: var(--surface-soft); padding: var(--space-lg); border-radius: var(--radius-md); overflow-x: auto; font-size: 13px; margin: var(--space-lg) 0; }
.post-content :deep(blockquote) { border-left: 3px solid var(--coral); padding-left: var(--space-lg); color: var(--muted); margin: var(--space-lg) 0; }
.post-content :deep(code) { font-size: 13px; background: var(--surface-soft); padding: 2px 6px; border-radius: 4px; }
.divider { border: none; border-top: 1px solid var(--hairline); margin: var(--space-xxl) 0; }
.loading { max-width: 720px; margin: 0 auto; padding: var(--space-section) 0; }
</style>
