import api from './api';
export const cartService = {
  get: () => api.get('/cart').then((r) => r.data),
  add: (productId, quantity = 1) => api.post('/cart/items', { productId, quantity }).then((r) => r.data),
  update: (itemId, quantity) => api.put(`/cart/items/${itemId}`, { quantity }).then((r) => r.data),
  remove: (itemId) => api.delete(`/cart/items/${itemId}`).then((r) => r.data),
  clear: () => api.delete('/cart/clear').then((r) => r.data),
  applyCoupon: (code) => api.post('/cart/coupon', { code }).then((r) => r.data),
  removeCoupon: () => api.delete('/cart/coupon').then((r) => r.data),
};
export const addressService = {
  list: () => api.get('/addresses').then((r) => r.data),
  create: (d) => api.post('/addresses', d).then((r) => r.data),
  update: (id, d) => api.put(`/addresses/${id}`, d).then((r) => r.data),
  setDefault: (id) => api.put(`/addresses/${id}/default`).then((r) => r.data),
  remove: (id) => api.delete(`/addresses/${id}`),
};
