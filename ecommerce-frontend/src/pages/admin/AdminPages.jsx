import { useState, useEffect } from 'react';
import { Link, useSearchParams } from 'react-router-dom';
import toast from 'react-hot-toast';
import useAsync from '../../hooks/useAsync';
import { adminService as api } from '../../services/adminService';
import { productService } from '../../services/productService';
import { errMsg } from '../../services/api';
import Loader from '../../components/Loader';
import { money, date, imgUrl, statusBadge } from '../../utils/format';

const run = async (fn, ok) => { try { const r = await fn(); if (ok) toast.success(ok); return r ?? true; } catch (e) { toast.error(errMsg(e)); return false; } };

function Modal({ title, onClose, children }) {
  return <div className="modal-bg" onMouseDown={(e) => e.target === e.currentTarget && onClose()}><div className="modal"><div className="row between"><h3>{title}</h3><button className="btn btn-sm btn-outline" onClick={onClose}>✕</button></div>{children}</div></div>;
}
const Pager = ({ d, setPage }) => d && d.totalPages > 1 ? (
  <div className="row" style={{ justifyContent: 'center', marginTop: 12 }}>
    <button className="btn btn-sm btn-outline" disabled={d.page === 0} onClick={() => setPage(d.page - 1)}>Prev</button><span>Page {d.page + 1}/{d.totalPages}</span>
    <button className="btn btn-sm btn-outline" disabled={d.page + 1 >= d.totalPages} onClick={() => setPage(d.page + 1)}>Next</button></div>) : null;

/* ---------------- Products ---------------- */
export function AdminProducts() {
  const [q, setQ] = useState(''); const [page, setPage] = useState(0); const [edit, setEdit] = useState(null);
  const list = useAsync(() => api.products({ q, page, size: 15 }), [q, page]);
  const cats = useAsync(productService.categories, []);
  const [sp, setSp] = useSearchParams();
  const blank = () => ({ name: '', description: '', categoryId: cats.data?.[0]?.id || '', brand: '', price: '', discountPrice: '', stockQuantity: 0, images: [] });
  useEffect(() => { if (sp.get('add') && !cats.loading) { setEdit(blank()); setSp({}); } }, [cats.loading]); // eslint-disable-line
  return (<>
    <div className="row between"><h2>Products</h2><button className="btn" onClick={() => setEdit(blank())}>+ Add product</button></div>
    {!cats.loading && !cats.data?.length && <div className="card" style={{ margin: '12px 0', borderColor: 'var(--warning)' }}>You need at least one category before adding a product. <Link to="/admin/categories">Create a category →</Link></div>}
    <input className="input" style={{ maxWidth: 320, margin: '12px 0' }} placeholder="Search…" value={q} onChange={(e) => { setQ(e.target.value); setPage(0); }} />
    {!list.loading && !list.data.content.length && <div className="empty card">No products yet. Click <b>+ Add product</b> to create your first one.</div>}
    {list.loading ? <Loader /> : <div className="card table-wrap"><table><thead><tr><th></th><th>Name</th><th>Category</th><th>Price</th><th>Stock</th><th>Status</th><th></th></tr></thead><tbody>
      {list.data.content.map((p) => <tr key={p.id}><td><img src={imgUrl(p.images[0])} alt="" width="40" height="40" style={{ objectFit: 'cover', borderRadius: 6 }} /></td><td>{p.name}</td><td>{p.categoryName}</td>
        <td>{money(p.finalPrice)}{p.discountPrice && <span className="old">{money(p.price)}</span>}</td><td>{p.stockQuantity}</td>
        <td><span className={`badge ${p.active ? 'badge-success' : 'badge-error'}`}>{p.active ? 'Active' : 'Deactivated'}</span></td>
        <td><div className="actions"><button className="btn btn-sm btn-outline" onClick={() => setEdit(p)}>Edit</button>
          {p.active ? <button className="btn btn-sm btn-danger" onClick={async () => {
            if (!window.confirm('Delete this product? If it was never ordered it is removed permanently; otherwise it is hidden from the store.')) return;
            const r = await run(() => api.deleteProduct(p.id));
            if (r) { toast.success(r.result === 'DELETED' ? 'Product deleted permanently' : 'Product has past orders, so it was deactivated'); list.reload(); }
          }}>Delete</button>
          : <button className="btn btn-sm" onClick={async () => { if (await run(() => api.restoreProduct(p.id), 'Product restored')) list.reload(); }}>Restore</button>}</div></td></tr>)}
    </tbody></table></div>}
    <Pager d={list.data} setPage={setPage} />
    {edit && <ProductForm initial={edit} cats={cats.data || []} onClose={() => setEdit(null)} onSaved={() => { list.reload(); }} />}
  </>);
}

