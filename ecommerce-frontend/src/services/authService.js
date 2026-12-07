import api from './api';
export const authService = {
  register: (d) => api.post('/auth/register', d).then((r) => r.data),
  adminLogin: (d) => api.post('/admin/auth/login', d).then((r) => r.data),
  login: (d) => api.post('/auth/login', d).then((r) => r.data),
  logout: () => api.post('/auth/logout').catch(() => {}),
  forgot: (email) => api.post('/auth/forgot-password', { email }).then((r) => r.data),
  verifyOtp: (email, otp) => api.post('/auth/verify-otp', { email, otp }).then((r) => r.data),
  reset: (d) => api.post('/auth/reset-password', d).then((r) => r.data),
  changePassword: (d) => api.put('/auth/change-password', d).then((r) => r.data),
  updateProfile: (d) => api.put('/auth/me', d).then((r) => r.data),
};
