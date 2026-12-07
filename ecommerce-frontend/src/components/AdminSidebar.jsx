import { NavLink, useNavigate, Link } from 'react-router-dom';
import { useAuth } from '../context/AuthContext';
import Icon from './Icon';
import useAsync from '../hooks/useAsync';
import { adminService } from '../services/adminService';

const items = [
  ['/admin', 'Dashboard', 'home', true],
  ['/admin/products', 'Products', 'bag'],
  ['/admin/orders', 'Orders', 'receipt'],
  ['/admin/customers', 'Customers', 'users'],
  ['/admin/payments', 'Analytics', 'chart'],
  ['/admin/inventory', 'Marketing', 'megaphone'],
  ['/admin/coupons', 'Discounts', 'percent'],
  ['/admin/settings', 'Settings', 'settings'],
];

export default function AdminSidebar({ open, onClose }) {
  const { user, logout } = useAuth();
  const nav = useNavigate();
  const dash = useAsync(adminService.dashboard, []);
  const pending = dash.data?.pendingOrders || 0;
  const out = async () => { await logout(); nav('/admin/login'); };

  return (
    <>
      <div className={`scrim ${open ? 'open' : ''}`} onClick={onClose} />
      <aside className={`um-aside ${open ? 'open' : ''}`}>
        <nav className="um-nav">
          {items.map(([to, label, icon, end]) => (
            <NavLink key={to} to={to} end={!!end} className={({ isActive }) => `um-nav-item ${isActive ? 'active' : ''}`}>
              <Icon name={icon} size={18} />
              <span>{label}</span>
              {label === 'Orders' && pending > 0 && <b className="um-nav-badge">{pending > 99 ? '99+' : pending}</b>}
            </NavLink>
          ))}
        </nav>
        <div className="um-pro">
          <div className="um-pro-icon"><Icon name="crown" size={18} /></div>
          <h4>Upgrade to Pro Plan</h4>
          <p>Get more features and better insights.</p>
          <Link to="/admin/settings" className="um-pro-btn">Upgrade <Icon name="arrow" size={16} /></Link>
        </div>
        {user && (
          <button type="button" className="um-user" onClick={out} title="Sign out">
            <span className="um-avatar">{user.fullName[0]}</span>
            <span className="um-user-meta">
              <b>{user.fullName.split(' ')[0]}</b>
              <small>Admin</small>
            </span>
            <Icon name="chevron" size={16} />
          </button>
        )}
      </aside>
    </>
  );
}
