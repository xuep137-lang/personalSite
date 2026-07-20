import { defineStore } from 'pinia'
import { ref, computed } from 'vue'
import { authApi } from '@/api/auth'

export const useAuthStore = defineStore('auth', () => {
  const user = ref<{ id: number; username: string; avatarUrl: string } | null>(null)

  const isLoggedIn = computed(() => !!localStorage.getItem('accessToken'))

  function setAuth(token: string, userId: number, username: string, avatarUrl: string) {
    localStorage.setItem('accessToken', token)
    user.value = { id: userId, username, avatarUrl }
  }

  function logout() {
    localStorage.removeItem('accessToken')
    user.value = null
  }

  async function tryRefresh(): Promise<boolean> {
    try {
      const res = await authApi.refresh()
      localStorage.setItem('accessToken', res.data.data.accessToken)
      return true
    } catch {
      return false
    }
  }

  return { user, isLoggedIn, setAuth, logout, tryRefresh }
})