function ProductForm({ initial, cats, onClose, onSaved }) {
  const [f, setF] = useState({ ...initial, discountPrice: initial.discountPrice ?? '' });
  const [existing, setExisting] = useState((initial.images || []).map((url, i) => ({ url, id: initial.imageIds?.[i] })));
  const [files, setFiles] = useState([]);
  const id = initial.id;
  const set = (k) => (e) => setF({ ...f, [k]: e.target.value });
  const save = async (e) => {
    e.preventDefault();
    const body = { name: f.name, description: f.description, categoryId: Number(f.categoryId), brand: f.brand, price: Number(f.price), discountPrice: f.discountPrice === '' ? null : Number(f.discountPrice), stockQuantity: Number(f.stockQuantity) };
    const saved = await run(() => api.saveProduct(id, body), 'Product saved');
    if (!saved) return;
    if (files.length) await run(() => api.uploadImages(saved.id, files), 'Images uploaded');
    onSaved(); onClose();
  };
  const removeImg = async (img) => {
    if (await run(() => api.deleteImage(id, img.id), 'Image removed')) { setExisting(existing.filter((x) => x.id !== img.id)); onSaved(); }
  };
  return (
    <Modal title={id ? 'Edit product' : 'Add product'} onClose={onClose}>
      <form onSubmit={save}>
        <label>Name</label><input className="input" required value={f.name} onChange={set('name')} />
        <label>Description</label><textarea rows={3} value={f.description || ''} onChange={set('description')} />
        <div className="grid grid-2">
          <div><label>Category</label><select required value={f.categoryId} onChange={set('categoryId')}><option value="">Select…</option>{cats.map((c) => <option key={c.id} value={c.id}>{c.name}</option>)}</select></div>
          <div><label>Brand</label><input className="input" value={f.brand || ''} onChange={set('brand')} /></div>
          <div><label>Price (₹)</label><input className="input" type="number" step="0.01" min="0.01" required value={f.price} onChange={set('price')} /></div>
          <div><label>Discount price (₹)</label><input className="input" type="number" step="0.01" min="0.01" value={f.discountPrice} onChange={set('discountPrice')} /></div>
          <div><label>Stock</label><input className="input" type="number" min="0" required value={f.stockQuantity} onChange={set('stockQuantity')} /></div>
          <div><label>Add images (JPG/PNG/WEBP, max 5MB)</label><input type="file" accept="image/*" multiple onChange={(e) => setFiles([...e.target.files])} /></div>
        </div>
        {existing.length > 0 && <div className="row" style={{ marginTop: 12 }}>{existing.map((img) => (
          <div key={img.id} style={{ position: 'relative' }}><img src={imgUrl(img.url)} alt="" width="64" height="64" style={{ objectFit: 'cover', borderRadius: 8 }} />
            <button type="button" className="wish" style={{ width: 22, height: 22, top: -6, right: -6, fontSize: '.7rem' }} onClick={() => removeImg(img)}>✕</button></div>))}</div>}
        <button className="btn" style={{ marginTop: 16 }}>Save</button>
      </form>
    </Modal>
  );
}

