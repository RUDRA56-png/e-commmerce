import { Link } from 'react-router-dom';
import Icon from './Icon';
import useAsync from '../hooks/useAsync';
import { productService } from '../services/productService';

const FALLBACK = ['Electronics', 'Fashion', 'Home & Living', 'Beauty & Personal Care', 'Sports', 'Toys & Games'];

export default function CategoryNav({ onMenu }) {
  const { data } = useAsync(productService.categories, []);
  const cats = (data?.length ? data.map((c) => ({ id: c.id, name: c.name })) : FALLBACK.map((name, i) => ({ id: `f-${i}`, name }))).slice(0, 6);
  return (
    <nav className="cat-nav" aria-label="Product categories">
      <button type="button" className="cat-nav-menu" onClick={onMenu}><Icon name="menu" size={18} /> Menu</button>
      {cats.map((c) => (
        <Link key={c.id} to={String(c.id).startsWith('f-') ? '/products' : `/products?categoryId=${c.id}`} className="cat-nav-item">
          {c.name} <Icon name="chevron" size={14} />
        </Link>
      ))}
      <Link to="/products" className="cat-nav-item">More <Icon name="chevron" size={14} /></Link>
      <Link to="/products?onOffer=true" className="cat-nav-offers"><Icon name="flame" size={16} /> Offers</Link>
    </nav>
  );
}
