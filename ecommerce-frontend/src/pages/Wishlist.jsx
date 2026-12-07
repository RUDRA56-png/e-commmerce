import { Link } from 'react-router-dom';
import toast from 'react-hot-toast';
import useAsync from '../hooks/useAsync';
import { productService } from '../services/productService';
import { useCart } from '../context/CartContext';
import { errMsg } from '../services/api';
import Loader from '../components/Loader';
import { imgUrl, money } from '../utils/format';

export default function Wishlist() {
  const { data, loading, setData } = useAsync(productService.wishlist, []);
  const { setWishIds, refresh } = useCart();
  if (loading) return <Loader />;
  const apply = (list) => { setData(list); setWishIds(list.map((p) => p.id)); };
  if (!data?.length) return <div className="empty card"><h3>Your wishlist is empty</h3><Link className="btn" to="/products">Browse products</Link></div>;
  return (
    <>
      <h2>My wishlist</h2>
      <div className="grid grid-products">{data.map((p) => (
        <div key={p.id} className="card product-card">
          <Link to={`/products/${p.id}`} className="img"><img src={imgUrl(p.images[0])} alt={p.name} /></Link>
          <div className="body"><b>{p.name}</b><span className="price">{money(p.finalPrice)}</span>
            <div className="row" style={{ marginTop: 'auto' }}>
              <button className="btn btn-sm" disabled={!p.inStock} onClick={async () => { try { apply(await productService.moveWishToCart(p.id)); refresh(); toast.success('Moved to cart'); } catch (e) { toast.error(errMsg(e)); } }}>Move to cart</button>
              <button className="btn btn-sm btn-outline" onClick={async () => apply(await productService.removeWish(p.id))}>Remove</button>
            </div></div>
        </div>))}</div>
    </>
  );
}