/* ---------------- Categories ---------------- */
export function AdminCategories() {
  const list = useAsync(productService.categories, []); const [edit, setEdit] = useState(null);
  const [file, setFile] = useState(null);
  const save = async (e) => {
    e.preventDefault();
    const c = await run(() => api.saveCategory(edit.id, { name: edit.name, description: edit.description, imageUrl: edit.imageUrl }), 'Category saved');
    if (!c) return;
    if (file) await run(() => api.uploadCategoryImage(c.id, file), 'Image uploaded');
    setFile(null); setEdit(null); list.reload();
  };
  return (<>
    <div className="row between"><h2>Categories</h2><button className="btn" onClick={() => setEdit({ name: '', description: '' })}>+ Add category</button></div>
    {list.loading ? <Loader /> : <div className="card table-wrap"><table><thead><tr><th>Name</th><th>Description</th><th></th></tr></thead><tbody>
      {list.data.map((c) => <tr key={c.id}><td>{c.name}</td><td>{c.description}</td><td><div className="actions"><button className="btn btn-sm btn-outline" onClick={() => setEdit(c)}>Edit</button>
        <button className="btn btn-sm btn-danger" onClick={async () => { if (window.confirm('Delete category?') && await run(() => api.deleteCategory(c.id), 'Deleted')) list.reload(); }}>Delete</button></div></td></tr>)}</tbody></table></div>}
    {edit && <Modal title={edit.id ? 'Edit category' : 'Add category'} onClose={() => setEdit(null)}><form onSubmit={save}>
      <label>Name</label><input className="input" required value={edit.name} onChange={(e) => setEdit({ ...edit, name: e.target.value })} />
      <label>Description</label><textarea rows={3} value={edit.description || ''} onChange={(e) => setEdit({ ...edit, description: e.target.value })} />
      <label>Image (optional)</label><input type="file" accept="image/*" onChange={(e) => setFile(e.target.files[0] || null)} />
      <button className="btn" style={{ marginTop: 16 }}>Save</button></form></Modal>}
  </>);
}

/* ---------------- Orders + Returns ---------------- */
const NEXT = { CONFIRMED: 'PROCESSING', PROCESSING: 'SHIPPED', SHIPPED: 'OUT_FOR_DELIVERY', OUT_FOR_DELIVERY: 'DELIVERED' };
const TRACK_FLOW = ['CONFIRMED', 'PROCESSING', 'SHIPPED', 'OUT_FOR_DELIVERY', 'DELIVERED'];
const PAY_LABEL = { upi: 'UPI', card: 'Card', netbanking: 'Net banking', cod: 'COD' };
const when = (d) => (d ? new Date(d).toLocaleString('en-IN', { day: 'numeric', month: 'short', hour: 'numeric', minute: '2-digit' }) : '');

/** Admin: move an order forward, or post a tracking update (note, courier, tracking number) without changing the status. */
function TrackModal({ order, onClose, onSaved }) {
  const t = useAsync(() => api.trackOrder(order.id), [order.id, order.status]);
  const idx = TRACK_FLOW.indexOf(order.status);
  const options = idx < 0 ? [] : TRACK_FLOW.slice(idx);
  const [f, setF] = useState({ status: order.status, note: '', courier: order.courier || '', trackingNumber: order.trackingNumber || '' });
  const set = (k) => (e) => setF({ ...f, [k]: e.target.value });
  const moved = f.status !== order.status;
  const details = f.note.trim() || f.courier.trim() !== (order.courier || '') || f.trackingNumber.trim() !== (order.trackingNumber || '');
  const submit = async (e) => {
    e.preventDefault();
    const res = await run(() => api.updateTracking(order.id, { status: f.status, note: f.note.trim(), courier: f.courier.trim(), trackingNumber: f.trackingNumber.trim() }), moved ? 'Order status updated' : 'Tracking update posted');
    if (res) { setF({ ...f, note: '' }); onSaved(res); t.reload(); }
  };
  return (
    <Modal title={`Track ${order.orderNumber}`} onClose={onClose}>
      <p className="muted" style={{ margin: '0 0 10px' }}>{order.customerName} · {order.items.length} item(s) · {money(order.total)} · {PAY_LABEL[order.paymentMethod] || order.paymentMethod || 'Payment pending'}</p>
      {idx < 0 ? <div className="empty card" style={{ padding: 18 }}>{order.status === 'PENDING' ? 'This order is awaiting payment, so it cannot be tracked yet.' : `This order is ${order.status.toLowerCase()}, so tracking is closed.`}</div> : (
        <form onSubmit={submit}>
          <div className="grid grid-2">
            <div><label>Order status</label><select value={f.status} onChange={set('status')}>{options.map((o) => <option key={o} value={o}>{o.replaceAll('_', ' ')}{o === order.status ? ' (current)' : ''}</option>)}</select></div>
            <div><label>Courier</label><input className="input" placeholder="e.g. Delhivery, Blue Dart" value={f.courier} onChange={set('courier')} maxLength={80} /></div>
            <div><label>Tracking number</label><input className="input" placeholder="AWB / tracking ID" value={f.trackingNumber} onChange={set('trackingNumber')} maxLength={80} /></div>
            <div><label>Note for the customer</label><input className="input" placeholder="e.g. Reached Bengaluru hub" value={f.note} onChange={set('note')} maxLength={300} /></div>
          </div>
          {order.paymentMethod === 'cod' && f.status === 'DELIVERED' && order.status !== 'DELIVERED' && <p className="muted" style={{ fontSize: '.82rem' }}>Marking this delivered also records the cash payment as collected.</p>}
          <button className="btn" style={{ marginTop: 14 }} disabled={!moved && !details}>{moved ? 'Update status' : 'Post tracking update'}</button>
        </form>)}
      <h4 style={{ margin: '20px 0 8px' }}>History</h4>
      {t.loading ? <Loader /> : t.data?.events?.length ? <ol className="events">{t.data.events.map((e, k) => <li key={k} className={k === 0 ? 'latest' : ''}><i /><div><b>{e.note || e.status.replaceAll('_', ' ')}</b><span>{e.status.replaceAll('_', ' ')} · {when(e.time)}</span></div></li>)}</ol> : <p className="muted">No tracking events yet.</p>}
    </Modal>
  );
}

