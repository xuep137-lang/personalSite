<template>
  <div class="profile-page" v-if="profile">
    <div class="card profile-card">
      <div class="profile-header">
        <div class="avatar-wrapper" @click="isOwnProfile && triggerUpload()">
          <UserAvatar :username="profile.username" :src="profile.avatarUrl" :size="80" />
          <div v-if="isOwnProfile" class="avatar-overlay">
            <span style="color:#fff;font-size:12px;">编辑</span>
          </div>
        </div>
        <div class="profile-info">
          <h2>{{ profile.username }}</h2>
          <p class="bio">{{ profile.bio || '这个人很懒，什么都没写...' }}</p>
          <p class="stats">共 {{ profile.postCount }} 篇文章 · {{ formatDate(profile.createdAt) }} 加入</p>
        </div>
      </div>
    </div>
    <h3 style="margin: var(--space-xl) 0 var(--space-lg);">TA 的文章</h3>
    <div class="article-list">
      <BlogCard v-for="post in posts" :key="post.id" :post="post" />
    </div>
    <div class="pagination">
      <el-pagination :current-page="page" :page-size="size" :total="total"
                     layout="prev, pager, next" @current-change="loadPosts" />
    </div>
    <input ref="fileInput" type="file" accept="image/*" style="display:none" @change="onFileChange" />
    <AvatarCropDialog v-model="cropVisible" :file="selectedFile" @cropped="handleCropped" />
  </div>
</template>

<script setup lang="ts">
import { ref, computed, onMounted } from 'vue'
import { useRoute } from 'vue-router'
import { userApi } from '@/api/user'
import { blogApi } from '@/api/blog'
import { useAuthStore } from '@/stores/auth'
import BlogCard from '@/components/BlogCard.vue'
import UserAvatar from '@/components/UserAvatar.vue'
import AvatarCropDialog from '@/components/AvatarCropDialog.vue'

const route = useRoute()
const auth = useAuthStore()
const profile = ref<any>(null)
const posts = ref<any[]>([])
const page = ref(1)
const size = 10
const total = ref(0)
const isOwnProfile = computed(() => profile.value && auth.user && profile.value.id === auth.user.id)
const fileInput = ref<HTMLInputElement>()
const selectedFile = ref<File | null>(null)
const cropVisible = ref(false)

function triggerUpload() { fileInput.value?.click() }
function onFileChange(e: Event) {
  const input = e.target as HTMLInputElement
  const file = input.files?.[0]; if (!file) return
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
function formatDate(d: string) { return new Date(d).toLocaleDateString('zh-CN') }
onMounted(async () => { await loadProfile(); await loadPosts(1) })
</script>

<style scoped>
.profile-page { max-width: 800px; margin: 0 auto; padding: var(--space-section) 0; }
.profile-card { margin-bottom: var(--space-xl); }
.profile-header { display: flex; gap: var(--space-lg); align-items: center; }
.avatar-wrapper { position: relative; cursor: default; border-radius: var(--radius-full); flex-shrink: 0; }
.avatar-wrapper:hover .avatar-overlay { opacity: 1; }
.avatar-overlay { position: absolute; inset: 0; border-radius: var(--radius-full); background: rgba(0,0,0,0.4); display: flex; align-items: center; justify-content: center; opacity: 0; transition: opacity 0.2s; cursor: pointer; }
.profile-info h2 { margin-bottom: 8px; }
.bio { color: var(--muted); margin-bottom: 8px; }
.stats { color: var(--muted); font-size: 13px; }
.article-list { display: flex; flex-direction: column; gap: var(--space-md); }
.pagination { display: flex; justify-content: center; margin-top: var(--space-xl); }
</style>
