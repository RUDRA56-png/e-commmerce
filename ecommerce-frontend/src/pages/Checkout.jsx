import { useEffect, useState } from 'react';
import { useNavigate, Navigate } from 'react-router-dom';
import toast from 'react-hot-toast';
import { useCart } from '../context/CartContext';
import { addressService } from '../services/cartService';
import { orderService } from '../services/orderService';
import { paymentService } from '../services/paymentService';
import { errMsg } from '../services/api';
import AddressForm from '../components/AddressForm';
import Loader from '../components/Loader';
import Icon from '../components/Icon';
import { Summary } from './Cart';
import { money } from '../utils/format';

const METHODS = [
  { id: 'upi', title: 'UPI', hint: 'GPay, PhonePe, Paytm & any UPI app', icon: 'dollar' },
  { id: 'card', title: 'Debit / Credit card', hint: 'Visa, Mastercard, RuPay, Amex', icon: 'card' },
  { id: 'netbanking', title: 'Net banking', hint: 'HDFC, SBI, ICICI and 50+ banks', icon: 'shop' },
  { id: 'cod', title: 'Cash on delivery', hint: 'Pay in cash when the order arrives', icon: 'box' },
];

export default function Checkout() {
  const { cart, refresh } = useCart(); const nav = useNavigate();
  const [addresses, setAddresses] = useState(null); const [sel, setSel] = useState(null); const [adding, setAdding] = useState(false);
  const [method, setMethod] = useState('upi'); const [busy, setBusy] = useState(false); const [mode, setMode] = useState('razorpay');

  useEffect(() => { paymentService.config().then((c) => setMode(c.mode)).catch(() => {}); }, []);
  useEffect(() => { addressService.list().then((l) => { setAddresses(l); setSel((l.find((a) => a.defaultAddress) || l[0])?.id ?? null); if (!l.length) setAdding(true); }); }, []);
  if (!cart || !addresses) return <Loader />;
  if (!cart.items.length) return <Navigate to="/cart" replace />;

  const pay = async () => {
    if (!sel) return toast.error('Select a delivery address');
    setBusy(true);
    try {
      const order = await orderService.place(sel);
      try {
        const payment = method === 'cod' ? await paymentService.cod(order.id) : await paymentService.pay(order.id, method);
        await refresh();
        nav('/payment-success', { state: { order, payment }, replace: true });
      } catch (e) {
        if (e.dismissed) toast('Payment cancelled. Your order is saved — you can pay from My Orders.');
        else if (method === 'cod') toast.error(errMsg(e));
        nav('/payment-failed', { state: { orderId: order.id, reason: e.reason || errMsg(e), pending: e.pending, method }, replace: true });
      }
    } catch (e) { toast.error(errMsg(e)); refresh(); } finally { setBusy(false); }
  };

  const label = method === 'cod' ? `Place order · ${money(cart.total)}` : `Pay ${money(cart.total)}`;

  return (
    <div className="layout-2 checkout">
      <div>
        <div className="card">
          <h2>Delivery address</h2>
          {addresses.map((a) => (
            <label key={a.id} className={`pay-option ${sel === a.id ? 'on' : ''}`}>
              <input type="radio" name="address" checked={sel === a.id} onChange={() => setSel(a.id)} />
              <span><b>{a.fullName}</b> · {a.mobile}<br />{a.houseNumber}, {a.street}, {a.city}, {a.state} - {a.pinCode}, {a.country}{a.defaultAddress && <> <span className="badge">Default</span></>}</span>
            </label>))}
          {adding ? <AddressForm onSaved={(a) => { setAddresses([...addresses.filter((x) => x.id !== a.id), a]); setSel(a.id); setAdding(false); }} onCancel={addresses.length ? () => setAdding(false) : undefined} />
            : <button className="btn btn-outline btn-sm" onClick={() => setAdding(true)}>+ Add new address</button>}
        </div>
        <div className="card" style={{ marginTop: 16 }}>
          <h2>Payment method</h2>
          <p className="muted pay-lead">Choose how you want to pay. {mode === 'sandbox' ? 'Cards, UPI and net banking open a secure payment window (test mode - no real money is charged).' : 'Cards, UPI and net banking open a secure Razorpay window.'} Cash is collected at your door.</p>
          <div className="pay-grid">
            {METHODS.map((m) => (
              <button key={m.id} type="button" className={`pay-method ${method === m.id ? 'on' : ''}`} onClick={() => setMethod(m.id)} aria-pressed={method === m.id}>
                <span className="pay-ico"><Icon name={m.icon} size={18} /></span>
                <span><b>{m.title}</b><small>{m.hint}</small></span>
                <span className="pay-radio" />
              </button>
            ))}
          </div>
        </div>
        <div className="card" style={{ marginTop: 16 }}>
          <h2>Items</h2>
          {cart.items.map((i) => <div key={i.itemId} className="summary-row"><span>{i.name} × {i.quantity}</span><span>{money(i.lineTotal)}</span></div>)}
        </div>
      </div>
      <div className="card sticky-card">
        <h3>Order summary</h3><Summary cart={cart} />
        <p className="muted pay-note">{method === 'cod' ? 'You will pay the courier in cash. Keep the exact amount ready.' : mode === 'sandbox' ? 'Test mode: UPI, card and net banking are simulated, so no real money is charged. Unimart never stores your card or UPI PIN.' : 'You will complete this payment in a secure Razorpay checkout. Unimart never stores your card or UPI PIN.'}</p>
        <button className="btn btn-block" disabled={busy} onClick={pay}>{busy ? 'Processing…' : label}</button>
      </div>
    </div>
  );
}
