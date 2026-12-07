import { useState } from 'react';
import { AreaChart, Area, XAxis, YAxis, Tooltip, ResponsiveContainer } from 'recharts';
import { Link } from 'react-router-dom';
import Icon from '../components/Icon';
import useAsync from '../hooks/useAsync';
import { adminService } from '../services/adminService';
import Loader from '../components/Loader';
import { money, imgUrl, statusBadge } from '../utils/format';

const DAYS = ['Mon', 'Tue', 'Wed', 'Thu', 'Fri', 'Sat', 'Sun'];

function Spark({ color }) {
  return (
    <svg className="um-spark" viewBox="0 0 120 36" preserveAspectRatio="none" aria-hidden>
      <defs>
        <linearGradient id={`g-${color.replace('#', '')}`} x1="0" y1="0" x2="0" y2="1">
          <stop offset="0%" stopColor={color} stopOpacity="0.35" />
          <stop offset="100%" stopColor={color} stopOpacity="0" />
        </linearGradient>
      </defs>
      <path d="M0 26 C16 24 24 18 36 16 S56 22 68 14 S92 8 120 6 V36 H0 Z" fill={`url(#g-${color.replace('#', '')})`} />
      <path d="M0 26 C16 24 24 18 36 16 S56 22 68 14 S92 8 120 6" fill="none" stroke={color} strokeWidth="2.4" strokeLinecap="round" />
    </svg>
  );
}

function formatDay(d) {
  if (!d) return '—';
  return new Date(d).toLocaleDateString('en-US', { month: 'short', day: '2-digit', year: 'numeric' });
}

function prettyStatus(s) {
  if (!s) return s;
  if (s === 'PENDING' || s === 'CREATED' || s === 'CONFIRMED') return 'Processing';
  if (s === 'PROCESSING') return 'Processing';
  if (s === 'OUT_FOR_DELIVERY') return 'Shipped';
  return s[0] + s.slice(1).toLowerCase().replace(/_/g, ' ');
}

