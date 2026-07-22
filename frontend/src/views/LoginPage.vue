<template>
  <div class="auth-page">
    <el-card class="auth-card">
      <h2>登录</h2>
      <el-form :model="form" label-position="top">
        <el-form-item label="邮箱或用户名">
          <el-input v-model="form.account" placeholder="请输入邮箱或用户名" />
        </el-form-item>
        <el-form-item label="密码">
          <el-input v-model="form.password" type="password" placeholder="请输入密码"
                    @keyup.enter="handleLogin" />
        </el-form-item>
        <el-button type="primary" :loading="loading" block @click="handleLogin">登录</el-button>
      </el-form>
      <p class="switch-link">还没有账号？<router-link to="/register">立即注册</router-link></p>
    </el-card>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import { useAuthStore } from '@/stores/auth'
import { authApi } from '@/api/auth'
import { ElMessage } from 'element-plus'

const router = useRouter()
const route = useRoute()
const auth = useAuthStore()
const loading = ref(false)
const form = reactive({ account: '', password: '' })

async function handleLogin() {
  if (!form.account || !form.password) {
    ElMessage.warning('请填写完整信息'); return
  }
  loading.value = true
  try {
    const res = await authApi.login(form)
    const { accessToken, userId, username, avatarUrl } = res.data.data
    auth.setAuth(accessToken, userId, username, avatarUrl)
    ElMessage.success('登录成功')
    const redirect = route.query.redirect as string
    if (redirect) {
      window.location.href = redirect
    } else {
      router.push('/')
    }
  } catch (e: any) {
    ElMessage.error(e.response?.data?.message || '登录失败')
  } finally {
    loading.value = false
  }
}
</script>

<style scoped>
.auth-page { display: flex; justify-content: center; align-items: center; min-height: 80vh; }
.auth-card { width: 400px; }
.auth-card h2 { text-align: center; margin-bottom: 24px; }
.switch-link { text-align: center; margin-top: 16px; color: #999; font-size: 13px; }
.switch-link a { color: #3b82f6; }
</style>
