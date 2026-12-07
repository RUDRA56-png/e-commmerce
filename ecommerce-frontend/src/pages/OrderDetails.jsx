import { useState } from 'react';
import { useParams } from 'react-router-dom';
import toast from 'react-hot-toast';
import useAsync from '../hooks/useAsync';
import { orderService } from '../services/orderService';
import { paymentService } from '../services/paymentService';
import { useCart } from '../context/CartContext';
import { errMsg } from '../services/api';
import Loader from '../components/Loader';
import { money, date, imgUrl, statusBadge } from '../utils/format';

const METHOD = { upi: 'UPI', card: 'Card', netbanking: 'Net banking', cod: 'Cash on delivery' };
const short = (d) => (d ? new Date(d).toLocaleString('en-IN', { day: 'numeric', month: 'short', hour: 'numeric', minute: '2-digit' }) : '');

export default function OrderDetails() {
  const { id } = useParams(); const { refresh } = useCart();
  const o = useAsync(() => orderService.get(id), [id]);
  const t = useAsync(() => orderService.track(id), [id, o.data?.status]);
  const [reason, setReason] = useState(''); const [returning, setReturning] = useState(false); const [payMethod, setPayMethod] = useState('upi');

  if (o.loading) return <Loader />;
  if (o.error) return <div className="empty card">Order not found.</div>;
  const order = o.data;
  const run = async (fn, msg) => { try { await fn(); toast.success(msg); o.reload(); refresh(); } catch (e) { toast.error(errMsg(e)); } };
  const canCancel = ['PENDING', 'CONFIRMED', 'PROCESSING'].includes(order.status);
  const payNow = async () => {
    try { if (payMethod === 'cod') await paymentService.cod(order.id); else await paymentService.pay(order.id, payMethod); toast.success(payMethod === 'cod' ? 'Order placed - pay on delivery' : 'Payment successful'); o.reload(); refresh(); }
    catch (e) { if (!e.dismissed) toast.error(e.reason || errMsg(e)); }
  };
  const cod = order.paymentMethod === 'cod';
  const payLabel = cod ? (order.paymentStatus === 'PAID' ? 'Cash collected' : order.status === 'CANCELLED' ? 'Cancelled' : 'Pay on delivery') : order.paymentStatus;
  const steps = t.data?.steps || []; const doneCount = steps.filter((s) => s.completed).length;
  const pct = steps.length > 1 ? Math.max(0, ((doneCount - 1) / (steps.length - 1)) * 100) : 0;

  return (
    <>
      <div className="row between"><h2>Order {order.orderNumber}</h2><span className={`badge ${statusBadge(order.status)}`}>{order.status.replaceAll('_', ' ')}</span></div>
      <p className="muted">Placed {date(order.createdAt)} · Payment: {order.paymentStatus ? <><span className={`badge ${cod && order.paymentStatus === 'CREATED' ? 'badge-warning' : statusBadge(order.paymentStatus)}`}>{payLabel}</span>{order.paymentMethod && <> · {METHOD[order.paymentMethod] || order.paymentMethod}</>}</> : 'not started'}</p>

      {t.data && (
        <div className="card track-card">
          <div className="row between"><h4 style={{ margin: 0 }}>Tracking</h4>
            {(t.data.courier || t.data.trackingNumber) && <span className="track-meta">{t.data.courier && <>Courier: <b>{t.data.courier}</b></>}{t.data.trackingNumber && <> · Tracking ID: <b>{t.data.trackingNumber}</b></>}</span>}</div>
          <div className="track-bar" aria-hidden><i style={{ width: `${pct}%` }} /></div>
          <div className="timeline">{steps.map((s) => (
            <div key={s.status} className={`step ${s.current ? 'current' : s.completed ? 'done' : ''}`}>
              <span>{s.status.replaceAll('_', ' ')}</span>{s.time && <small>{short(s.time)}</small>}
            </div>))}</div>
          {t.data.events?.length > 0 && (
            <ol className="events">{t.data.events.map((e, k) => (
              <li key={k} className={k === 0 ? 'latest' : ''}><i /><div><b>{e.note || e.status.replaceAll('_', ' ')}</b><span>{e.status.replaceAll('_', ' ')} · {short(e.time)}</span></div></li>))}</ol>)}
        </div>)}

      <div className="layout-2" style={{ marginTop: 16 }}>
        <div className="card">
          <h4>Items</h4>
          {order.items.map((i) => <div key={i.productId} className="cart-item"><img src={imgUrl(i.image)} alt="" /><div><b>{i.name}</b><div className="muted">{money(i.unitPrice)} × {i.quantity}</div></div><b>{money(i.lineTotal)}</b></div>)}
        </div>
        <div className="card">
          <h4>Summary</h4>
          <div className="summary-row"><span>Subtotal</span><span>{money(order.subtotal)}</span></div>
          <div className="summary-row"><span>Discount</span><span>−{money(order.discount)}</span></div>
          <div className="summary-row"><span>Delivery</span><span>{money(order.shipping)}</span></div>
          <div className="summary-row summary-total"><span>Total</span><span>{money(order.total)}</span></div>
          <h4 style={{ marginTop: 16 }}>Delivery address</h4>
          <p className="muted">{order.shipName} · {order.shipMobile}<br />{order.shipAddress}, {order.shipCity}, {order.shipState} - {order.shipPinCode}</p>
          <div className="row">
            {order.status === 'PENDING' && order.paymentStatus !== 'PAID' && (
              <div className="paynow">
                <select value={payMethod} onChange={(e) => setPayMethod(e.target.value)} aria-label="Payment method">
                  <option value="upi">UPI</option><option value="card">Debit / Credit card</option><option value="netbanking">Net banking</option><option value="cod">Cash on delivery</option>
                </select>
                <button className="btn" onClick={payNow}>{payMethod === 'cod' ? 'Place COD order' : 'Pay now'}</button>
              </div>)}
            {order.status !== 'PENDING' && <button className="btn btn-outline" onClick={() => orderService.downloadInvoice(order.id).catch((e) => toast.error(errMsg(e)))}>Download invoice</button>}
            {canCancel && <button className="btn btn-danger" onClick={() => window.confirm('Cancel this order?') && run(() => orderService.cancel(order.id), 'Order cancelled')}>Cancel order</button>}
            {order.status === 'DELIVERED' && !order.returnStatus && <button className="btn btn-outline" onClick={() => setReturning(true)}>Request return</button>}
          </div>
          {order.returnStatus && <p><span className="badge badge-warning">Return: {order.returnStatus}</span></p>}
          {returning && (
            <form onSubmit={(e) => { e.preventDefault(); run(() => orderService.requestReturn(order.id, reason), 'Return requested'); setReturning(false); }}>
              <label>Reason for return</label><textarea required rows={3} value={reason} onChange={(e) => setReason(e.target.value)} />
              <button className="btn btn-sm" style={{ marginTop: 8 }}>Submit</button>
            </form>)}
        </div>
      </div>
    </>
  );
}