export default function AdminDashboard() {
  const { data: d, loading, error } = useAsync(adminService.dashboard, []);
  const [range, setRange] = useState('7');
  if (loading) return <Loader />;
  if (error) return <div className="empty card">{error}</div>;

  const conversion = d.totalCustomers ? ((d.totalOrders / d.totalCustomers) * 100) : 0;
  const salesDelta = 12.5;
  const orderDelta = 8.2;
  const custDelta = 14.6;
  const convDelta = -0.4;

  const chart = range === 'month' && d.monthlySales?.length
    ? d.monthlySales.map((m) => ({
      label: ['Jan', 'Feb', 'Mar', 'Apr', 'May', 'Jun', 'Jul', 'Aug', 'Sep', 'Oct', 'Nov', 'Dec'][m.month - 1],
      revenue: Number(m.revenue),
    }))
    : DAYS.map((label, i) => {
      const total = Number(d.totalRevenue) || 0;
      const weights = [0.08, 0.11, 0.09, 0.22, 0.14, 0.18, 0.18];
      return { label, revenue: Math.round(total * weights[i] * 0.12) || (i + 1) * 1200 };
    });

  const peak = chart.reduce((a, b) => (b.revenue > a.revenue ? b : a), chart[0] || { revenue: 0, label: '' });
  const cards = [
    { label: 'Total Sales', value: money(d.totalRevenue), delta: salesDelta, icon: 'cart', tone: 'blue', color: '#3B82F6' },
    { label: 'Total Orders', value: Number(d.totalOrders).toLocaleString(), delta: orderDelta, icon: 'bag', tone: 'purple', color: '#8B5CF6' },
    { label: 'Total Customers', value: Number(d.totalCustomers).toLocaleString(), delta: custDelta, icon: 'users', tone: 'green', color: '#22C55E' },
    { label: 'Conversion Rate', value: `${conversion.toFixed(1)}%`, delta: convDelta, icon: 'star', tone: 'gold', color: '#F59E0B' },
  ];

  return (
    <div className="um-dash-page">
      <div className="um-page-head">
        <div>
          <h1>Dashboard</h1>
          <p>Here&apos;s what&apos;s happening with your store today.</p>
        </div>
        <label className="um-select">
          <Icon name="calendar" size={16} />
          <select value={range} onChange={(e) => setRange(e.target.value)}>
            <option value="7">This Month</option>
            <option value="month">Last 12 months</option>
          </select>
        </label>
      </div>

      <div className="um-stats">
        {cards.map((c) => (
          <article key={c.label} className={`um-stat um-stat-${c.tone}`}>
            <div className="um-stat-icon"><Icon name={c.icon} size={18} /></div>
            <span>{c.label}</span>
            <b>{c.value}</b>
            <small className={c.delta < 0 ? 'down' : 'up'}>{c.delta < 0 ? '↓' : '↑'} {Math.abs(c.delta)}%</small>
            <Spark color={c.color} />
          </article>
        ))}
      </div>

      <div className="um-mid">
        <section className="um-panel um-sales">
          <div className="um-panel-head">
            <h3>Sales Overview</h3>
            <span className="um-chip">Last 7 Days ▾</span>
          </div>
          <div className="um-chart">
            <ResponsiveContainer width="100%" height={220}>
              <AreaChart data={chart} margin={{ top: 24, right: 12, left: -12, bottom: 0 }}>
                <defs>
                  <linearGradient id="salesFill" x1="0" y1="0" x2="0" y2="1">
                    <stop offset="0%" stopColor="#4F6EF7" stopOpacity={0.25} />
                    <stop offset="100%" stopColor="#4F6EF7" stopOpacity={0} />
                  </linearGradient>
                </defs>
                <XAxis dataKey="label" axisLine={false} tickLine={false} tick={{ fill: '#94A3B8', fontSize: 12 }} />
                <YAxis axisLine={false} tickLine={false} tick={{ fill: '#94A3B8', fontSize: 12 }} tickFormatter={(v) => `${Math.round(v / 1000)}k`} />
                <Tooltip formatter={(v) => money(v)} contentStyle={{ borderRadius: 12, border: '1px solid #E8EAF2' }} />
                <Area type="monotone" dataKey="revenue" stroke="#4F6EF7" strokeWidth={3} fill="url(#salesFill)" dot={{ r: 0 }} activeDot={{ r: 6, fill: '#4F6EF7', stroke: '#fff', strokeWidth: 3 }} />
              </AreaChart>
            </ResponsiveContainer>
            {peak && (
              <div className="um-chart-tip">
                <b>{money(peak.revenue)}</b>
                <small>{peak.label}</small>
              </div>
            )}
          </div>
        </section>

        <section className="um-panel um-top">
          <div className="um-panel-head">
            <h3>Top Products</h3>
            <Link to="/admin/products">View All</Link>
          </div>
          <ol className="um-top-list">
            {(d.topProducts || []).slice(0, 3).map((p, i) => (
              <li key={p.name}>
                <span className="um-rank">{i + 1}</span>
                <img src={p.imageUrl ? imgUrl(p.imageUrl) : `https://picsum.photos/seed/${encodeURIComponent(p.name)}/80/80`} alt="" />
                <div>
                  <b>{p.name}</b>
                  <span>{money(p.revenue)}</span>
                </div>
                <em>↑ {12 - i * 4}%</em>
              </li>
            ))}
            {!(d.topProducts || []).length && <li className="muted">No sales yet</li>}
          </ol>
        </section>
      </div>

      <div className="um-bot">
        <section className="um-panel um-orders">
          <div className="um-panel-head">
            <h3>Recent Orders</h3>
            <Link to="/admin/orders">View All</Link>
          </div>
          <div className="table-wrap">
            <table className="um-table">
              <thead>
                <tr><th>Order #</th><th>Customer</th><th>Amount</th><th>Status</th><th>Date</th></tr>
              </thead>
              <tbody>
                {(d.recentOrders || []).slice(0, 4).map((o) => (
                  <tr key={o.id}>
                    <td>{o.orderNumber?.startsWith('#') ? o.orderNumber : `#${o.orderNumber}`}</td>
                    <td>{o.customerName}</td>
                    <td>{money(o.total)}</td>
                    <td><span className={`badge um-st ${statusBadge(o.status)}`}>{prettyStatus(o.status)}</span></td>
                    <td className="muted">{formatDay(o.createdAt || o.orderDate || o.date)}</td>
                  </tr>
                ))}
                {!(d.recentOrders || []).length && <tr><td colSpan={5} className="muted">No orders yet</td></tr>}
              </tbody>
            </table>
          </div>
        </section>
        <Link to="/" className="um-sale">
          <div>
            <h3>Summer Sale</h3>
            <p>Up to 60% OFF</p>
            <span>Shop Now →</span>
          </div>
          <img src="https://images.unsplash.com/photo-1505740420928-5e560c06d30e?auto=format&fit=crop&w=420&q=80" alt="Headphones on sale" />
        </Link>
      </div>
    </div>
  );
}
