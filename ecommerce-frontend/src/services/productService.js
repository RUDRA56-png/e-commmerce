import api from './api';
export const productService = {
  list: (params) => api.get('/products', { params }).then((r) => r.data),
  get: (id) => api.get(`/products/${id}`).then((r) => r.data),
  categories: () => api.get('/categories').then((r) => r.data),
  reviews: (id) => api.get(`/products/${id}/reviews`).then((r) => r.data),
  addReview: (id, d) => api.post(`/products/${id}/reviews`, d).then((r) => r.data),
  recentReviews: () => api.get('/reviews/recent').then((r) => r.data),
  wishlist: () => api.get('/wishlist').then((r) => r.data),
  addWish: (id) => api.post(`/wishlist/${id}`).then((r) => r.data),
  removeWish: (id) => api.delete(`/wishlist/${id}`).then((r) => r.data),
  moveWishToCart: (id) => api.post(`/wishlist/${id}/move-to-cart`).then((r) => r.data),
};
