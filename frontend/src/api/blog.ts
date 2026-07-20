import api from './axios'

export const blogApi = {
  list: (page = 1, size = 10) => api.get('/posts', { params: { page, size } }),
  detail: (id: number) => api.get(`/posts/${id}`),
  create: (data: { title: string; content: string; summary: string; coverUrl: string; status: number }) =>
    api.post('/posts', data),
  update: (id: number, data: any) => api.put(`/posts/${id}`, data),
  delete: (id: number) => api.delete(`/posts/${id}`),
  uploadImage: (file: File) => {
    const form = new FormData()
    form.append('file', file)
    return api.post('/upload/image', form)
  },
  userPosts: (userId: number, page = 1, size = 10) =>
    api.get(`/users/${userId}/posts`, { params: { page, size } }),
}
