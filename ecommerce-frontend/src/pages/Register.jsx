import { useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import toast from 'react-hot-toast';
import { authService } from '../services/authService';
import { errMsg } from '../services/api';
import { PASSWORD_RULE } from '../utils/format';

export default function Register() {
  const nav = useNavigate(); const [busy, setBusy] = useState(false);
  const [f, setF] = useState({ fullName: '', email: '', mobile: '', password: '', confirmPassword: '' });
  const [errs, setErrs] = useState({});
  const set = (k) => (e) => setF({ ...f, [k]: e.target.value });

  const validate = () => {
    const e = {};
    if (f.fullName.trim().length < 3 || f.fullName.length > 100) e.fullName = 'Name must be 3-100 characters';
    if (!/^\S+@\S+\.\S+$/.test(f.email)) e.email = 'Enter a valid email';
    if (!/^[0-9]{10}$/.test(f.mobile)) e.mobile = 'Mobile must be exactly 10 digits';
    if (!PASSWORD_RULE.test(f.password)) e.password = '8+ chars with uppercase, lowercase, number and special character';
    if (f.password !== f.confirmPassword) e.confirmPassword = 'Passwords do not match';
    setErrs(e); return Object.keys(e).length === 0;
  };
  const submit = async (ev) => {
    ev.preventDefault(); if (!validate()) return; setBusy(true);
    try { await authService.register(f); toast.success('Account created. Please login.'); nav('/login'); }
    catch (err) { toast.error(errMsg(err)); } finally { setBusy(false); }
  };
  const field = (k, label, type = 'text') => (
    <><label>{label}</label><input className="input" type={type} value={f[k]} onChange={set(k)} />{errs[k] && <div className="field-error">{errs[k]}</div>}</>
  );
  return (
    <div className="um-login-card um-simple-card">
      <Link to="/" className="brand um-login-brand">unimart</Link>
      <h2>Create account</h2>
      <form onSubmit={submit} noValidate>
        {field('fullName', 'Full name')}{field('email', 'Email', 'email')}{field('mobile', 'Mobile number')}
        {field('password', 'Password', 'password')}{field('confirmPassword', 'Confirm password', 'password')}
        <button className="btn btn-block" style={{ marginTop: 16 }} disabled={busy}>{busy ? 'Creating…' : 'Register'}</button>
      </form>
      <p className="center">Already registered? <Link to="/login">Login</Link></p>
    </div>
  );
}
