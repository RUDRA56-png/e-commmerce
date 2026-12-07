import api from './api';
export const orderService = {
  place: (addressId) => api.post('/orders', { addressId }).then((r) => r.data),
  list: () => api.get('/orders').then((r) => r.data),
  get: (id) => api.get(`/orders/${id}`).then((r) => r.data),
  track: (id) => api.get(`/orders/${id}/track`).then((r) => r.data),
  cancel: (id) => api.put(`/orders/${id}/cancel`).then((r) => r.data),
  requestReturn: (id, reason) => api.post(`/orders/${id}/return`, { reason }).then((r) => r.data),
  /** Authenticated download (a plain <a href> cannot send the JWT header). */
  downloadInvoice: async (id) => {
    const r = await api.get(`/orders/${id}/invoice`, { responseType: 'blob' });
    const url = URL.createObjectURL(r.data);
    const a = document.createElement('a'); a.href = url; a.download = `invoice-${id}.html`; a.click();
    URL.revokeObjectURL(url);
  },
};
