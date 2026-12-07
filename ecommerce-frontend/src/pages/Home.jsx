import { Link } from 'react-router-dom';
import useAsync from '../hooks/useAsync';
import { productService } from '../services/productService';
import ProductCard from '../components/ProductCard';
import { ProductSkeletons } from '../components/Loader';
import Reveal from '../components/Reveal';
import Icon from '../components/Icon';
import { imgUrl } from '../utils/format';

const DEMO_DEALS = [
  { id: 'demo-1', name: 'iPhone 15 128GB', price: 999, finalPrice: 599, discountPrice: 599, images: ['https://images.unsplash.com/photo-1695048133142-1a20484d2569?w=500&q=80'], rating: 4.8, ratingCount: 10000, inStock: true },
  { id: 'demo-2', name: 'AirPods Pro (2nd Gen)', price: 249, finalPrice: 249, images: ['https://images.unsplash.com/photo-1600294037681-c80b4cb5b434?w=500&q=80'], rating: 4.7, ratingCount: 8000, inStock: true },
  { id: 'demo-3', name: 'Galaxy Watch6 Classic', price: 399, finalPrice: 299, discountPrice: 299, images: ['https://images.unsplash.com/photo-1579586337278-3befd40fd17a?w=500&q=80'], rating: 4.6, ratingCount: 5000, inStock: true },
  { id: 'demo-4', name: 'Nike Air Max 270', price: 185, finalPrice: 129, discountPrice: 129, images: ['https://images.unsplash.com/photo-1542291026-7eec264c27ff?w=500&q=80'], rating: 4.7, ratingCount: 10000, inStock: true },
  { id: 'demo-5', name: 'Sony WH-1000XM5', price: 449, finalPrice: 349, discountPrice: 349, images: ['https://images.unsplash.com/photo-1546435770-a3e426bf472b?w=500&q=80'], rating: 4.8, ratingCount: 7000, inStock: true },
];

const CAT_VISUALS = [
  { key: 'electronics', match: /electron|phone|laptop|tech/i, img: 'https://images.unsplash.com/photo-1496181133206-80ce9b88a853?w=300&q=80', label: 'Electronics' },
  { key: 'fashion', match: /fashion|cloth|apparel|wear/i, img: 'https://images.unsplash.com/photo-1556821840-3a63f95609a7?w=300&q=80', label: 'Fashion' },
  { key: 'home', match: /home|living|furniture|decor/i, img: 'https://images.unsplash.com/photo-1555041469-a586c61ea9bc?w=300&q=80', label: 'Home & Living' },
  { key: 'beauty', match: /beauty|personal|care|cosmetic/i, img: 'https://images.unsplash.com/photo-1596462502278-27bfdc403348?w=300&q=80', label: 'Beauty' },
  { key: 'sports', match: /sport|fitness|outdoor/i, img: 'https://images.unsplash.com/photo-1519861531473-9200262188bf?w=300&q=80', label: 'Sports' },
  { key: 'toys', match: /toy|game|kid/i, img: 'https://images.unsplash.com/photo-1558060370-d644479cb6f7?w=300&q=80', label: 'Toys & Games' },
  { key: 'groceries', match: /groc|food|kitchen/i, img: 'https://images.unsplash.com/photo-1542838132-92c53300491e?w=300&q=80', label: 'Groceries' },
];

function visualFor(name, i) {
  return CAT_VISUALS.find((v) => v.match.test(name || '')) || CAT_VISUALS[i % CAT_VISUALS.length];
}

function ShopByCategory({ cats }) {
  const items = (cats?.length ? cats : CAT_VISUALS.map((v, i) => ({ id: `f-${i}`, name: v.label }))).slice(0, 7);
  return (
    <section className="shop-cats">
      <div className="section-title"><h2>Shop by Category</h2><Link to="/products">View All</Link></div>
      <div className="cat-circles">
        {items.map((c, i) => {
          const v = visualFor(c.name, i);
          return (
            <Link key={c.id} to={String(c.id).startsWith('f-') ? '/products' : `/products?categoryId=${c.id}`} className="cat-circle">
              <span className="cat-photo"><img src={c.imageUrl ? imgUrl(c.imageUrl) : v.img} alt="" /></span>
              <span>{c.name}</span>
            </Link>
          );
        })}
        <Link to="/products" className="cat-circle">
          <span className="cat-photo more"><Icon name="plus" size={28} /></span>
          <span>More</span>
        </Link>
      </div>
    </section>
  );
}

