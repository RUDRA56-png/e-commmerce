import { useState, useEffect } from 'react';
import { Outlet, useLocation } from 'react-router-dom';
import Sidebar from '../components/Sidebar';
import Navbar from '../components/Navbar';
import Footer from '../components/Footer';
import BottomNav from '../components/BottomNav';
import ChatWidget from '../components/ChatWidget';
import SandboxPayModal from '../components/SandboxPayModal';

const items = [['/', 'Home', 'home', true], ['/products', 'Categories', 'grid'], ['/orders', 'Orders', 'receipt'], ['/wishlist', 'Wishlist', 'heart'], ['/cart', 'Cart', 'cart'], ['/profile', 'Account', 'user']];

export default function CustomerLayout() {
  const [open, setOpen] = useState(false); const { pathname } = useLocation();
  useEffect(() => setOpen(false), [pathname]);
  return (
    <div className="store">
      <Sidebar items={items} open={open} onClose={() => setOpen(false)} />
      <Navbar onMenu={() => setOpen(true)} />
      <main className="content" key={pathname}><div className="page-anim"><Outlet /></div></main>
      <Footer />
      <BottomNav />
      <ChatWidget />
      <SandboxPayModal />
    </div>
  );
}
