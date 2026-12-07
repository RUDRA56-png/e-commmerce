import { Link } from 'react-router-dom';
import { useAuth } from '../context/AuthContext';
import { useCart } from '../context/CartContext';
import SearchBar from './SearchBar';
import Icon from './Icon';
import CategoryNav from './CategoryNav';

/** Storefront header (Unimart) or slim admin top bar. */
export default function Navbar({ onMenu, admin = false }) {
  const { user } = useAuth(); const { itemCount, wishIds } = useCart();
  if (admin) {
    return (
      <header className="topbar">
        <button className="icon-btn menu-btn" onClick={onMenu} aria-label="Open menu"><Icon name="menu" /></button>
        <b>Admin panel</b>
        <div className="actions">
          <Link to="/" className="btn btn-sm btn-outline">View store</Link>
          {user ? <Link to="/admin/settings" className="avatar" title={user.fullName}>{user.fullName[0]}</Link>
            : <Link to="/login" className="btn btn-sm">Login</Link>}
        </div>
      </header>
    );
  }
  return (
    <>
      <div className="promo-bar">
        <div className="promo-inner">
          <span className="promo-left">Free delivery on orders over ₹500 · UPI, cards, net banking &amp; cash on delivery</span>
          <span className="promo-right">
            <Link to="/orders">Track Order</Link>
            <a href="#help">Help</a>
            <Link to={user ? '/profile' : '/login'}>Account</Link>
            <span className="flag" title="India">🇮🇳</span>
          </span>
        </div>
      </div>
      <header className="store-header">
        <div className="store-header-main">
          <button className="icon-btn menu-btn" onClick={onMenu} aria-label="Open menu"><Icon name="menu" /></button>
          <Link to="/" className="brand">unimart</Link>
          <div className="header-search"><SearchBar variant="store" /></div>
          <div className="header-actions">
            {user ? (
              <Link to="/profile" className="hdr-link hide-sm">
                <Icon name="user" size={20} />
                <span><small>Hi, {user.fullName.split(' ')[0]}</small><b>Account</b></span>
              </Link>
            ) : (
              <Link to="/login" className="hdr-link hide-sm">
                <Icon name="user" size={20} />
                <span><small>Sign In</small><b>Account</b></span>
              </Link>
            )}
            <Link to="/wishlist" className="hdr-link hide-sm">
              <span className="icon-wrap"><Icon name="heart" size={20} />{wishIds.length > 0 && <span className="count">{wishIds.length}</span>}</span>
              <b>Wishlist</b>
            </Link>
            <Link to="/cart" className="hdr-link cart-link">
              <span className="icon-wrap"><Icon name="cart" size={20} />{itemCount > 0 && <span key={itemCount} className="count bump">{itemCount}</span>}</span>
              <b className="hide-sm">Cart</b>
            </Link>
            <Link to="/wishlist" className="icon-btn show-sm" title="Wishlist">
              <Icon name="heart" />{wishIds.length > 0 && <span className="count">{wishIds.length}</span>}
            </Link>
          </div>
        </div>
        <div className="mobile-search"><SearchBar variant="store" /></div>
        <CategoryNav onMenu={onMenu} />
      </header>
    </>
  );
}
