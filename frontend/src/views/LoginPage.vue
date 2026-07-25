<template>
  <div class="auth-page">
    <div class="auth-card card">
      <h2>登录</h2>
      <div class="auth-form">
        <input v-model="form.account" class="input-text" placeholder="邮箱或用户名" />
        <input v-model="form.password" class="input-text" type="password" placeholder="密码" @keyup.enter="handleLogin" />
        <button class="btn-primary" style="width:100%;" :disabled="loading" @click="handleLogin">
          {{ loading ? '登录中...' : '登录' }}
        </button>
      </div>
      <p class="switch-link">还没有账号？<router-link to="/register">立即注册</router-link></p>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive } from 'vue'
import { useRouter } from 'vue-router'
import { useAuthStore } from '@/stores/auth'
import { authApi } from '@/api/auth'

const router = useRouter()
const auth = useAuthStore()
const loading = ref(false)
const form = reactive({ account: '', password: '' })

async function handleLogin() {
  if (!form.account || !form.password) return
  loading.value = true
  try {
    const res = await authApi.login(form)
    const { accessToken, userId, username, avatarUrl } = res.data.data
    auth.setAuth(accessToken, userId, username, avatarUrl)
    const redirect = new URLSearchParams(window.location.search).get('redirect')
    if (redirect) window.location.href = redirect
    else router.push('/')
  } catch (e: any) {
    alert(e.response?.data?.message || '登录失败')
  } finally { loading.value = false }
}
</script>

<style scoped>
.auth-page { display: flex; justify-content: center; align-items: center; min-height: 70vh; padding: var(--space-xl); }
.auth-card { width: 400px; padding: var(--space-xxl); }
.auth-card h2 { text-align: center; margin-bottom: var(--space-xl); }
.auth-form { display: flex; flex-direction: column; gap: var(--space-md); }
.switch-link { text-align: center; margin-top: var(--space-lg); font-size: var(--text-body); color: var(--muted); }
.switch-link a { color: var(--link); }
</style>
