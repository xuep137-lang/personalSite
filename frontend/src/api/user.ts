import api from './axios'

export const userApi = {
  profile: (id: number) => api.get(`/users/${id}`),
  updateProfile: (data: { bio?: string; avatarUrl?: string }) =>
    api.put('/users/profile', data),
  projects: () => api.get('/projects'),
}
