import { useCallback, useEffect, useRef, useState } from 'react';
import { paymentService } from '../services/paymentService';
import { money } from '../utils/format';
import Icon from './Icon';

/**
 * Test-mode payment window (UPI, card, net banking). Used only while the backend reports sandbox mode
 * (no Razorpay keys configured). Card number, CVV and bank details stay in this browser tab - the server only
 * receives the method, a masked reference (last 4 digits / UPI id / bank name) and the success flag.
 */
const BANKS = ['State Bank of India', 'HDFC Bank', 'ICICI Bank', 'Axis Bank', 'Kotak Mahindra Bank', 'Punjab National Bank', 'Bank of Baroda', 'Yes Bank'];
const TABS = [['upi', 'UPI', 'dollar'], ['card', 'Card', 'card'], ['netbanking', 'Net banking', 'shop']];
const sleep = (ms) => new Promise((r) => setTimeout(r, ms));

const luhn = (n) => { let s = 0; let alt = false; for (let i = n.length - 1; i >= 0; i -= 1) { let d = Number(n[i]); if (alt) { d *= 2; if (d > 9) d -= 9; } s += d; alt = !alt; } return n.length >= 13 && s % 10 === 0; };
const brandOf = (n) => (/^4/.test(n) ? 'Visa' : /^(5[1-5]|2[2-7])/.test(n) ? 'Mastercard' : /^3[47]/.test(n) ? 'Amex' : /^(60|65|81|82|508)/.test(n) ? 'RuPay' : '');
const UPI_RE = /^[a-zA-Z0-9._-]{2,64}@[a-zA-Z][a-zA-Z0-9]{2,32}$/;

function Tick({ ok = true }) {
  return ok ? (
    <svg className="ok-tick" viewBox="0 0 84 84" aria-hidden><circle cx="42" cy="42" r="36" /><path d="M26 43l11 11 21-23" /></svg>
  ) : (
    <svg className="ok-tick bad" viewBox="0 0 84 84" aria-hidden><circle cx="42" cy="42" r="36" /><path d="M30 30l24 24M54 30L30 54" /></svg>
  );
}

