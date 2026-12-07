import { useState, useEffect } from 'react';
import { Outlet, useLocation, Link, useNavigate } from 'react-router-dom';
import AdminSidebar from '../components/AdminSidebar';
import Icon from '../components/Icon';
import { useAuth } from '../context/AuthContext';

export default function AdminLayout() {
  const [open, setOpen] = useState(false);
  const [q, setQ] = useState('');
  const { pathname } = useLocation();
  const nav = useNavigate();
  const { user } = useAuth();
  useEffect(() => setOpen(false), [pathname]);

  const search = (e) => {
    e.preventDefault();
    nav(`/admin/products?q=${encodeURIComponent(q.trim())}`);
  };

  return (
    <div className="unimart-auth unimart-admin-page">
      <div className="unimart-blobs" aria-hidden="true" />
      <div className="um-dash">
        <header className="um-dash-top">
          <button className="icon-btn menu-btn" onClick={() => setOpen(true)} aria-label="Open menu"><Icon name="menu" /></button>
          <Link to="/admin" className="brand">unimart</Link>
          <form className="um-top-search" onSubmit={search} role="search">
            <Icon name="search" size={16} />
            <input value={q} onChange={(e) => setQ(e.target.value)} placeholder="Search anything..." aria-label="Search" />
          </form>
          <div className="um-top-actions">
            <Link to="/admin/orders" className="um-bell" aria-label="Notifications">
              <Icon name="bell" size={18} />
              <span />
            </Link>
            <Link to="/admin/settings" className="um-avatar" title={user?.fullName}>{user?.fullName?.[0] || 'A'}</Link>
          </div>
        </header>
        <div className="um-dash-body">
          <AdminSidebar open={open} onClose={() => setOpen(false)} />
          <main className="um-main"><Outlet /></main>
        </div>
      </div>
    </div>
  );
}
