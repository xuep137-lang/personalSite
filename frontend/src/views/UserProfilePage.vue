<template>
  <div class="profile-page" v-if="profile">
    <el-card>
      <div class="profile-header">
        <div class="avatar-wrapper" @click="isOwnProfile && triggerUpload()">
          <UserAvatar :username="profile.username" :src="profile.avatarUrl" :size="80" />
          <div v-if="isOwnProfile" class="avatar-overlay">
            <el-icon :size="20"><Edit /></el-icon>
          </div>
        </div>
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
import { ElMessage } from 'element-plus'
import { Edit } from '@element-plus/icons-vue'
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

function triggerUpload() {
  fileInput.value?.click()
}

function onFileChange(e: Event) {
  const input = e.target as HTMLInputElement
  const file = input.files?.[0]
  if (!file) return
  selectedFile.value = file
  cropVisible.value = true
  input.value = ''
}

async function handleCropped(blob: Blob) {
  try {
    const form = new FormData()
    form.append('file', blob, 'avatar.jpg')
    const res = await blogApi.uploadImage(new File([blob], 'avatar.jpg', { type: 'image/jpeg' }))
    const url = res.data.data.url
    await userApi.updateProfile({ avatarUrl: url })
    profile.value.avatarUrl = url
    if (auth.user) auth.setAuth(localStorage.getItem('accessToken')!, auth.user.id, auth.user.username, url)
    ElMessage.success('头像已更新')
  } catch {
    ElMessage.error('上传失败')
  }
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
.avatar-wrapper {
  position: relative; cursor: default; border-radius: 50%; flex-shrink: 0;
}
.avatar-wrapper:hover .avatar-overlay {
  opacity: 1;
}
.avatar-overlay {
  position: absolute; inset: 0; border-radius: 50%;
  background: rgba(0,0,0,0.4); display: flex; align-items: center; justify-content: center;
  opacity: 0; transition: opacity 0.2s; cursor: pointer; color: #fff;
}
</style>
