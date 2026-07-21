<template>
  <el-menu mode="horizontal" :ellipsis="false" class="topbar">
    <div class="topbar-left">
      <el-menu-item index="/" @click="$router.push('/')">
        <span class="logo">MySite</span>
      </el-menu-item>
      <el-menu-item index="/projects" @click="$router.push('/projects')">项目</el-menu-item>
    </div>

    <div class="topbar-right">
      <template v-if="auth.isLoggedIn">
        <el-menu-item index="/editor" @click="$router.push('/editor')">
          <el-button type="primary" size="small">写博客</el-button>
        </el-menu-item>
        <el-sub-menu index="user-menu">
          <template #title>
            <UserAvatar :username="auth.user?.username || ''" :src="auth.user?.avatarUrl" :size="32" />
            <span style="margin-left:8px">{{ auth.user?.username }}</span>
          </template>
          <el-menu-item index="/profile" @click="$router.push(`/user/${auth.user?.id}`)">
            个人主页
          </el-menu-item>
          <el-menu-item index="/logout" @click="handleLogout">退出登录</el-menu-item>
        </el-sub-menu>
      </template>
      <template v-else>
        <el-menu-item index="/login" @click="$router.push('/login')">登录</el-menu-item>
        <el-menu-item index="/register" @click="$router.push('/register')">注册</el-menu-item>
      </template>
    </div>
  </el-menu>
</template>

<script setup lang="ts">
import { useAuthStore } from '@/stores/auth'
import { authApi } from '@/api/auth'
import { useRouter } from 'vue-router'
import UserAvatar from '@/components/UserAvatar.vue'

const auth = useAuthStore()
const router = useRouter()

async function handleLogout() {
  try { await authApi.logout() } catch {}
  auth.logout()
  router.push('/')
}
</script>

<style scoped>
.topbar {
  position: fixed; top: 0; left: 0; right: 0; z-index: 1000;
  display: flex; justify-content: space-between; padding: 0 24px;
}
.topbar-left, .topbar-right { display: flex; align-items: center; }
.logo { font-size: 20px; font-weight: 700; color: #3b82f6; }
</style>
