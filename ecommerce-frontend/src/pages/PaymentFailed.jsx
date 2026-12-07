import { useState } from 'react';
import { Link, useLocation, useNavigate, Navigate } from 'react-router-dom';
import toast from 'react-hot-toast';
import { paymentService } from '../services/paymentService';
import { orderService } from '../services/orderService';
import { useCart } from '../context/CartContext';
import { errMsg } from '../services/api';

export default function PaymentFailed() {
  const { state } = useLocation(); const nav = useNavigate(); const { refresh } = useCart(); const [busy, setBusy] = useState(false);
  if (!state?.orderId) return <Navigate to="/orders" replace />;
  const method = state.method && state.method !== 'cod' ? state.method : 'upi';

  const done = async (payment) => {
    await refresh();
    const order = await orderService.get(state.orderId);
    nav('/payment-success', { replace: true, state: { order, payment } });
  };
  const retry = async () => {
    setBusy(true);
    try { await done(await paymentService.pay(state.orderId, method)); }
    catch (e) { if (!e.dismissed) toast.error(e.reason || errMsg(e)); } finally { setBusy(false); }
  };
  const cod = async () => {
    setBusy(true);
    try { await done(await paymentService.cod(state.orderId)); }
    catch (e) { toast.error(errMsg(e)); } finally { setBusy(false); }
  };
  return (
    <div className="card auth-box center success-card">
      <svg className={`ok-tick ${state.pending ? 'wait' : 'bad'}`} viewBox="0 0 84 84" aria-hidden><circle cx="42" cy="42" r="36" />{state.pending ? <path d="M42 24v19l12 8" /> : <path d="M30 30l24 24M54 30L30 54" />}</svg>
      <h2 style={{ color: state.pending ? 'var(--warning)' : 'var(--error)' }} className="rise">{state.pending ? 'Payment pending' : 'Payment failed'}</h2>
      <p className="muted rise">{state.reason}</p>
      <p className="muted rise" style={{ fontSize: '.85rem' }}>If money was deducted it is refunded automatically or the order is confirmed shortly.</p>
      <div className="row rise" style={{ justifyContent: 'center' }}>
        {!state.pending && <button className="btn" disabled={busy} onClick={retry}>Retry payment</button>}
        {!state.pending && <button className="btn btn-outline" disabled={busy} onClick={cod}>Pay cash on delivery instead</button>}
        <Link className="btn btn-outline" to={`/orders/${state.orderId}`}>View order</Link>
      </div>
    </div>
  );
}
