import { defineStore } from 'pinia'
import { ref, computed } from 'vue'
import { authApi } from '@/api/auth'
import { setCookie, getCookie, removeCookie } from '@/utils/cookie'

function readUser() {
  try { return JSON.parse(localStorage.getItem('currentUser') || 'null') } catch { return null }
}

function readToken(): string {
  // Check cookie first (cross-subdomain), then localStorage (same origin)
  return getCookie('accessToken') || localStorage.getItem('accessToken') || ''
}

export const useAuthStore = defineStore('auth', () => {
  const user = ref<{ id: number; username: string; avatarUrl: string } | null>(readUser())
  const token = ref(readToken())

  const isLoggedIn = computed(() => !!token.value)

  function setAuth(t: string, userId: number, username: string, avatarUrl: string) {
    token.value = t
    localStorage.setItem('accessToken', t)
    setCookie('accessToken', t, 7)  // Cross-subdomain cookie
    const u = { id: userId, username, avatarUrl }
    user.value = u
    localStorage.setItem('currentUser', JSON.stringify(u))
  }

  function logout() {
    token.value = ''
    localStorage.removeItem('accessToken')
    localStorage.removeItem('currentUser')
    removeCookie('accessToken')
    user.value = null
  }

  async function tryRefresh(): Promise<boolean> {
    try {
      const res = await authApi.refresh()
      token.value = res.data.data.accessToken
      localStorage.setItem('accessToken', res.data.data.accessToken)
      setCookie('accessToken', res.data.data.accessToken, 7)
      return true
    } catch {
      return false
    }
  }

  return { user, isLoggedIn, setAuth, logout, tryRefresh }
})
