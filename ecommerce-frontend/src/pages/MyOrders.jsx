import { Link } from 'react-router-dom';
import useAsync from '../hooks/useAsync';
import { orderService } from '../services/orderService';
import Loader from '../components/Loader';
import { money, date, statusBadge } from '../utils/format';

export default function MyOrders() {
  const { data, loading, error } = useAsync(orderService.list, []);
  if (loading) return <Loader />;
  if (error) return <div className="empty card">{error}</div>;
  if (!data.length) return <div className="empty card"><h3>No orders yet</h3><Link className="btn" to="/products">Start shopping</Link></div>;
  return (
    <>
      <h2>My orders</h2>
      {data.map((o) => (
        <Link key={o.id} to={`/orders/${o.id}`}>
          <div className="card" style={{ marginBottom: 12 }}>
            <div className="row between"><b>{o.orderNumber}</b><span className={`badge ${statusBadge(o.status)}`}>{o.status.replaceAll('_', ' ')}</span></div>
            <div className="muted">{date(o.createdAt)} · {o.items.length} item(s)</div>
            <div className="row between"><span style={{ color: 'var(--text)' }}>{o.items.map((i) => i.name).join(', ').slice(0, 80)}</span><b style={{ color: 'var(--text)' }}>{money(o.total)}</b></div>
          </div>
        </Link>))}
    </>
  );
}
