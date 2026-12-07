import { Link } from 'react-router-dom';
export default function Footer() {
  return (
    <footer className="footer">
      <span>© {new Date().getFullYear()} unimart. All rights reserved.</span>
      <span><Link to="/products">Shop</Link><Link to="/orders">Orders</Link><Link to="/admin/login">Admin</Link></span>
    </footer>
  );
}