function MobileCats({ cats }) {
  const items = (cats?.length ? cats : CAT_VISUALS.map((v, i) => ({ id: `f-${i}`, name: v.label }))).slice(0, 4);
  return (
    <section className="shop-cats mobile-cats">
      <div className="section-title"><h2>Categories</h2><Link to="/products">View All</Link></div>
      <div className="cat-circles">
        {items.map((c, i) => {
          const v = visualFor(c.name, i);
          return (
            <Link key={c.id} to={String(c.id).startsWith('f-') ? '/products' : `/products?categoryId=${c.id}`} className="cat-circle">
              <span className="cat-photo"><img src={c.imageUrl ? imgUrl(c.imageUrl) : v.img} alt="" /></span>
              <span>{c.name.split(' ')[0]}</span>
            </Link>
          );
        })}
      </div>
    </section>
  );
}

export default function Home() {
  const cats = useAsync(productService.categories, []);
  const best = useAsync(() => productService.list({ size: 10, sort: 'popularity' }), []);
  const list = (best.data?.content?.length ? best.data.content : DEMO_DEALS);
  return (
    <>
      <section className="sale-hero home-rise">
        <div className="sale-copy">
          <h1>Summer <span>Sale</span></h1>
          <p className="sale-off">Up to <b>60% OFF</b></p>
          <p className="sale-sub">On Fashion, Electronics & More!</p>
          <Link to="/products?onOffer=true" className="sale-cta">Shop the Sale <span>→</span></Link>
          <Link to="/products?onOffer=true" className="sale-cta-btn">Shop Now →</Link>
        </div>
        <div className="sale-art" aria-hidden="true">
          <span className="blob yellow" />
          <span className="blob blue" />
          <span className="blob purple" />
          <img className="art-shoe" src="https://images.unsplash.com/photo-1542291026-7eec264c27ff?auto=format&fit=crop&w=700&q=80" alt="" />
          <img className="art-buds" src="https://images.unsplash.com/photo-1600294037681-c80b4cb5b434?auto=format&fit=crop&w=400&q=80" alt="" />
          <img className="art-watch" src="https://images.unsplash.com/photo-1434493789847-2f02dc6ca35d?auto=format&fit=crop&w=400&q=80" alt="" />
        </div>
      </section>

      <ul className="trust-row">
        <li><Icon name="box" size={18} /><span><b>Free delivery</b><small>On orders over ₹500</small></span></li>
        <li><Icon name="card" size={18} /><span><b>Secure checkout</b><small>UPI, cards, net banking, COD</small></span></li>
        <li><Icon name="receipt" size={18} /><span><b>Easy returns</b><small>7-day hassle-free window</small></span></li>
        <li><Icon name="headphones" size={18} /><span><b>Help on chat</b><small>Unimart assistant, anytime</small></span></li>
      </ul>

      <ShopByCategory cats={cats.data} />
      <MobileCats cats={cats.data} />

      <Reveal>
        <div className="section-title"><h2>Best Deals for You</h2><Link to="/products?sort=popularity">View All</Link></div>
        {best.loading ? <ProductSkeletons n={5} /> : list.length
          ? <div className="deal-grid">{list.slice(0, 5).map((p) => <ProductCard key={p.id} p={p} />)}</div>
          : <div className="empty card">No products yet. Add some from the admin dashboard.</div>}
      </Reveal>

      <div className="promo-pair">
        <Link to="/products?q=smart" className="promo-banner smart">
          <div>
            <h3>Smart Living<br />Starts Here</h3>
            <p>Make your home smarter with Unimart</p>
            <span>Explore More →</span>
          </div>
          <img src="https://images.unsplash.com/photo-1543512214-318c7553f230?w=500&q=80" alt="Smart speaker" />
        </Link>
        <Link to="/products?q=beauty" className="promo-banner beauty">
          <div>
            <h3>Beauty<br />That Inspires</h3>
            <p>Glow brighter every day</p>
            <span>Shop Beauty →</span>
          </div>
          <img src="https://images.unsplash.com/photo-1541643600914-78b084683601?w=500&q=80" alt="Perfume" />
        </Link>
      </div>
    </>
  );
}