export function AdminOrders() {
  const [tab, setTab] = useState('orders'); const [status, setStatus] = useState(''); const [page, setPage] = useState(0); const [view, setView] = useState(null); const [track, setTrack] = useState(null);
  const list = useAsync(() => api.orders({ status: status || undefined, page, size: 15 }), [status, page]);
  const rets = useAsync(api.returns, []);
  return (<>
    <h2>Orders</h2>
    <div className="tabs"><button className={`tab ${tab === 'orders' ? 'active' : ''}`} onClick={() => setTab('orders')}>All orders</button><button className={`tab ${tab === 'returns' ? 'active' : ''}`} onClick={() => setTab('returns')}>Returns</button></div>
    {tab === 'orders' ? (<>
      <select style={{ maxWidth: 220, marginBottom: 12 }} value={status} onChange={(e) => { setStatus(e.target.value); setPage(0); }}><option value="">All statuses</option>{['PENDING', 'CONFIRMED', 'PROCESSING', 'SHIPPED', 'OUT_FOR_DELIVERY', 'DELIVERED', 'CANCELLED', 'RETURNED'].map((s) => <option key={s}>{s}</option>)}</select>
      {list.loading ? <Loader /> : <div className="card table-wrap"><table><thead><tr><th>Order</th><th>Customer</th><th>Date</th><th>Total</th><th>Payment</th><th>Status</th><th></th></tr></thead><tbody>
        {list.data.content.map((o) => <tr key={o.id}><td><a href="#" onClick={(e) => { e.preventDefault(); setView(o); }}>{o.orderNumber}</a></td><td>{o.customerName}</td><td>{date(o.createdAt)}</td><td>{money(o.total)}</td>
          <td>{o.paymentStatus && <span className={`badge ${o.paymentMethod === 'cod' && o.paymentStatus === 'CREATED' ? 'badge-warning' : statusBadge(o.paymentStatus)}`}>{o.paymentMethod === 'cod' && o.paymentStatus === 'CREATED' ? 'COD · due' : o.paymentStatus}</span>}{o.paymentMethod && <div className="muted" style={{ fontSize: '.72rem', marginTop: 2 }}>{PAY_LABEL[o.paymentMethod] || o.paymentMethod}</div>}</td><td><span className={`badge ${statusBadge(o.status)}`}>{o.status}</span></td>
          <td><div className="actions">{TRACK_FLOW.includes(o.status) && <button className="btn btn-sm btn-outline" onClick={() => setTrack(o)}>Track</button>}{NEXT[o.status] && <button className="btn btn-sm" onClick={async () => { if (await run(() => api.setOrderStatus(o.id, NEXT[o.status]), 'Status updated')) list.reload(); }}>→ {NEXT[o.status].replaceAll('_', ' ')}</button>}
            {['CONFIRMED', 'PROCESSING'].includes(o.status) && <button className="btn btn-sm btn-danger" onClick={async () => { if (window.confirm('Cancel and refund this order?') && await run(() => api.setOrderStatus(o.id, 'CANCELLED'), 'Order cancelled')) list.reload(); }}>Cancel</button>}</div></td></tr>)}</tbody></table></div>}
      <Pager d={list.data} setPage={setPage} />
    </>) : (rets.loading ? <Loader /> : !rets.data.length ? <div className="empty card">No return requests.</div> :
      <div className="card table-wrap"><table><thead><tr><th>Order</th><th>Customer</th><th>Reason</th><th>Status</th><th></th></tr></thead><tbody>
        {rets.data.map((r) => <tr key={r.id}><td>{r.orderNumber}</td><td>{r.customerName}</td><td>{r.reason}</td><td><span className="badge">{r.status}</span></td>
          <td><div className="actions">{['REQUESTED', 'APPROVED'].includes(r.status) && <>
            {r.status === 'REQUESTED' && <button className="btn btn-sm btn-outline" onClick={async () => { if (await run(() => api.decideReturn(r.id, 'APPROVED'), 'Approved')) rets.reload(); }}>Approve</button>}
            {r.status === 'REQUESTED' && <button className="btn btn-sm btn-danger" onClick={async () => { if (await run(() => api.decideReturn(r.id, 'REJECTED'), 'Rejected')) rets.reload(); }}>Reject</button>}
            <button className="btn btn-sm" onClick={async () => { if (window.confirm('Refund customer and restock?') && await run(() => api.decideReturn(r.id, 'REFUNDED'), 'Refunded')) rets.reload(); }}>Refund</button></>}</div></td></tr>)}</tbody></table></div>)}
    {track && <TrackModal order={track} onClose={() => setTrack(null)} onSaved={(res) => { if (res && res.id) setTrack(res); list.reload(); }} />}
    {view && <Modal title={`Order ${view.orderNumber}`} onClose={() => setView(null)}>
      <p><b>{view.customerName}</b> · {view.customerEmail}<br />{view.shipName}, {view.shipMobile}<br />{view.shipAddress}, {view.shipCity}, {view.shipState} - {view.shipPinCode}</p>
      {view.items.map((i) => <div key={i.productId} className="summary-row"><span>{i.name} × {i.quantity}</span><span>{money(i.lineTotal)}</span></div>)}
      <div className="summary-row summary-total"><span>Total</span><span>{money(view.total)}</span></div></Modal>}
  </>);
}

