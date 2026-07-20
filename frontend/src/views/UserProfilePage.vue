<template>
  <div class="profile-page" v-if="profile">
    <el-card>
      <div class="profile-header">
        <el-avatar :size="80" :src="profile.avatarUrl" />
        <div class="profile-info">
          <h2>{{ profile.username }}</h2>
          <p class="bio">{{ profile.bio || '这个人很懒，什么都没写...' }}</p>
          <p class="stats">共 {{ profile.postCount }} 篇文章 · {{ formatDate(profile.createdAt) }} 加入</p>
        </div>
      </div>
    </el-card>
    <h3 style="margin:24px 0 16px">TA 的文章</h3>
    <BlogCard v-for="post in posts" :key="post.id" :post="post" />
    <div class="pagination">
      <el-pagination :current-page="page" :page-size="size" :total="total"
                     layout="prev, pager, next" @current-change="loadPosts" />
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted } from 'vue'
import { useRoute } from 'vue-router'
import { userApi } from '@/api/user'
import { blogApi } from '@/api/blog'
import BlogCard from '@/components/BlogCard.vue'

const route = useRoute()
const profile = ref<any>(null)
const posts = ref<any[]>([])
const page = ref(1)
const size = 10
const total = ref(0)

async function loadProfile() {
  const id = Number(route.params.id)
  const res = await userApi.profile(id)
  profile.value = res.data.data
}

async function loadPosts(p: number) {
  page.value = p
  const id = Number(route.params.id)
  const res = await blogApi.userPosts(id, p, size)
  posts.value = res.data.data.records
  total.value = res.data.data.total
}

function formatDate(d: string) {
  return new Date(d).toLocaleDateString('zh-CN')
}

onMounted(async () => {
  await loadProfile()
  await loadPosts(1)
})
</script>

<style scoped>
.profile-page { max-width: 800px; margin: 0 auto; }
.profile-header { display: flex; gap: 24px; align-items: center; }
.profile-info h2 { margin-bottom: 8px; }
.bio { color: #666; margin-bottom: 8px; }
.stats { color: #999; font-size: 13px; }
.pagination { display: flex; justify-content: center; margin-top: 24px; }
</style>
