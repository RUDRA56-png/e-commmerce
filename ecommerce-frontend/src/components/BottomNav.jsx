import { NavLink } from 'react-router-dom';
import Icon from './Icon';
import { useCart } from '../context/CartContext';

export default function BottomNav() {
  const { itemCount } = useCart();
  const items = [['/', 'Home', 'home', true], ['/products', 'Categories', 'grid'], ['/wishlist', 'Wishlist', 'heart'], ['/profile', 'Account', 'user'], ['/cart', 'Cart', 'cart']];
  return (
    <nav className="bottom-nav">
      {items.map(([to, l, i, end]) => (
        <NavLink key={to} to={to} end={end} className={({ isActive }) => (isActive ? 'active' : '')}>
          <Icon name={i} size={22} />{to === '/cart' && itemCount > 0 && <span className="count" style={{ right: 4 }}>{itemCount}</span>}{l}
        </NavLink>))}
    </nav>
  );
}
