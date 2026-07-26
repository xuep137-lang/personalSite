import api from './axios'

export const messageApi = {
  conversations: () => api.get('/messages/conversations'),
  messages: (convId: number, page = 1, size = 30) => api.get(`/messages/${convId}`, { params: { page, size } }),
  send: (data: { toUserId: number; content: string }) => api.post('/messages/send', data),
  markRead: (convId: number) => api.post(`/messages/${convId}/read`),
  unreadCount: () => api.get('/messages/unread-count'),
}
