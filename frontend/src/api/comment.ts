import api from './axios'

export const commentApi = {
  list: (postId: number) => api.get(`/posts/${postId}/comments`),
  create: (postId: number, data: { parentId?: number; content: string }) =>
    api.post(`/posts/${postId}/comments`, data),
  delete: (id: number) => api.delete(`/comments/${id}`),
}
