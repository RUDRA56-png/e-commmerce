import axios from 'axios';

export const API_ORIGIN = import.meta.env.VITE_API_URL || '';
const api = axios.create({ baseURL: `${API_ORIGIN}/api` });

api.interceptors.request.use((cfg) => {
  const token = localStorage.getItem('token');
  if (token) cfg.headers.Authorization = `Bearer ${token}`;
  return cfg;
});

api.interceptors.response.use(
  (r) => r,
  (err) => {
    const url = err.config?.url || '';
    if (err.response?.status === 401 && !url.includes('/auth/login')) {
      localStorage.removeItem('token'); localStorage.removeItem('user');
      const target = location.pathname.startsWith('/admin') ? '/admin/login' : '/login';
      if (!location.pathname.startsWith(target)) location.href = target;
    }
    return Promise.reject(err);
  }
);

/** Turns any axios error into a readable message. */
export const errMsg = (e) => {
  const d = e.response?.data;
  if (d?.errors) return Object.values(d.errors)[0];
  return d?.message || e.message || 'Something went wrong';
};
export default api;
