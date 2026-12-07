import { useState } from 'react';
import { useNavigate } from 'react-router-dom';
import toast from 'react-hot-toast';
import { authService } from '../services/authService';
import { errMsg } from '../services/api';

export default function ForgotPassword() {
  const [email, setEmail] = useState(''); const [busy, setBusy] = useState(false); const nav = useNavigate();
  const submit = async (e) => {
    e.preventDefault(); setBusy(true);
    try { await authService.forgot(email); toast.success('If the email is registered, an OTP has been sent'); nav(`/reset-password?email=${encodeURIComponent(email)}`); }
    catch (err) { toast.error(errMsg(err)); } finally { setBusy(false); }
  };
  return (
    <div className="um-login-card um-simple-card">
      <h2>Forgot password</h2><p className="muted">Enter your email and we will send a 6-digit OTP.</p>
      <form onSubmit={submit}><label>Email</label><input className="input" type="email" required value={email} onChange={(e) => setEmail(e.target.value)} />
        <button className="btn btn-block" style={{ marginTop: 16 }} disabled={busy}>Send OTP</button></form>
    </div>
  );
}
