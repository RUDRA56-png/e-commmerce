import { useState } from 'react';
import { Link, useNavigate, useLocation } from 'react-router-dom';
import toast from 'react-hot-toast';
import { useAuth } from '../context/AuthContext';
import { errMsg } from '../services/api';
import UnimartLogin from '../components/UnimartLogin';

export default function Login() {
  const { login } = useAuth(); const nav = useNavigate(); const loc = useLocation();
  const [busy, setBusy] = useState(false);
  const [mood, setMood] = useState('idle');
  const onSubmit = async ({ email, password }) => {
    setBusy(true); setMood('thinking');
    try {
      const u = await login(email, password);
      setMood('happy');
      toast.success(`Welcome, ${u.fullName.split(' ')[0]}!`);
      await new Promise((r) => setTimeout(r, 700));
      nav(loc.state?.from || (u.roles.includes('ROLE_ADMIN') ? '/admin' : '/'), { replace: true });
    } catch (err) { setMood('sad'); toast.error(errMsg(err)); } finally { setBusy(false); }
  };
  return (
    <UnimartLogin busy={busy} mood={mood} onMood={setMood} onSubmit={onSubmit} footerNote={
      <p className="um-signup">Don&apos;t have an account? <Link to="/register">Sign Up</Link></p>
    } />
  );
}
