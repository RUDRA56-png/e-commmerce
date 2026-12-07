import { Link, useLocation, Navigate } from 'react-router-dom';
import { money } from '../utils/format';

const METHOD = { upi: 'UPI', card: 'Card', netbanking: 'Net banking', cod: 'Cash on delivery' };

export default function PaymentSuccess() {
  const { state } = useLocation();
  if (!state?.order) return <Navigate to="/orders" replace />;
  const cod = state.payment?.method === 'cod';
  const via = METHOD[state.payment?.method] || state.payment?.method;
  return (
    <div className="card auth-box center success-card">
      <div className="confetti" aria-hidden>{Array.from({ length: 14 }).map((_, i) => <i key={i} style={{ '--i': i }} />)}</div>
      <svg className="ok-tick" viewBox="0 0 84 84" aria-hidden><circle cx="42" cy="42" r="36" /><path d="M26 43l11 11 21-23" /></svg>
      <h2 style={{ color: 'var(--success)' }} className="rise">{cod ? 'Order placed' : 'Payment successful'}</h2>
      <p className="rise" style={{ animationDelay: '.1s' }}>Order <b>{state.order.orderNumber}</b> is confirmed.</p>
      <p className="muted rise" style={{ animationDelay: '.18s' }}>{cod ? <>Pay {money(state.order.total)} in cash when your order arrives.</> : <>Amount paid: {money(state.order.total)}{via && <> via {via}</>}{state.payment?.razorpayPaymentId && <><br />Payment ID: {state.payment.razorpayPaymentId}</>}</>}</p>
      <div className="row rise" style={{ justifyContent: 'center', animationDelay: '.26s' }}><Link className="btn" to={`/orders/${state.order.id}`}>Track order</Link><Link className="btn btn-outline" to="/products">Keep shopping</Link></div>
    </div>
  );
}
