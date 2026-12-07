import { Link } from 'react-router-dom';
import { imgUrl } from '../utils/format';
export default function CategoryCard({ c }) {
  return <Link to={`/products?categoryId=${c.id}`}><div className="card category-card">
    {c.imageUrl && <img src={imgUrl(c.imageUrl)} alt="" style={{ width: '100%', height: 90, objectFit: 'cover', borderRadius: 8, marginBottom: 8 }} />}{c.name}</div></Link>;
}
