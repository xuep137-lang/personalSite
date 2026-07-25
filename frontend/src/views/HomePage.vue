<template>
  <div class="home">
    <!-- Hero -->
    <section class="hero-band section">
      <div class="container text-center">
        <h1>记录技术，分享想法</h1>
        <p class="subtitle" style="margin-top:var(--space-lg);max-width:560px;margin-inline:auto;">
          一个安静的写作空间。没有广告，没有算法，只有文字和代码。
        </p>
        <div class="hero-actions" style="margin-top:var(--space-xl);display:flex;gap:var(--space-sm);justify-content:center;">
          <router-link to="/editor" class="btn-primary" v-if="auth.isLoggedIn">开始写作</router-link>
          <router-link to="/register" class="btn-primary" v-else>立即注册</router-link>
          <router-link to="/projects" class="btn-secondary">浏览项目</router-link>
        </div>
      </div>
    </section>

    <!-- Signature Card: Projects -->
    <section class="section" style="padding-top:0">
      <div class="container">
        <div class="card-coral">
          <h3>往期项目</h3>
          <p style="margin-top:var(--space-md);max-width:480px;opacity:0.9;">
            从仿B站视频管理系统到快递平台，每一个项目都是一次完整的全栈实践。
          </p>
          <router-link to="/projects" class="btn-secondary-on-dark" style="margin-top:var(--space-lg);display:inline-flex;">
            查看全部项目
          </router-link>
        </div>
      </div>
    </section>

    <!-- Latest Articles -->
    <section class="section" style="padding-top:0">
      <div class="container">
        <h3 style="margin-bottom:var(--space-xl);">最新文章</h3>
        <div class="article-list">
          <BlogCard v-for="post in posts" :key="post.id" :post="post" />
        </div>
        <div class="pagination">
          <el-pagination :current-page="page" :page-size="size" :total="total"
                         layout="prev, pager, next" @current-change="loadPosts" />
        </div>
      </div>
    </section>

    <!-- Forest Card: About -->
    <section class="section" style="padding-top:0">
      <div class="container">
        <div class="card-forest">
          <h3>关于本站</h3>
          <p style="margin-top:var(--space-md);max-width:480px;opacity:0.9;">
            个人博客，记录技术和想法。欢迎交流。
          </p>
        </div>
      </div>
    </section>

    <!-- Cream: Friend Links -->
    <section class="section" style="padding-top:0">
      <div class="container">
        <div class="card-cream">
          <h3>友情链接</h3>
          <a href="https://www.408os.cn/guide/" target="_blank" rel="noopener" class="btn-text" style="margin-top:var(--space-md);display:inline-block;">408真题系统 →</a>
        </div>
      </div>
    </section>
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted } from 'vue'
import { blogApi } from '@/api/blog'
import { useAuthStore } from '@/stores/auth'
import BlogCard from '@/components/BlogCard.vue'

const auth = useAuthStore()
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
.home { }
.hero-band { padding: var(--space-section) 0; }
.hero-band h1 { font-size: var(--text-display-lg); font-weight: var(--weight-display); line-height: var(--lh-display); }
.article-list { display: flex; flex-direction: column; gap: var(--space-md); }
.pagination { display: flex; justify-content: center; margin-top: var(--space-xl); }
@media (max-width: 768px) {
  .hero-band h1 { font-size: 28px; }
}
</style>
