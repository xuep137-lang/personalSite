<template>
  <div class="home">
    <div class="content">
      <div class="post-list">
        <BlogCard v-for="post in posts" :key="post.id" :post="post" />
        <div class="pagination">
          <el-pagination :current-page="page" :page-size="size" :total="total"
                         layout="prev, pager, next" @current-change="loadPosts" />
        </div>
      </div>
      <aside class="sidebar">
        <el-card>
          <h3>关于本站</h3>
          <p>个人博客，记录技术和想法。欢迎交流。</p>
        </el-card>
        <el-card style="margin-top:16px">
          <h3>往期项目</h3>
          <p><router-link to="/projects">查看全部项目 →</router-link></p>
        </el-card>
      </aside>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted } from 'vue'
import { blogApi } from '@/api/blog'
import BlogCard from '@/components/BlogCard.vue'

const posts = ref<any[]>([])
const page = ref(1)
const size = 10
const total = ref(0)

async function loadPosts(p: number) {
  page.value = p
  const res = await blogApi.list(p, size)
  posts.value = res.data.data.records
  total.value = res.data.data.total
}

onMounted(() => loadPosts(1))
</script>

<style scoped>
.content { display: flex; gap: 24px; }
.post-list { flex: 1; min-width: 0; }
.sidebar { width: 300px; flex-shrink: 0; }
.sidebar h3 { margin-bottom: 8px; font-size: 16px; }
.sidebar p { color: #666; font-size: 13px; }
.pagination { display: flex; justify-content: center; margin-top: 24px; }
@media (max-width: 768px) {
  .content { flex-direction: column; }
  .sidebar { width: 100%; }
}
</style>