/* ---------------- Customers ---------------- */
export function AdminCustomers() {
  const [q, setQ] = useState(''); const [page, setPage] = useState(0);
  const list = useAsync(() => api.customers({ q, page, size: 20 }), [q, page]);
  return (<>
    <h2>Customers</h2><input className="input" style={{ maxWidth: 320, margin: '12px 0' }} placeholder="Search name or email…" value={q} onChange={(e) => { setQ(e.target.value); setPage(0); }} />
    {list.loading ? <Loader /> : <div className="card table-wrap"><table><thead><tr><th>Name</th><th>Email</th><th>Mobile</th><th>Role</th><th>Status</th><th></th></tr></thead><tbody>
      {list.data.content.map((u) => <tr key={u.id}><td>{u.fullName}</td><td>{u.email}</td><td>{u.mobile}</td><td>{u.roles.includes('ROLE_ADMIN') ? 'Admin' : 'Customer'}</td>
        <td><span className={`badge ${u.active ? 'badge-success' : 'badge-error'}`}>{u.active ? 'Active' : 'Deactivated'}</span></td>
        <td>{!u.roles.includes('ROLE_ADMIN') && <button className={`btn btn-sm ${u.active ? 'btn-danger' : ''}`} onClick={async () => { if (await run(() => api.setCustomerActive(u.id, !u.active), 'Updated')) list.reload(); }}>{u.active ? 'Deactivate' : 'Activate'}</button>}</td></tr>)}</tbody></table></div>}
    <Pager d={list.data} setPage={setPage} />
  </>);
}

