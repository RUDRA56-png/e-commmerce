import { useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { useCart } from '../context/CartContext';
import CartItem from '../components/CartItem';
import Loader from '../components/Loader';
import { money } from '../utils/format';

export function Summary({ cart }) {
  return (
    <>
      <div className="summary-row"><span>Subtotal</span><span>{money(cart.subtotal)}</span></div>
      {cart.couponCode && <div className="summary-row"><span>Coupon ({cart.couponCode})</span><span style={{ color: 'var(--success)' }}>−{money(cart.discount)}</span></div>}
      <div className="summary-row"><span>Delivery</span><span>{cart.shipping > 0 ? money(cart.shipping) : 'FREE'}</span></div>
      <div className="summary-row summary-total"><span>Total</span><span>{money(cart.total)}</span></div>
    </>
  );
}

export default function Cart() {
  const { cart, clear, applyCoupon, removeCoupon } = useCart(); const nav = useNavigate(); const [code, setCode] = useState('');
  if (!cart) return <Loader />;
  if (!cart.items.length) return <div className="empty card"><h3>Your cart is empty</h3><Link to="/products" className="btn">Continue shopping</Link></div>;
  const blocked = cart.items.some((i) => !i.available);
  return (
    <div className="layout-2">
      <div className="card">
        <div className="row between"><h2 style={{ margin: 0 }}>My Cart ({cart.itemCount})</h2><button className="btn btn-sm btn-outline" onClick={clear}>Clear cart</button></div>
        {cart.items.map((l) => <CartItem key={l.itemId} line={l} />)}
      </div>
      <div className="card sticky-card price-details">
        <h4>Price details</h4>
        {cart.couponCode ? <div className="row between"><span className="badge badge-success">{cart.couponCode} applied</span><button className="btn btn-sm btn-outline" onClick={removeCoupon}>Remove</button></div>
          : <form className="row" onSubmit={(e) => { e.preventDefault(); if (code.trim()) applyCoupon(code.trim()); }}>
              <input className="input" style={{ flex: 1 }} placeholder="Coupon code" value={code} onChange={(e) => setCode(e.target.value)} /><button className="btn btn-sm">Apply</button></form>}
        <Summary cart={cart} />
        <button className="btn btn-block" disabled={blocked} onClick={() => nav('/checkout')}>Proceed to checkout</button>
        {blocked && <div className="field-error">Fix unavailable items to continue.</div>}
      </div>
    </div>
  );
}
