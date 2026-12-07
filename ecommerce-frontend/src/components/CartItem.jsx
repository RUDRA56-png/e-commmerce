import { Link } from 'react-router-dom';
import { useCart } from '../context/CartContext';
import { imgUrl, money } from '../utils/format';

/** One cart row: fixed-size image box, top-aligned details, quantity + remove, line total on the right. */
export default function CartItem({ line }) {
  const { update, remove } = useCart();
  const off = line.originalPrice > line.unitPrice ? Math.round(((line.originalPrice - line.unitPrice) / line.originalPrice) * 100) : 0;
  return (
    <div className="cart-line">
      <Link to={`/products/${line.productId}`} className="cart-thumb"><img src={imgUrl(line.image)} alt={line.name} /></Link>
      <div className="cart-info">
        <Link to={`/products/${line.productId}`} className="cart-name">{line.name}</Link>
        <div>
          <b>{money(line.unitPrice)}</b>
          {off > 0 && <><span className="old">{money(line.originalPrice)}</span><span className="off">{off}% off</span></>}
        </div>
        {!line.available && <span className="badge badge-error" style={{ alignSelf: 'flex-start' }}>Only {line.stock} left - reduce quantity</span>}
        <div className="cart-actions">
          <div className="qty">
            <button aria-label="Decrease" disabled={line.quantity <= 1} onClick={() => update(line.itemId, line.quantity - 1)}>−</button>
            <span>{line.quantity}</span>
            <button aria-label="Increase" disabled={line.quantity >= line.stock} onClick={() => update(line.itemId, line.quantity + 1)}>+</button>
          </div>
          <button className="btn btn-sm btn-outline" onClick={() => remove(line.itemId)}>Remove</button>
        </div>
      </div>
      <div className="cart-total"><b>{money(line.lineTotal)}</b><span className="muted" style={{ fontSize: '.75rem' }}>{line.quantity} × {money(line.unitPrice)}</span></div>
    </div>
  );
}
