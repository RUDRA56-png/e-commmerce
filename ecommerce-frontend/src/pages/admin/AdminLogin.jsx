import { useState } from 'react';
import { useNavigate, Link } from 'react-router-dom';
import toast from 'react-hot-toast';
import { useAuth } from '../../context/AuthContext';
import { errMsg } from '../../services/api';
import UnimartLogin from '../../components/UnimartLogin';

export default function AdminLogin() {
  const { adminLogin } = useAuth(); const nav = useNavigate();
  const [busy, setBusy] = useState(false);
  const [mood, setMood] = useState('idle');
  const onSubmit = async ({ email, password }) => {
    setBusy(true); setMood('thinking');
    try {
      await adminLogin(email, password);
      setMood('happy');
      toast.success('Welcome, admin');
      await new Promise((r) => setTimeout(r, 700));
      nav('/admin', { replace: true });
    } catch (err) {
      setMood('sad');
      toast.error(err.response?.status === 403 ? 'This account is not an admin' : errMsg(err));
    } finally { setBusy(false); }
  };
  return (
    <div className="unimart-auth">
      <div className="unimart-blobs" aria-hidden="true" />
      <UnimartLogin busy={busy} mood={mood} onMood={setMood} onSubmit={onSubmit} footerNote={
        <p className="um-signup">Don&apos;t have an account? <Link to="/register">Sign Up</Link></p>
      } />
    </div>
  );
}
