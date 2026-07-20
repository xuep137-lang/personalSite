<template>
  <div class="auth-page">
    <el-card class="auth-card">
      <h2>注册</h2>
      <el-form :model="form" label-position="top">
        <el-form-item label="用户名">
          <el-input v-model="form.username" placeholder="2-64个字符" />
        </el-form-item>
        <el-form-item label="邮箱">
          <el-input v-model="form.email" placeholder="请输入邮箱" />
        </el-form-item>
        <el-form-item label="验证码">
          <div class="verify-row">
            <el-input v-model="form.verifyCode" placeholder="6位验证码" />
            <el-button :disabled="countdown > 0" @click="sendCode">
              {{ countdown > 0 ? `${countdown}s` : '发送验证码' }}
            </el-button>
          </div>
        </el-form-item>
        <el-form-item label="密码">
          <el-input v-model="form.password" type="password" placeholder="至少6位" />
        </el-form-item>
        <el-button type="primary" :loading="loading" block @click="handleRegister">注册</el-button>
      </el-form>
      <p class="switch-link">已有账号？<router-link to="/login">立即登录</router-link></p>
    </el-card>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive } from 'vue'
import { useRouter } from 'vue-router'
import { authApi } from '@/api/auth'
import { ElMessage } from 'element-plus'

const router = useRouter()
const loading = ref(false)
const countdown = ref(0)

const form = reactive({
  username: '', email: '', password: '', verifyCode: '',
})

async function sendCode() {
  if (!form.email) { ElMessage.warning('请先输入邮箱'); return }
  try {
    await authApi.sendCode(form.email)
    ElMessage.success('验证码已发送')
    countdown.value = 60
    const timer = setInterval(() => {
      countdown.value--
      if (countdown.value <= 0) clearInterval(timer)
    }, 1000)
  } catch {
    ElMessage.error('发送失败')
  }
}

async function handleRegister() {
  if (!form.username || !form.email || !form.password || !form.verifyCode) {
    ElMessage.warning('请填写完整信息'); return
  }
  loading.value = true
  try {
    await authApi.register(form)
    ElMessage.success('注册成功，请登录')
    router.push('/login')
  } catch (e: any) {
    ElMessage.error(e.response?.data?.message || '注册失败')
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
.verify-row { display: flex; gap: 8px; }
.verify-row .el-button { white-space: nowrap; }
</style>