/* ---------------- Payments ---------------- */
export function AdminPayments() {
  const [status, setStatus] = useState(''); const [page, setPage] = useState(0);
  const list = useAsync(() => api.payments({ status: status || undefined, page, size: 20 }), [status, page]);
  return (<>
    <h2>Payments</h2>
    <select style={{ maxWidth: 200, margin: '12px 0' }} value={status} onChange={(e) => { setStatus(e.target.value); setPage(0); }}><option value="">All</option>{['CREATED', 'PAID', 'FAILED', 'REFUNDED'].map((s) => <option key={s}>{s}</option>)}</select>
    {list.loading ? <Loader /> : <div className="card table-wrap"><table><thead><tr><th>Date</th><th>Order</th><th>Customer</th><th>Amount</th><th>Method</th><th>Razorpay ID</th><th>Status</th><th></th></tr></thead><tbody>
      {list.data.content.map((p) => <tr key={p.id}><td>{date(p.createdAt)}</td><td>{p.orderNumber}</td><td>{p.customerName}</td><td>{money(p.amount)}</td><td>{p.method || '-'}</td><td style={{ fontSize: '.75rem' }}>{p.razorpayPaymentId || p.razorpayOrderId}</td>
        <td><span className={`badge ${statusBadge(p.status)}`}>{p.status}</span></td>
        <td>{p.status === 'PAID' && <button className="btn btn-sm btn-outline" onClick={async () => { if (window.confirm('Refund this payment? (order must be cancelled/returned)') && await run(() => api.refund(p.id), 'Refund processed')) list.reload(); }}>Refund</button>}</td></tr>)}</tbody></table></div>}
    <Pager d={list.data} setPage={setPage} />
  </>);
}

/* ---------------- Coupons ---------------- */
export function AdminCoupons() {
  const list = useAsync(api.coupons, []); const [edit, setEdit] = useState(null);
  const set = (k) => (e) => setEdit({ ...edit, [k]: e.target.type === 'checkbox' ? e.target.checked : e.target.value });
  const save = async (e) => {
    e.preventDefault();
    const body = { code: edit.code, discountPercent: Number(edit.discountPercent), minOrderValue: Number(edit.minOrderValue || 0), expiryDate: edit.expiryDate, usageLimit: edit.usageLimit ? Number(edit.usageLimit) : null, active: !!edit.active };
    if (await run(() => api.saveCoupon(edit.id, body), 'Coupon saved')) { setEdit(null); list.reload(); }
  };
  return (<>
    <div className="row between"><h2>Coupons</h2><button className="btn" onClick={() => setEdit({ code: '', discountPercent: 10, minOrderValue: 0, expiryDate: '', usageLimit: '', active: true })}>+ Create coupon</button></div>
    {list.loading ? <Loader /> : <div className="card table-wrap"><table><thead><tr><th>Code</th><th>Discount</th><th>Min order</th><th>Expiry</th><th>Used / limit</th><th>Active</th><th></th></tr></thead><tbody>
      {list.data.map((c) => <tr key={c.id}><td><b>{c.code}</b></td><td>{c.discountPercent}%</td><td>{money(c.minOrderValue)}</td><td>{c.expiryDate}</td><td>{c.usedCount} / {c.usageLimit ?? '∞'}</td><td>{c.active ? 'Yes' : 'No'}</td>
        <td><div className="actions"><button className="btn btn-sm btn-outline" onClick={() => setEdit(c)}>Edit</button><button className="btn btn-sm btn-danger" onClick={async () => { if (window.confirm('Delete coupon?') && await run(() => api.deleteCoupon(c.id), 'Deleted')) list.reload(); }}>Delete</button></div></td></tr>)}</tbody></table></div>}
    {edit && <Modal title={edit.id ? 'Edit coupon' : 'Create coupon'} onClose={() => setEdit(null)}><form onSubmit={save}>
      <label>Code</label><input className="input" required value={edit.code} onChange={set('code')} />
      <div className="grid grid-2"><div><label>Discount %</label><input className="input" type="number" min="1" max="100" required value={edit.discountPercent} onChange={set('discountPercent')} /></div>
        <div><label>Min order value (₹)</label><input className="input" type="number" min="0" value={edit.minOrderValue} onChange={set('minOrderValue')} /></div>
        <div><label>Expiry date</label><input className="input" type="date" required value={edit.expiryDate} onChange={set('expiryDate')} /></div>
        <div><label>Usage limit (blank = unlimited)</label><input className="input" type="number" min="1" value={edit.usageLimit ?? ''} onChange={set('usageLimit')} /></div></div>
      <label style={{ display: 'flex', gap: 8 }}><input type="checkbox" checked={!!edit.active} onChange={set('active')} /> Active</label>
      <button className="btn" style={{ marginTop: 16 }}>Save</button></form></Modal>}
  </>);
}

