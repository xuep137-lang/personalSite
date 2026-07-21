<template>
  <div class="detail-page" v-if="post">
    <header class="post-header">
      <h1>{{ post.title }}</h1>
      <div class="post-meta">
        <span @click="$router.push(`/user/${post.authorId}`)" class="author-link">
          <UserAvatar :username="authorName" :src="authorAvatar" :size="36" />
          <span>{{ authorName }}</span>
        </span>
        <span>{{ formatDate(post.createdAt) }} 发布</span>
        <span>{{ views }} 阅读</span>
      </div>
    </header>

    <article class="post-content" v-html="post.content"></article>

    <el-divider />
    <CommentSection :postId="post.id" />
  </div>
  <div v-else class="loading"><el-skeleton :rows="10" animated /></div>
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

function formatDate(d: string) {
  return new Date(d).toLocaleDateString('zh-CN')
}

onMounted(load)
</script>

<style scoped>
.detail-page { max-width: 800px; margin: 0 auto; }
.post-header { margin-bottom: 32px; }
.post-header h1 { font-size: 32px; margin-bottom: 16px; }
.post-meta { display: flex; align-items: center; gap: 16px; color: #999; font-size: 14px; }
.author-link { display: flex; align-items: center; gap: 8px; cursor: pointer; color: #333; }
.post-content { font-size: 16px; line-height: 1.8; }
.post-content :deep(img) { max-width: 100%; border-radius: 8px; }
.post-content :deep(pre) { background: #f5f5f5; padding: 16px; border-radius: 8px; overflow-x: auto; }
.post-content :deep(blockquote) { border-left: 4px solid #3b82f6; padding-left: 16px; color: #666; margin: 16px 0; }
.loading { max-width: 800px; margin: 0 auto; }
</style>
