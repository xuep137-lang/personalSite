import api from './axios'

export const authApi = {
  sendCode: (email: string) => api.post('/auth/send-code', null, { params: { email } }),
  register: (data: { username: string; email: string; password: string; verifyCode: string }) =>
    api.post('/auth/register', data),
  login: (data: { account: string; password: string }) =>
    api.post('/auth/login', data),
  logout: () => api.post('/auth/logout'),
  refresh: () => api.post('/auth/refresh'),
}
