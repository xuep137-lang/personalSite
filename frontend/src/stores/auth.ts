import { defineStore } from 'pinia'
import { ref, computed } from 'vue'
import { authApi } from '@/api/auth'

function readUser() {
  try { return JSON.parse(localStorage.getItem('currentUser') || 'null') } catch { return null }
}

export const useAuthStore = defineStore('auth', () => {
  const user = ref<{ id: number; username: string; avatarUrl: string } | null>(readUser())
  const token = ref(localStorage.getItem('accessToken') || '')

  const isLoggedIn = computed(() => !!token.value)

  function setAuth(t: string, userId: number, username: string, avatarUrl: string) {
    token.value = t
    localStorage.setItem('accessToken', t)
    // Cross-subdomain cookie for sub-projects
    const domain = window.location.hostname === 'localhost' ? '' : '; domain=.fuvanin.me'
    document.cookie = `main_token=${t}${domain}; path=/; max-age=604800; SameSite=Lax`
    const u = { id: userId, username, avatarUrl }
    user.value = u
    localStorage.setItem('currentUser', JSON.stringify(u))
  }

  function logout() {
    token.value = ''
    localStorage.removeItem('accessToken')
    localStorage.removeItem('currentUser')
    user.value = null
    document.cookie = 'main_token=; path=/; max-age=0'
    document.cookie = 'main_token=; domain=.fuvanin.me; path=/; max-age=0'
  }

  async function tryRefresh(): Promise<boolean> {
    try {
      const res = await authApi.refresh()
      token.value = res.data.data.accessToken
      localStorage.setItem('accessToken', res.data.data.accessToken)
      return true
    } catch {
      return false
    }
  }

  return { user, isLoggedIn, setAuth, logout, tryRefresh }
})
