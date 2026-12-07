import { useState } from 'react';
import { useNavigate, useSearchParams } from 'react-router-dom';
import toast from 'react-hot-toast';
import { authService } from '../services/authService';
import { errMsg } from '../services/api';
import { PASSWORD_RULE } from '../utils/format';

export default function ResetPassword() {
  const [sp] = useSearchParams(); const nav = useNavigate();
  const email = sp.get('email') || '';
  const [otp, setOtp] = useState(''); const [verified, setVerified] = useState(false);
  const [pw, setPw] = useState(''); const [cpw, setCpw] = useState(''); const [busy, setBusy] = useState(false);

  const verify = async (e) => {
    e.preventDefault(); setBusy(true);
    try { await authService.verifyOtp(email, otp); setVerified(true); toast.success('OTP verified'); }
    catch (err) { toast.error(errMsg(err)); } finally { setBusy(false); }
  };
  const reset = async (e) => {
    e.preventDefault();
    if (!PASSWORD_RULE.test(pw)) return toast.error('Password needs 8+ chars, upper, lower, number and special character');
    if (pw !== cpw) return toast.error('Passwords do not match');
    setBusy(true);
    try { await authService.reset({ email, otp, newPassword: pw, confirmPassword: cpw }); toast.success('Password reset. Please login.'); nav('/login'); }
    catch (err) { toast.error(errMsg(err)); } finally { setBusy(false); }
  };
  return (
    <div className="um-login-card um-simple-card">
      <h2>Reset password</h2><p className="muted">{email}</p>
      {!verified ? (
        <form onSubmit={verify}><label>6-digit OTP</label><input className="input" required maxLength={6} inputMode="numeric" value={otp} onChange={(e) => setOtp(e.target.value)} />
          <button className="btn btn-block" style={{ marginTop: 16 }} disabled={busy}>Verify OTP</button></form>
      ) : (
        <form onSubmit={reset}><label>New password</label><input className="input" type="password" required value={pw} onChange={(e) => setPw(e.target.value)} />
          <label>Confirm password</label><input className="input" type="password" required value={cpw} onChange={(e) => setCpw(e.target.value)} />
          <button className="btn btn-block" style={{ marginTop: 16 }} disabled={busy}>Reset password</button></form>
      )}
    </div>
  );
}