export default function SandboxPayModal() {
  const [req, setReq] = useState(null);
  const [method, setMethod] = useState('upi');
  const [step, setStep] = useState('form');            // form | bank | processing | success | failed
  const [err, setErr] = useState('');
  const [upi, setUpi] = useState('');
  const [card, setCard] = useState({ number: '', name: '', exp: '', cvv: '' });
  const [bank, setBank] = useState('');
  const [fieldErr, setFieldErr] = useState({});
  const alive = useRef(true);

  useEffect(() => {
    window.__sandboxPayReady = true; alive.current = true;
    const open = (e) => {
      setReq(e.detail); setMethod(['upi', 'card', 'netbanking'].includes(e.detail.method) ? e.detail.method : 'upi');
      setStep('form'); setErr(''); setFieldErr({}); setUpi(''); setCard({ number: '', name: '', exp: '', cvv: '' }); setBank('');
    };
    window.addEventListener('sandbox-pay', open);
    return () => { window.__sandboxPayReady = false; alive.current = false; window.removeEventListener('sandbox-pay', open); };
  }, []);

  const close = useCallback((reason = 'Payment cancelled') => {
    if (!req) return;
    req.reject({ reason, dismissed: reason === 'Payment cancelled', orderId: req.order.orderId });
    setReq(null);
  }, [req]);

  useEffect(() => {
    if (!req) return undefined;
    const esc = (e) => { if (e.key === 'Escape' && step !== 'processing' && step !== 'success') close(); };
    document.addEventListener('keydown', esc); document.body.style.overflow = 'hidden';
    return () => { document.removeEventListener('keydown', esc); document.body.style.overflow = ''; };
  }, [req, step, close]);

  if (!req) return null;
  const { order } = req;
  const amount = money(order.amountInPaise / 100);

  const finish = async (success, reference, reason) => {
    setStep('processing');
    await sleep(1400);
    try {
      const p = await paymentService.sandboxPay({ razorpayOrderId: order.razorpayOrderId, method, reference, success, reason });
      if (!alive.current) return;
      setStep('success');
      await sleep(1700);
      req.resolve(p); setReq(null);
    } catch (e) {
      if (!alive.current) return;
      setErr(e.response?.data?.message || reason || 'Payment failed'); setStep('failed');
    }
  };

  const submitUpi = (e) => {
    e.preventDefault();
    const v = upi.trim();
    if (!UPI_RE.test(v)) return setFieldErr({ upi: 'Enter a valid UPI ID, e.g. name@okhdfcbank' });
    setFieldErr({});
    if (/^failure@/i.test(v)) finish(false, v, 'UPI payment declined by the bank (test mode)'); else finish(true, v);
  };

  const submitCard = (e) => {
    e.preventDefault();
    const digits = card.number.replace(/\D/g, ''); const fe = {};
    if (!luhn(digits)) fe.number = 'Enter a valid card number';
    if (card.name.trim().length < 2) fe.name = 'Enter the name on the card';
    const m = /^(\d{2})\/(\d{2})$/.exec(card.exp);
    if (!m || Number(m[1]) < 1 || Number(m[1]) > 12) fe.exp = 'Use MM/YY';
    else { const now = new Date(); const exp = new Date(2000 + Number(m[2]), Number(m[1]), 0, 23, 59); if (exp < now) fe.exp = 'Card has expired'; }
    if (!/^\d{3,4}$/.test(card.cvv)) fe.cvv = '3 or 4 digits';
    setFieldErr(fe);
    if (Object.keys(fe).length) return;
    const ref = `${brandOf(digits) || 'Card'} ****${digits.slice(-4)}`;
    if (digits === '4000000000000002') finish(false, ref, 'Card declined by the issuing bank (test card)'); else finish(true, ref);
  };

  const fmtNumber = (v) => v.replace(/\D/g, '').slice(0, 16).replace(/(.{4})/g, '$1 ').trim();
  const fmtExp = (v) => { const d = v.replace(/\D/g, '').slice(0, 4); return d.length > 2 ? `${d.slice(0, 2)}/${d.slice(2)}` : d; };
  const digits = card.number.replace(/\D/g, '');

  const locked = step === 'processing' || step === 'success';
  return (
    <div className="sbx-bg" onMouseDown={(e) => { if (e.target === e.currentTarget && !locked) close(); }}>
      <div className="sbx" role="dialog" aria-modal="true" aria-label="Secure payment">
        <div className="sbx-head">
          <div><span className="sbx-title">Secure payment</span><span className="sbx-test">TEST MODE</span></div>
          <div className="sbx-amount"><small>Order {order.orderNumber}</small><b>{amount}</b></div>
          {!locked && <button className="sbx-x" onClick={() => close()} aria-label="Close payment window">✕</button>}
        </div>

        {step === 'processing' && <div className="sbx-center"><div className="sbx-spinner" /><b>Processing your payment…</b><span className="muted">Please do not close or refresh this window</span></div>}
        {step === 'success' && <div className="sbx-center"><Tick /><b className="sbx-ok">Payment successful</b><span className="muted">{amount} paid · redirecting…</span></div>}
        {step === 'failed' && (
          <div className="sbx-center"><Tick ok={false} /><b className="sbx-bad">Payment failed</b><span className="muted">{err}</span>
            <div className="row" style={{ justifyContent: 'center', marginTop: 12 }}>
              <button className="btn" onClick={() => { setStep('form'); setErr(''); }}>Try again</button>
              <button className="btn btn-outline" onClick={() => close(err)}>Cancel</button>
            </div></div>)}

        {(step === 'form' || step === 'bank') && (
          <>
            <div className="sbx-tabs" role="tablist">
              {TABS.map(([id, label, icon]) => (
                <button key={id} role="tab" aria-selected={method === id} className={method === id ? 'on' : ''} onClick={() => { setMethod(id); setStep('form'); setFieldErr({}); }}>
                  <Icon name={icon} size={16} />{label}
                </button>))}
            </div>

            {method === 'upi' && (
              <form onSubmit={submitUpi} className="sbx-body" key="upi">
                <label htmlFor="sbx-upi">UPI ID</label>
                <input id="sbx-upi" className="input" autoFocus placeholder="yourname@okhdfcbank" value={upi} onChange={(e) => setUpi(e.target.value)} autoComplete="off" />
                {fieldErr.upi && <div className="field-error">{fieldErr.upi}</div>}
                <div className="sbx-apps"><span>GPay</span><span>PhonePe</span><span>Paytm</span><span>BHIM</span></div>
                <button className="btn btn-block">Pay {amount}</button>
                <p className="sbx-hint">Test: <code>success@razorpay</code> succeeds · <code>failure@razorpay</code> fails</p>
              </form>)}

            {method === 'card' && (
              <form onSubmit={submitCard} className="sbx-body" key="card">
                <label htmlFor="sbx-no">Card number {brandOf(digits) && <span className="sbx-brand">{brandOf(digits)}</span>}</label>
                <input id="sbx-no" className="input" inputMode="numeric" autoFocus placeholder="1234 5678 9012 3456" value={card.number} onChange={(e) => setCard({ ...card, number: fmtNumber(e.target.value) })} autoComplete="off" />
                {fieldErr.number && <div className="field-error">{fieldErr.number}</div>}
                <label htmlFor="sbx-name">Name on card</label>
                <input id="sbx-name" className="input" placeholder="As printed on the card" value={card.name} onChange={(e) => setCard({ ...card, name: e.target.value })} autoComplete="off" />
                {fieldErr.name && <div className="field-error">{fieldErr.name}</div>}
                <div className="sbx-two">
                  <div><label htmlFor="sbx-exp">Expiry</label><input id="sbx-exp" className="input" inputMode="numeric" placeholder="MM/YY" value={card.exp} onChange={(e) => setCard({ ...card, exp: fmtExp(e.target.value) })} autoComplete="off" />{fieldErr.exp && <div className="field-error">{fieldErr.exp}</div>}</div>
                  <div><label htmlFor="sbx-cvv">CVV</label><input id="sbx-cvv" className="input" type="password" inputMode="numeric" maxLength={4} placeholder="•••" value={card.cvv} onChange={(e) => setCard({ ...card, cvv: e.target.value.replace(/\D/g, '') })} autoComplete="off" />{fieldErr.cvv && <div className="field-error">{fieldErr.cvv}</div>}</div>
                </div>
                <button className="btn btn-block" style={{ marginTop: 14 }}>Pay {amount}</button>
                <p className="sbx-hint">Test card <code>4111 1111 1111 1111</code> succeeds · <code>4000 0000 0000 0002</code> is declined · any future expiry and CVV</p>
              </form>)}

            {method === 'netbanking' && step === 'form' && (
              <form className="sbx-body" key="nb" onSubmit={(e) => { e.preventDefault(); if (!bank) return setFieldErr({ bank: 'Select your bank' }); setFieldErr({}); setStep('bank'); }}>
                <label>Select your bank</label>
                <div className="sbx-banks">{BANKS.map((b) => <button type="button" key={b} className={bank === b ? 'on' : ''} onClick={() => setBank(b)}><Icon name="shop" size={16} />{b}</button>)}</div>
                {fieldErr.bank && <div className="field-error">{fieldErr.bank}</div>}
                <button className="btn btn-block" style={{ marginTop: 14 }}>Continue to bank</button>
                <p className="sbx-hint">You will see a simulated bank page where you can approve or decline the payment.</p>
              </form>)}

            {method === 'netbanking' && step === 'bank' && (
              <div className="sbx-body sbx-bankpage" key="bankpage">
                <div className="sbx-bankhead"><Icon name="shop" size={20} /><b>{bank}</b><span>Net Banking</span></div>
                <p>Authorize payment of <b>{amount}</b> to <b>Unimart</b>?</p>
                <p className="muted" style={{ fontSize: '.82rem' }}>This is a simulated bank page. No real bank account is used.</p>
                <div className="row" style={{ gap: 10 }}>
                  <button className="btn" onClick={() => finish(true, bank)}>Approve payment</button>
                  <button className="btn btn-danger" onClick={() => finish(false, bank, 'Payment declined at the bank (test mode)')}>Decline</button>
                  <button className="btn btn-outline" onClick={() => setStep('form')}>Back</button>
                </div>
              </div>)}
          </>
        )}
        <div className="sbx-foot"><Icon name="lock" size={14} /> Test mode — no real money is charged. Card details never leave your browser.</div>
      </div>
    </div>
  );
}
