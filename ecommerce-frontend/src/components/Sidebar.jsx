import { NavLink, useNavigate } from 'react-router-dom';
import { useAuth } from '../context/AuthContext';
import Icon, { LogoMark } from './Icon';

/** Shared left navigation for the customer store and the admin panel. */
export default function Sidebar({ items, open, onClose, admin = false }) {
  const { user, logout } = useAuth(); const nav = useNavigate();
  const out = async () => { await logout(); nav(admin ? '/admin/login' : '/'); };
  return (
    <>
      <div className={`scrim ${open ? 'open' : ''}`} onClick={onClose} />
      <aside className={`side ${open ? 'open' : ''}`}>
        <div className="logo">{admin ? <><LogoMark />unimart<small>ADMIN</small></> : <span className="brand">unimart</span>}</div>
        {items.map(([to, label, icon, end]) => (
          <NavLink key={to} to={to} end={end} className={({ isActive }) => `item ${isActive ? 'active' : ''}`}><Icon name={icon} />{label}</NavLink>
        ))}
        <div className="spacer" />
        {user ? (
          <>
            <a href="#" className="item" onClick={(e) => { e.preventDefault(); out(); }}><Icon name="logout" />Logout</a>
            <div className="user-card"><div className="avatar">{user.fullName[0]}</div><div><b>{user.fullName}</b><span>{admin ? 'Admin' : 'Customer'}</span></div></div>
          </>
        ) : (
          <>
            <NavLink to="/login" className="item"><Icon name="user" />Login</NavLink>
            <NavLink to="/register" className="item"><Icon name="users" />Register</NavLink>
          </>
        )}
      </aside>
    </>
  );
}
