import axios from 'axios'
import { useAuthStore } from '@/stores/auth'
import router from '@/router'

const api = axios.create({ baseURL: '/api' })

api.interceptors.request.use((config) => {
  const token = localStorage.getItem('accessToken')
  if (token) {
    config.headers.Authorization = `Bearer ${token}`
  }
  return config
})

api.interceptors.response.use(
  (res) => res,
  async (error) => {
    if ((error.response?.status === 401 || error.response?.status === 403) && !!localStorage.getItem('accessToken')) {
      const authStore = useAuthStore()
      const refreshed = await authStore.tryRefresh()
      if (refreshed) {
        error.config.headers.Authorization = `Bearer ${localStorage.getItem('accessToken')}`
        return api.request(error.config)
      }
      authStore.logout()
      router.push('/login')
    }
    return Promise.reject(error)
  }
)

export default api
