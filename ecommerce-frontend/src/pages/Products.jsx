import { Link, useSearchParams } from 'react-router-dom';
import useAsync from '../hooks/useAsync';
import { productService } from '../services/productService';
import ProductCard from '../components/ProductCard';
import { ProductSkeletons } from '../components/Loader';

const SORTS = [['popularity', 'Popularity'], ['price_asc', 'Price -- Low to High'], ['price_desc', 'Price -- High to Low'], ['newest', 'Newest First'], ['rating', 'Top Rated']];

/** Flipkart/Amazon-style listing: category strip + sort bar + product grid (no filter sidebar). */
export default function Products() {
  const [sp, setSp] = useSearchParams();
  const get = (k, d = '') => sp.get(k) ?? d;
  const set = (k, v) => { const n = new URLSearchParams(sp); v === '' || v == null ? n.delete(k) : n.set(k, v); if (k !== 'page') n.delete('page'); setSp(n); };
  const cats = useAsync(productService.categories, []);
  const sort = get('sort', 'popularity');
  const params = { q: get('q') || undefined, categoryId: get('categoryId') || undefined, sort, onOffer: get('onOffer') || undefined, page: Number(get('page', 0)), size: 15 };
  const { data, loading, error } = useAsync(() => productService.list(params), [sp.toString()]);
  const catName = cats.data?.find((c) => String(c.id) === get('categoryId'))?.name;
  const title = get('q') ? `Results for "${get('q')}"` : get('onOffer') ? 'Special offers' : catName || 'All products';

  return (
    <>
      <div className="crumbs"><Link to="/">Home</Link> › <Link to="/products">Shop</Link>{catName && <> › {catName}</>}</div>

      <div className="cat-strip">
        <button className={`cat-chip ${!get('categoryId') && !get('onOffer') ? 'on' : ''}`} onClick={() => setSp({})}>All</button>
        <button className={`cat-chip ${get('onOffer') ? 'on' : ''}`} onClick={() => set('onOffer', get('onOffer') ? '' : 'true')}>🔥 Offers</button>
        {cats.data?.map((c) => <button key={c.id} className={`cat-chip ${get('categoryId') === String(c.id) ? 'on' : ''}`} onClick={() => set('categoryId', get('categoryId') === String(c.id) ? '' : c.id)}>{c.name}</button>)}
      </div>

      <div className="row between" style={{ margin: '6px 0 0' }}>
        <h2 style={{ margin: 0, fontSize: '1.2rem' }}>{title} {data && <span className="muted" style={{ fontSize: '.9rem', fontWeight: 400 }}>({data.totalElements} items)</span>}</h2>
      </div>
      <div className="sortbar"><b>Sort By</b>{SORTS.map(([k, l]) => <button key={k} className={sort === k ? 'on' : ''} onClick={() => set('sort', k)}>{l}</button>)}</div>

      {loading ? <ProductSkeletons n={10} /> : error ? <div className="empty card">Could not load products: {error}</div>
        : !data.content.length ? <div className="empty card"><h3>No products found</h3><p>Try another category or search term.</p><button className="btn" onClick={() => setSp({})}>Clear search</button></div>
        : <div className="grid grid-products stagger" key={sp.toString()}>{data.content.map((p) => <ProductCard key={p.id} p={p} />)}</div>}

      {data && data.totalPages > 1 && (
        <div className="row" style={{ justifyContent: 'center', marginTop: 28 }}>
          <button className="btn btn-outline btn-sm" disabled={data.page === 0} onClick={() => { set('page', data.page - 1); window.scrollTo({ top: 0, behavior: 'smooth' }); }}>← Previous</button>
          <span className="muted">Page {data.page + 1} of {data.totalPages}</span>
          <button className="btn btn-outline btn-sm" disabled={data.page + 1 >= data.totalPages} onClick={() => { set('page', data.page + 1); window.scrollTo({ top: 0, behavior: 'smooth' }); }}>Next →</button>
        </div>)}
    </>
  );
}
