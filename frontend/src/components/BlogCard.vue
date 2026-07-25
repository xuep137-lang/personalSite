<template>
  <article class="blog-card" @click="$router.push(`/blog/${post.id}`)">
    <img v-if="post.coverUrl" :src="post.coverUrl" class="cover" />
    <div class="card-body">
      <h4 class="card-title">{{ post.title }}</h4>
      <p class="card-summary">{{ post.summary }}</p>
      <div class="card-meta">
        <span @click.stop="$router.push(`/user/${post.authorId}`)" class="meta-author">
          <UserAvatar :username="post.authorName" :src="post.authorAvatar" :size="20" />
          {{ post.authorName }}
        </span>
        <span class="meta-stats">{{ post.viewCount }} 阅读 · {{ post.commentCount }} 评论</span>
        <span class="meta-date">{{ formatDate(post.createdAt) }}</span>
      </div>
    </div>
  </article>
</template>

<script setup lang="ts">
import UserAvatar from '@/components/UserAvatar.vue'
defineProps<{ post: any }>()
function formatDate(d: string) { return new Date(d).toLocaleDateString('zh-CN') }
</script>

<style scoped>
.blog-card {
  border: 1px solid var(--hairline); border-radius: var(--radius-md);
  overflow: hidden; cursor: pointer; transition: border-color 0.15s;
  background: var(--canvas);
}
.blog-card:hover { border-color: var(--border-strong); }
.cover { width: 100%; height: 200px; object-fit: cover; }
.card-body { padding: var(--space-lg); }
.card-title { font-size: var(--text-title-sm); font-weight: var(--weight-title); margin-bottom: 8px; color: var(--ink); }
.card-summary { font-size: var(--text-body); color: var(--muted); line-height: var(--lh-body);
  display: -webkit-box; -webkit-line-clamp: 2; -webkit-box-orient: vertical; overflow: hidden; }
.card-meta { display: flex; align-items: center; gap: 16px; margin-top: var(--space-sm); font-size: 13px; color: var(--muted); }
.meta-author { display: flex; align-items: center; gap: 6px; cursor: pointer; color: var(--body); }
.meta-stats { flex: 1; }
</style>
