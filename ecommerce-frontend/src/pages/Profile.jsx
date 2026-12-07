import { useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import toast from 'react-hot-toast';
import { useAuth } from '../context/AuthContext';
import { authService } from '../services/authService';
import { addressService } from '../services/cartService';
import { paymentService } from '../services/paymentService';
import useAsync from '../hooks/useAsync';
import AddressForm from '../components/AddressForm';
import Loader from '../components/Loader';
import { errMsg } from '../services/api';
import { PASSWORD_RULE, money, date, statusBadge } from '../utils/format';

function Info() {
  const { user, updateUser } = useAuth(); const [f, setF] = useState({ fullName: user.fullName, mobile: user.mobile });
  const save = async (e) => { e.preventDefault(); try { updateUser(await authService.updateProfile(f)); toast.success('Profile updated'); } catch (err) { toast.error(errMsg(err)); } };
  return (<form onSubmit={save} style={{ maxWidth: 420 }}>
    <label>Email</label><input className="input" disabled value={user.email} />
    <label>Full name</label><input className="input" value={f.fullName} onChange={(e) => setF({ ...f, fullName: e.target.value })} />
    <label>Mobile</label><input className="input" value={f.mobile} onChange={(e) => setF({ ...f, mobile: e.target.value })} />
    <button className="btn" style={{ marginTop: 12 }}>Save changes</button></form>);
}

function Password() {
  const [f, setF] = useState({ currentPassword: '', newPassword: '', confirmPassword: '' });
  const save = async (e) => {
    e.preventDefault();
    if (!PASSWORD_RULE.test(f.newPassword)) return toast.error('Password needs 8+ chars, upper, lower, number and special character');
    try { await authService.changePassword(f); toast.success('Password changed'); setF({ currentPassword: '', newPassword: '', confirmPassword: '' }); } catch (err) { toast.error(errMsg(err)); }
  };
  const inp = (k, l) => <><label>{l}</label><input className="input" type="password" required value={f[k]} onChange={(e) => setF({ ...f, [k]: e.target.value })} /></>;
  return <form onSubmit={save} style={{ maxWidth: 420 }}>{inp('currentPassword', 'Current password')}{inp('newPassword', 'New password')}{inp('confirmPassword', 'Confirm new password')}<button className="btn" style={{ marginTop: 12 }}>Change password</button></form>;
}

function Addresses() {
  const { data, loading, reload } = useAsync(addressService.list, []); const [edit, setEdit] = useState(null);
  if (loading) return <Loader />;
  return (<>
    {data.map((a) => (<div key={a.id} className="card" style={{ marginBottom: 10 }}>
      <b>{a.fullName}</b> {a.defaultAddress && <span className="badge">Default</span>}<br />{a.houseNumber}, {a.street}, {a.city}, {a.state} - {a.pinCode}, {a.country}<br />{a.mobile}
      <div className="row" style={{ marginTop: 8 }}>
        <button className="btn btn-sm btn-outline" onClick={() => setEdit(a)}>Edit</button>
        {!a.defaultAddress && <button className="btn btn-sm btn-outline" onClick={async () => { await addressService.setDefault(a.id); reload(); }}>Make default</button>}
        <button className="btn btn-sm btn-danger" onClick={async () => { if (window.confirm('Delete this address?')) { await addressService.remove(a.id); reload(); } }}>Delete</button>
      </div></div>))}
    {edit ? <div className="card"><AddressForm initial={edit.id ? edit : undefined} onSaved={() => { setEdit(null); reload(); }} onCancel={() => setEdit(null)} /></div>
      : <button className="btn" onClick={() => setEdit({})}>+ Add address</button>}
  </>);
}

function Payments() {
  const { data, loading } = useAsync(paymentService.history, []);
  if (loading) return <Loader />;
  if (!data.length) return <div className="empty">No payments yet.</div>;
  return <div className="table-wrap"><table><thead><tr><th>Date</th><th>Order</th><th>Amount</th><th>Method</th><th>Status</th></tr></thead><tbody>
    {data.map((p) => <tr key={p.id}><td>{date(p.createdAt)}</td><td><Link to={`/orders/${p.orderId}`}>{p.orderNumber}</Link></td><td>{money(p.amount)}</td><td>{p.method || '-'}</td><td><span className={`badge ${statusBadge(p.status)}`}>{p.status}</span></td></tr>)}</tbody></table></div>;
}

export default function Profile() {
  const { user, logout } = useAuth(); const nav = useNavigate(); const [tab, setTab] = useState('info');
  const tabs = { info: ['Personal info', Info], password: ['Change password', Password], addresses: ['Addresses', Addresses], payments: ['Payment history', Payments] };
  const Active = tabs[tab][1];
  return (<>
    <div className="row between"><div><h2>Hello, {user.fullName}</h2><span className="muted">{user.email}</span></div>
      <div className="row"><Link className="btn btn-outline btn-sm" to="/orders">My orders</Link><Link className="btn btn-outline btn-sm" to="/wishlist">Wishlist</Link>
        <button className="btn btn-sm btn-danger" onClick={async () => { await logout(); nav('/'); }}>Logout</button></div></div>
    <div className="tabs" style={{ marginTop: 16 }}>{Object.entries(tabs).map(([k, [l]]) => <button key={k} className={`tab ${tab === k ? 'active' : ''}`} onClick={() => setTab(k)}>{l}</button>)}</div>
    <div className="card"><Active /></div>
  </>);
}
