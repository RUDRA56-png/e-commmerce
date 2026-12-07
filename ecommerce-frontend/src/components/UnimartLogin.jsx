import { useState } from 'react';
import { Link } from 'react-router-dom';
import toast from 'react-hot-toast';
import Icon from './Icon';

const FACE_LINE = {
  idle: 'Good to see you',
  curious: 'That looks like you',
  shy: 'I will not peek',
  thinking: 'Checking your account…',
  happy: 'You are in!',
  sad: 'That did not match',
};

function HugFace({ mood = 'idle' }) {
  const shy = mood === 'shy';
  const sad = mood === 'sad';
  const happy = mood === 'happy';
  const think = mood === 'thinking';
  const mouth = happy
    ? 'M68 118c8 26 56 26 64 0'
    : sad
      ? 'M72 138c10-16 46-16 56 0'
      : think
        ? 'M90 126h20'
        : 'M76 124c8 14 40 14 48 0';
  return (
    <div className={`hug-face mood-${mood}`} role="img" aria-label={FACE_LINE[mood] || FACE_LINE.idle}>
      <svg viewBox="0 0 200 188" width="148" height="140">
        <ellipse cx="100" cy="168" rx="46" ry="8" fill="#FDE68A" opacity=".7" />
        <circle cx="100" cy="92" r="72" fill="#FFD21F" />
        <ellipse className="hf-blush l" cx="48" cy="108" rx="14" ry="8" />
        <ellipse className="hf-blush r" cx="152" cy="108" rx="14" ry="8" />
        {sad && (
          <g fill="none" stroke="#1F2937" strokeWidth="4" strokeLinecap="round">
            <path d="M58 70c8-8 18-6 22 2" />
            <path d="M120 72c4-8 14-10 22-2" />
          </g>
        )}
        {shy ? (
          <g>
            <path d="M34 86c16-24 40-18 46 6v26H42c-8 0-12-8-8-16z" fill="#FFE58A" stroke="#E8B000" strokeWidth="3" />
            <path d="M166 86c-16-24-40-18-46 6v26h38c8 0 12-8 8-16z" fill="#FFE58A" stroke="#E8B000" strokeWidth="3" />
          </g>
        ) : (
          <g className="hf-eyes">
            <ellipse cx="72" cy="88" rx="9" ry={happy ? 5 : sad ? 8 : 12} fill="#1F2937" />
            <ellipse cx="128" cy="88" rx="9" ry={happy ? 5 : sad ? 8 : 12} fill="#1F2937" />
            <circle cx={think ? 76 : 75} cy={think ? 82 : sad ? 92 : 85} r="3.2" fill="#fff" />
            <circle cx={think ? 132 : 131} cy={think ? 82 : sad ? 92 : 85} r="3.2" fill="#fff" />
          </g>
        )}
        <path d={mouth} fill="none" stroke="#1F2937" strokeWidth="6" strokeLinecap="round" />
        {sad && <path d="M78 102c2 10 2 10 0 16" fill="none" stroke="#60A5FA" strokeWidth="3" strokeLinecap="round" />}
      </svg>
      <p>{FACE_LINE[mood] || FACE_LINE.idle}</p>
    </div>
  );
}

function Social({ label, children }) {
  return (
    <button type="button" className="um-social" aria-label={label} onClick={() => toast('Social sign-in is not enabled yet')}>
      {children}
    </button>
  );
}

