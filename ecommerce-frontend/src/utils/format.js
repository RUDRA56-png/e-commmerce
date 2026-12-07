import { API_ORIGIN } from '../services/api';
export const money = (n) => `₹${Number(n ?? 0).toLocaleString('en-IN', { minimumFractionDigits: 2, maximumFractionDigits: 2 })}`;
export const date = (d) => (d ? new Date(d).toLocaleString('en-IN', { dateStyle: 'medium', timeStyle: 'short' }) : '');
export const PLACEHOLDER = 'data:image/svg+xml;utf8,' + encodeURIComponent("<svg xmlns='http://www.w3.org/2000/svg' width='400' height='400'><rect width='400' height='400' fill='#F1F5F9'/><text x='200' y='210' font-size='20' text-anchor='middle' fill='#94A3B8' font-family='sans-serif'>No image</text></svg>");
export const imgUrl = (u) => (!u ? PLACEHOLDER : u.startsWith('http') ? u : `${API_ORIGIN}${u}`);
export const productCover = (p) => {
  const u = Array.isArray(p?.images) ? p.images[0] : p?.images;
  if (u) return imgUrl(u);
  return `https://picsum.photos/seed/${encodeURIComponent(String(p?.id ?? p?.name ?? 'item'))}/480/480`;
};
export const discountPct = (p) => (p.discountPrice ? Math.round(((p.price - p.discountPrice) / p.price) * 100) : 0);
export const statusBadge = (s) => ({ DELIVERED: 'badge-success', PAID: 'badge-success', CONFIRMED: 'badge-success', CANCELLED: 'badge-error', FAILED: 'badge-error', RETURNED: 'badge-error', REFUNDED: 'badge-warning', PENDING: 'badge-warning', CREATED: 'badge-warning' }[s] || '');
export const PASSWORD_RULE = /^(?=.*[a-z])(?=.*[A-Z])(?=.*\d)(?=.*[^A-Za-z0-9]).{8,}$/;
