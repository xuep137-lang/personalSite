<template>
  <el-card class="blog-card" shadow="hover" @click="$router.push(`/blog/${post.id}`)">
    <template v-if="post.coverUrl">
      <img :src="post.coverUrl" class="cover" />
    </template>
    <div class="card-body">
      <h3>{{ post.title }}</h3>
      <p class="summary">{{ post.summary }}</p>
      <div class="meta">
        <span @click.stop="$router.push(`/user/${post.authorId}`)" class="author">
          <UserAvatar :username="post.authorName" :src="post.authorAvatar" :size="20" />
          {{ post.authorName }}
        </span>
        <span class="stats">{{ post.viewCount }} 阅读 · {{ post.commentCount }} 评论</span>
        <span class="date">{{ formatDate(post.createdAt) }}</span>
      </div>
    </div>
  </el-card>
</template>

<script setup lang="ts">
import UserAvatar from '@/components/UserAvatar.vue'
defineProps<{ post: any }>()
function formatDate(d: string) {
  return new Date(d).toLocaleDateString('zh-CN')
}
</script>

<style scoped>
.blog-card { cursor: pointer; margin-bottom: 16px; }
.cover { width: 100%; height: 200px; object-fit: cover; border-radius: 4px; }
.card-body { padding: 12px 4px 0; }
.summary { color: #666; font-size: 14px; margin: 8px 0; display: -webkit-box;
  -webkit-line-clamp: 2; -webkit-box-orient: vertical; overflow: hidden; }
.meta { display: flex; align-items: center; gap: 16px; font-size: 13px; color: #999; margin-top: 12px; }
.author { display: flex; align-items: center; gap: 6px; cursor: pointer; color: #333; }
.stats { flex: 1; }
</style>
