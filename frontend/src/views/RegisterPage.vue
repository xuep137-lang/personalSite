<template>
  <div class="auth-page">
    <div class="auth-card card">
      <h2>注册</h2>
      <div class="auth-form">
        <input v-model="form.username" class="input-text" placeholder="用户名 (2-64个字符)" />
        <input v-model="form.email" class="input-text" type="email" placeholder="邮箱" />
        <div class="verify-row">
          <input v-model="form.verifyCode" class="input-text" placeholder="6位验证码" style="flex:1" />
          <button class="btn-secondary" style="white-space:nowrap;height:44px;" :disabled="countdown>0||sending" @click="sendCode">
            {{ sending ? '发送中...' : countdown > 0 ? `${countdown}s` : '发送验证码' }}
          </button>
        </div>
        <input v-model="form.password" class="input-text" type="password" placeholder="密码 (至少6位)" />
        <button class="btn-primary" style="width:100%;" :disabled="loading" @click="handleRegister">
          {{ loading ? '注册中...' : '注册' }}
        </button>
        <p v-if="msg" class="msg-tip" :class="{ 'msg-error': msg.includes('失败') }">{{ msg }}</p>
      </div>
      <p class="switch-link">已有账号？<router-link to="/login">立即登录</router-link></p>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive } from 'vue'
import { useRouter } from 'vue-router'
import { authApi } from '@/api/auth'

const router = useRouter()
const loading = ref(false)
const countdown = ref(0)
const sending = ref(false)
const msg = ref('')
const form = reactive({ username: '', email: '', password: '', verifyCode: '' })

async function sendCode() {
  if (!form.email) { msg.value = '请先输入邮箱'; return }
  sending.value = true; msg.value = ''
  // Lock immediately
  countdown.value = 60
  const timer = setInterval(() => { countdown.value--; if (countdown.value <= 0) clearInterval(timer) }, 1000)
  try {
    await authApi.sendCode(form.email)
    msg.value = '验证码已发送'
  } catch {
    msg.value = '发送失败，请重试'
    countdown.value = 0  // Unlock on failure
  } finally { sending.value = false }
}

async function handleRegister() {
  if (!form.username || !form.email || !form.password || !form.verifyCode) return
  loading.value = true
  try {
    await authApi.register(form)
    router.push('/login')
  } catch (e: any) { alert(e.response?.data?.message || '注册失败') }
  finally { loading.value = false }
}
</script>

<style scoped>
.auth-page { display: flex; justify-content: center; align-items: center; min-height: 70vh; padding: var(--space-xl); }
.auth-card { width: 400px; padding: var(--space-xxl); }
.auth-card h2 { text-align: center; margin-bottom: var(--space-xl); }
.auth-form { display: flex; flex-direction: column; gap: var(--space-md); }
.switch-link { text-align: center; margin-top: var(--space-lg); font-size: var(--text-body); color: var(--muted); }
.switch-link a { color: var(--link); }
.verify-row { display: flex; gap: var(--space-sm); }
.msg-tip { text-align: center; font-size: 13px; color: var(--success); margin-top: -4px; }
.msg-error { color: var(--coral); }
</style>