export default function UnimartLogin({ busy, mood = 'idle', onMood, onSubmit, footerNote }) {
  const [f, setF] = useState({ email: '', password: '', remember: true });
  const [show, setShow] = useState(false);
  const look = (next) => { if (mood === 'happy' || mood === 'thinking') return; onMood?.(next); };
  const submit = (e) => { e.preventDefault(); onSubmit(f); };

  return (
    <div className="um-login-card">
      <Link to="/" className="brand um-login-brand">unimart</Link>
      <HugFace mood={busy ? 'thinking' : mood} />
      <h1 className="um-welcome">Welcome <em>Back!</em></h1>
      <p className="um-welcome-sub">Sign in to your account to continue</p>
      <div className="um-login-body">
        <form className="um-login-form" onSubmit={submit}>
          <div className="um-field">
            <Icon name="mail" size={16} />
            <input type="email" required placeholder="Email address" value={f.email} autoComplete="email"
              onFocus={() => look('curious')} onBlur={() => look('idle')}
              onChange={(e) => { setF({ ...f, email: e.target.value }); if (mood === 'sad') onMood?.('curious'); }} />
          </div>
          <div className="um-field">
            <Icon name="lock" size={16} />
            <input type={show ? 'text' : 'password'} required placeholder="Password" value={f.password} autoComplete="current-password"
              onFocus={() => look('shy')} onBlur={() => look('idle')}
              onChange={(e) => { setF({ ...f, password: e.target.value }); if (mood === 'sad') onMood?.('shy'); }} />
            <button type="button" className="um-eye" onClick={() => setShow((s) => !s)} aria-label={show ? 'Hide password' : 'Show password'}>
              <Icon name={show ? 'eyeOff' : 'eye'} size={16} />
            </button>
          </div>
          <div className="um-login-row">
            <label className="um-check">
              <input type="checkbox" checked={f.remember} onChange={(e) => setF({ ...f, remember: e.target.checked })} />
              Remember me
            </label>
            <Link to="/forgot-password" className="um-forgot">Forgot password?</Link>
          </div>
          <button className="um-signin" disabled={busy}>
            {busy ? 'Signing in…' : <>Sign In <Icon name="arrow" size={18} /></>}
          </button>
        </form>
      </div>
      <p className="um-or">or continue with</p>
      <div className="um-socials">
        <Social label="Google">
          <svg width="18" height="18" viewBox="0 0 24 24"><path fill="#EA4335" d="M12 10.2v3.6h5.1c-.2 1.2-1.5 3.6-5.1 3.6-3.1 0-5.6-2.5-5.6-5.6S8.9 6.2 12 6.2c1.8 0 3 .7 3.7 1.4l2.5-2.4C16.7 3.7 14.6 2.8 12 2.8 6.9 2.8 2.8 6.9 2.8 12S6.9 21.2 12 21.2c5.3 0 8.8-3.7 8.8-9 0-.6-.1-1-.2-1.5H12z" /><path fill="#34A853" d="M3.9 7.4l3 2.2C7.8 7.4 9.7 6.2 12 6.2c1.8 0 3 .7 3.7 1.4l2.5-2.4C16.7 3.7 14.6 2.8 12 2.8 8.3 2.8 5.1 4.8 3.9 7.4z" /><path fill="#4285F4" d="M12 21.2c2.6 0 4.8-.8 6.4-2.3l-3-2.4c-.8.6-1.9 1-3.4 1-3.6 0-4.9-2.4-5.1-3.6H3.9c1.2 3 4.2 5.3 8.1 5.3z" /><path fill="#FBBC05" d="M6.9 13.9c-.2-.6-.3-1.2-.3-1.9s.1-1.3.3-1.9H3.9A9.2 9.2 0 0 0 3.6 12c0 1.5.4 2.9 1.1 4.1l2.2-1.7z" /></svg>
        </Social>
        <Social label="Apple">
          <svg width="18" height="18" viewBox="0 0 24 24" fill="#111"><path d="M16.4 12.6c0-2.3 1.9-3.4 2-3.5-1.1-1.6-2.8-1.8-3.4-1.8-1.4-.2-2.8.8-3.5.8s-1.8-.8-3-.8c-1.5 0-3 .9-3.8 2.3-1.6 2.8-.4 7 1.2 9.3.8 1.1 1.7 2.3 2.9 2.3 1.2 0 1.6-.7 3-.7s1.8.7 3 .7 2-.1 2.9-2.3c.6-.9 1.1-1.9 1.4-2.9-3.7-1.4-3.7-5.2-3.7-5.4zM14.6 5.8c.6-.8 1.1-1.9.9-3-1 .1-2.1.7-2.7 1.5-.6.7-1.2 1.9-1 3 1.1.1 2.1-.6 2.8-1.5z" /></svg>
        </Social>
        <Social label="Microsoft">
          <svg width="16" height="16" viewBox="0 0 24 24"><path fill="#F25022" d="M1 1h10v10H1z" /><path fill="#7FBA00" d="M13 1h10v10H13z" /><path fill="#00A4EF" d="M1 13h10v10H1z" /><path fill="#FFB900" d="M13 13h10v10H13z" /></svg>
        </Social>
      </div>
      {footerNote}
    </div>
  );
}
