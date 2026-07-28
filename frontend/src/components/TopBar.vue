<template>
  <nav class="topbar">
    <div class="topbar-inner container">
      <a href="/" class="topbar-logo" @click.prevent="$router.push('/')">芙凡宁の小站</a>
      <div class="topbar-links">
        <router-link to="/" class="topbar-link">首页</router-link>
        <router-link to="/projects" class="topbar-link">项目</router-link>
      </div>
      <div class="topbar-actions">
        <template v-if="auth.isLoggedIn">
          <router-link to="/messages" class="msg-entry" v-if="auth.isLoggedIn" title="私信">
  <svg width="20" height="20" viewBox="0 0 20 20" fill="none"><rect x="2" y="3" width="16" height="12" rx="2" stroke="currentColor" stroke-width="1.5"/><path d="M6 9h8M6 12h5" stroke="currentColor" stroke-width="1.5" stroke-linecap="round"/></svg>
  <span v-if="msgStore.unreadTotal > 0" class="msg-badge">{{ msgStore.unreadTotal > 99 ? '99+' : msgStore.unreadTotal }}</span>
</router-link>
<router-link to="/editor" class="btn-primary" style="height:36px;padding:0 16px;font-size:14px;">写博客</router-link>
          <div class="user-menu-wrapper" ref="menuRef">
            <button class="user-trigger" @click="menuOpen = !menuOpen">
              <UserAvatar :username="auth.user?.username || ''" :src="auth.user?.avatarUrl" :size="32" />
              <span class="user-name">{{ auth.user?.username }}</span>
              <svg width="12" height="12" viewBox="0 0 12 12"><path d="M3 5l3 3 3-3" stroke="currentColor" stroke-width="1.5" fill="none"/></svg>
            </button>
            <div v-if="menuOpen" class="user-dropdown">
              <router-link to="/user/placeholder" class="dropdown-item" @click="goProfile">个人主页</router-link>
              <button class="dropdown-item" @click="handleLogout">退出登录</button>
            </div>
          </div>
        </template>
        <template v-else>
          <router-link to="/login" class="btn-text topbar-link-text">登录</router-link>
          <router-link to="/register" class="btn-primary" style="height:36px;padding:0 16px;font-size:14px;">注册</router-link>
        </template>
      </div>
    </div>
  </nav>
</template>

<script setup lang="ts">
import { ref, onMounted, onUnmounted, watch } from 'vue'
import { useRouter } from 'vue-router'
import { useAuthStore } from '@/stores/auth'
import { useMessageStore } from '@/stores/messages'
import { authApi } from '@/api/auth'
import UserAvatar from '@/components/UserAvatar.vue'

const auth = useAuthStore()
const msgStore = useMessageStore()
const router = useRouter()
const menuOpen = ref(false)
const menuRef = ref<HTMLElement>()

function handleClickOutside(e: MouseEvent) {
  if (menuRef.value && !menuRef.value.contains(e.target as Node)) menuOpen.value = false
}
// Poll unread count only when logged in
let unreadTimer: ReturnType<typeof setInterval> | null = null
watch(() => auth.isLoggedIn, (loggedIn) => {
  if (loggedIn) {
    msgStore.loadConversations()
    unreadTimer = setInterval(() => msgStore.loadConversations(), 15000)
  } else {
    if (unreadTimer) { clearInterval(unreadTimer); unreadTimer = null }
  }
}, { immediate: true })
onMounted(() => {
  document.addEventListener('click', handleClickOutside)
})
onUnmounted(() => {
  document.removeEventListener('click', handleClickOutside)
  if (unreadTimer) clearInterval(unreadTimer)
})

function goProfile() {
  menuOpen.value = false
  if (auth.user?.id) router.push(`/user/${auth.user.id}`)
}
async function handleLogout() {
  menuOpen.value = false
  try { await authApi.logout() } catch {}
  auth.logout()
  router.push('/')
}
</script>

<style scoped>
.topbar {
  position: fixed; top: 0; left: 0; right: 0; z-index: 1000;
  height: 64px; background: var(--canvas);
  border-bottom: 1px solid var(--hairline);
}
.topbar-inner {
  display: flex; align-items: center; height: 100%; padding: 0px 24px;
}
.topbar-logo {
  font-family: var(--font-display); font-size: 20px; font-weight: var(--weight-display);
  color: var(--ink); margin-right: var(--space-xl); text-decoration: none;
}
.topbar-links { display: flex; gap: var(--space-lg); flex: 1; }
.topbar-link {
  font-size: var(--text-body); color: var(--body); text-decoration: none;
  padding: 4px 0; transition: color 0.15s;
}
.topbar-link:hover, .router-link-exact-active.topbar-link { color: var(--ink); }
.topbar-actions { display: flex; align-items: center; gap: var(--space-md); }
.topbar-link-text { text-decoration: none; }
.user-menu-wrapper { position: relative; }
.user-trigger {
  display: flex; align-items: center; gap: 8px;
  background: none; border: none; cursor: pointer;
  color: var(--ink); font-size: var(--text-body); padding: 4px;
}
.user-name { max-width: 120px; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.user-dropdown {
  position: absolute; right: 0; top: 100%; margin-top: 4px;
  background: var(--canvas); border: 1px solid var(--hairline);
  border-radius: var(--radius-md); min-width: 160px;
  box-shadow: 0 4px 12px rgba(0,0,0,0.06); padding: 4px;
}
.dropdown-item {
  display: block; width: 100%; text-align: left; padding: 8px 12px;
  border: none; background: none; font-size: var(--text-body); color: var(--ink);
  cursor: pointer; border-radius: var(--radius-sm); text-decoration: none;
}
.dropdown-item:hover { background: var(--surface-soft); }
.msg-entry { position: relative; margin-right: var(--space-md); color: var(--body); display: flex; align-items: center; }
.msg-entry:hover { color: var(--ink); }
.msg-badge { position: absolute; top: -6px; right: -10px; background: var(--coral); color: #fff; font-size: 10px; font-weight: 600; min-width: 16px; height: 16px; border-radius: 8px; display: flex; align-items: center; justify-content: center; padding: 0 4px; }
@media (max-width: 768px) {
  .topbar-links { display: none; }
  .user-name { display: none; }
}
</style>
