import { useState } from 'react';
import { useParams, useNavigate } from 'react-router-dom';
import toast from 'react-hot-toast';
import useAsync from '../hooks/useAsync';
import { productService } from '../services/productService';
import { useAuth } from '../context/AuthContext';
import { useCart } from '../context/CartContext';
import { errMsg } from '../services/api';
import { imgUrl, money, discountPct, date } from '../utils/format';
import Loader from '../components/Loader';

export default function ProductDetails() {
  const { id } = useParams(); const nav = useNavigate();
  const { user } = useAuth(); const { add, wishIds, toggleWish } = useCart();
  const { data: p, loading, error } = useAsync(() => productService.get(id), [id]);
  const reviews = useAsync(() => productService.reviews(id), [id]);
  const [img, setImg] = useState(0); const [qty, setQty] = useState(1);
  const [rv, setRv] = useState({ rating: 5, comment: '' });

  if (loading) return <Loader />;
  if (error) return <div className="empty card">Product not found.</div>;
  const need = (fn) => (user ? fn() : nav('/login'));
  const off = discountPct(p);
  const submitReview = async (e) => {
    e.preventDefault();
    try { await productService.addReview(id, rv); toast.success('Thanks for your review!'); reviews.reload(); setRv({ rating: 5, comment: '' }); }
    catch (err) { toast.error(errMsg(err)); }
  };

  return (
    <>
      <div className="grid grid-2">
        <div className="card">
          <img src={imgUrl(p.images[img])} alt={p.name} style={{ width: '100%', borderRadius: 10, aspectRatio: '1', objectFit: 'cover' }} />
          <div className="row" style={{ marginTop: 10 }}>{p.images.map((u, i) => <img key={u} src={imgUrl(u)} alt="" onClick={() => setImg(i)} style={{ width: 60, height: 60, objectFit: 'cover', borderRadius: 8, cursor: 'pointer', border: i === img ? '2px solid var(--indigo)' : '1px solid var(--border)' }} />)}</div>
        </div>
        <div className="card">
          <span className="badge">{p.categoryName}</span>
          <h1>{p.name}</h1>
          <div className="muted">{p.brand}</div>
          <div className="stars">{'★'.repeat(Math.round(p.rating))}{'☆'.repeat(5 - Math.round(p.rating))} <span className="muted">{p.rating} ({p.ratingCount} reviews)</span></div>
          <h2 style={{ marginTop: 12 }}>{money(p.finalPrice)}{off > 0 && <><span className="old">{money(p.price)}</span><span className="off">{off}% off</span></>}</h2>
          <p>{p.description}</p>
          <p>{p.inStock ? <span className="badge badge-success">{p.stockQuantity > 10 ? 'In stock' : `Only ${p.stockQuantity} left`}</span> : <span className="badge badge-error">Out of stock</span>}</p>
          {p.inStock && (
            <div className="row">
              <div className="qty"><button onClick={() => setQty(Math.max(1, qty - 1))}>−</button><span>{qty}</span><button onClick={() => setQty(Math.min(p.stockQuantity, qty + 1))}>+</button></div>
              <button className="btn" onClick={() => need(() => add(p.id, qty))}>Add to cart</button>
              <button className="btn btn-outline" onClick={() => need(() => toggleWish(p.id))}>{wishIds.includes(p.id) ? '♥ In wishlist' : '♡ Wishlist'}</button>
            </div>)}
        </div>
      </div>

      <h2 style={{ marginTop: 32 }}>Reviews</h2>
      <div className="grid grid-2">
        <div>{reviews.data?.length ? reviews.data.map((r) => (
          <div key={r.id} className="card" style={{ marginBottom: 12 }}><div className="stars">{'★'.repeat(r.rating)}</div><p>{r.comment}</p><span className="muted">{r.userName} · {date(r.createdAt)}</span></div>
        )) : <div className="empty card">No reviews yet.</div>}</div>
        {user && (
          <form className="card" onSubmit={submitReview}>
            <h4>Write a review</h4><p className="muted" style={{ fontSize: '.85rem' }}>Available after your order is delivered.</p>
            <label>Rating</label><select value={rv.rating} onChange={(e) => setRv({ ...rv, rating: Number(e.target.value) })}>{[5, 4, 3, 2, 1].map((n) => <option key={n} value={n}>{n} ★</option>)}</select>
            <label>Comment</label><textarea rows={3} value={rv.comment} onChange={(e) => setRv({ ...rv, comment: e.target.value })} />
            <button className="btn" style={{ marginTop: 12 }}>Submit review</button>
          </form>)}
      </div>
    </>
  );
}