/* ---------------- Inventory ---------------- */
export function AdminInventory() {
  const list = useAsync(api.lowStock, []); const [vals, setVals] = useState({});
  return (<>
    <h2>Inventory - low stock</h2><p className="muted">Products with 10 or fewer units. Overselling is blocked server-side.</p>
    {list.loading ? <Loader /> : !list.data.length ? <div className="empty card">All products are well stocked 🎉</div> :
      <div className="card table-wrap"><table><thead><tr><th>Product</th><th>Category</th><th>Stock</th><th>Update stock</th></tr></thead><tbody>
        {list.data.map((p) => <tr key={p.id}><td>{p.name}</td><td>{p.categoryName}</td><td><span className={`badge ${p.stockQuantity === 0 ? 'badge-error' : 'badge-warning'}`}>{p.stockQuantity}</span></td>
          <td><div className="actions"><input className="input" type="number" min="0" style={{ width: 100 }} value={vals[p.id] ?? ''} onChange={(e) => setVals({ ...vals, [p.id]: e.target.value })} />
            <button className="btn btn-sm" disabled={vals[p.id] === undefined || vals[p.id] === ''} onClick={async () => { if (await run(() => api.setStock(p.id, Number(vals[p.id])), 'Stock updated')) { setVals({ ...vals, [p.id]: '' }); list.reload(); } }}>Save</button></div></td></tr>)}</tbody></table></div>}
  </>);
}


/* ---------------- Users & Admins ---------------- */
export function AdminUsers() {
  const admins = useAsync(api.admins, []); const [f, setF] = useState(null);
  const set = (k) => (e) => setF({ ...f, [k]: e.target.type === 'checkbox' ? e.target.checked : e.target.value });
  const save = async (e) => { e.preventDefault(); if (await run(() => api.createUser(f), f.admin ? 'Admin created' : 'Customer created')) { setF(null); admins.reload(); } };
  return (<>
    <div className="row between"><h2>Users & Admins</h2><button className="btn" onClick={() => setF({ fullName: '', email: '', mobile: '', password: '', admin: false })}>+ Create user</button></div>
    <p className="muted">Customers are listed under Customers. Administrators:</p>
    {admins.loading ? <Loader /> : <div className="card table-wrap"><table><thead><tr><th>Name</th><th>Email</th><th>Mobile</th><th>Status</th></tr></thead><tbody>
      {admins.data.map((u) => <tr key={u.id}><td>{u.fullName}</td><td>{u.email}</td><td>{u.mobile}</td><td><span className={`badge ${u.active ? 'badge-success' : 'badge-error'}`}>{u.active ? 'Active' : 'Inactive'}</span></td></tr>)}</tbody></table></div>}
    {f && <Modal title="Create user" onClose={() => setF(null)}><form onSubmit={save}>
      <label>Full name</label><input className="input" required value={f.fullName} onChange={set('fullName')} />
      <label>Email</label><input className="input" type="email" required value={f.email} onChange={set('email')} />
      <label>Mobile (10 digits)</label><input className="input" required value={f.mobile} onChange={set('mobile')} />
      <label>Password (8+, upper, lower, number, special)</label><input className="input" type="password" required value={f.password} onChange={set('password')} />
      <label style={{ display: 'flex', gap: 8 }}><input type="checkbox" checked={f.admin} onChange={set('admin')} /> Make this user an administrator</label>
      <button className="btn" style={{ marginTop: 16 }}>Create</button></form></Modal>}
  </>);
}

/* ---------------- Settings ---------------- */
export function AdminSettings() {
  const [f, setF] = useState({ currentPassword: '', newPassword: '', confirmPassword: '' });
  const save = async (e) => { e.preventDefault(); if (await run(() => api.changePassword(f), 'Password changed')) setF({ currentPassword: '', newPassword: '', confirmPassword: '' }); };
  const inp = (k, l) => <><label>{l}</label><input className="input" type="password" required value={f[k]} onChange={(e) => setF({ ...f, [k]: e.target.value })} /></>;
  return (<><h2>Settings</h2><form className="card" style={{ maxWidth: 420 }} onSubmit={save}><h4>Change admin password</h4>
    {inp('currentPassword', 'Current password')}{inp('newPassword', 'New password')}{inp('confirmPassword', 'Confirm new password')}
    <button className="btn" style={{ marginTop: 16 }}>Update password</button></form></>);
}
