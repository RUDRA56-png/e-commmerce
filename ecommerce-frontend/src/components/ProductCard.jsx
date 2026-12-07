import { Link, useNavigate } from 'react-router-dom';
import toast from 'react-hot-toast';
import { useAuth } from '../context/AuthContext';
import { useCart } from '../context/CartContext';
import { productCover, money, discountPct } from '../utils/format';
import Icon from './Icon';

function badgeTone(off) {
  if (off >= 35 || off <= 22) return 'red';
  if (off >= 28) return 'orange';
  return 'green';
}

export default function ProductCard({ p }) {
  const { user } = useAuth(); const { add, wishIds, toggleWish } = useCart(); const nav = useNavigate();
  const isDemo = String(p.id).startsWith('demo');
  const needLogin = (fn) => () => {
    if (isDemo) { toast('This is a sample product. Add real catalog items from admin.'); return; }
    (user ? fn() : nav('/login'))();
  };
  const off = discountPct(p);
  const bestseller = (p.ratingCount || 0) >= 8 || Number(p.rating) >= 4.7;
  const stars = Math.round(Number(p.rating) || 0);
  return (
    <div className="card product-card">
      <Link to={isDemo ? '/products' : `/products/${p.id}`} className="img">
        {off > 0 ? <span className={`deal-badge ${badgeTone(off)}`}>{off}% OFF</span>
          : bestseller ? <span className="deal-badge dark">Bestseller</span> : null}
        <img src={productCover(p)} alt={p.name} loading="lazy" />
        <button className={`wish ${wishIds.includes(p.id) ? 'on' : ''}`} aria-label="Toggle wishlist"
          onClick={(e) => { e.preventDefault(); needLogin(() => toggleWish(p.id))(); }}>{wishIds.includes(p.id) ? '♥' : '♡'}</button>
      </Link>
      <div className="body">
        <Link to={isDemo ? '/products' : `/products/${p.id}`} className="name">{p.name}</Link>
        <div className="foot">
          <div>
            <div><span className="price">{money(p.finalPrice)}</span>{off > 0 && <span className="old">{money(p.price)}</span>}</div>
            <div className="stars-row">
              <span className="stars">{'★'.repeat(stars || 4)}{'☆'.repeat(Math.max(0, 5 - (stars || 4)))}</span>
              {p.ratingCount > 0 && <span className="muted">{Number(p.rating).toFixed(1)} ({p.ratingCount >= 1000 ? `${(p.ratingCount / 1000).toFixed(1)}k` : p.ratingCount})</span>}
            </div>
          </div>
          {p.inStock ? <button className="cart-fab" aria-label="Add to cart" onClick={needLogin(() => add(p.id))}><Icon name="cart" size={18} /></button>
            : <span className="badge badge-error">Sold out</span>}
        </div>
      </div>
    </div>
  );
}
