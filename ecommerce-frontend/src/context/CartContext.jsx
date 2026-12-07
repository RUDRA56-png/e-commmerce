import { createContext, useContext, useState, useEffect, useCallback } from 'react';
import toast from 'react-hot-toast';
import { cartService } from '../services/cartService';
import { productService } from '../services/productService';
import { errMsg } from '../services/api';
import { useAuth } from './AuthContext';

const Ctx = createContext(null);
export const useCart = () => useContext(Ctx);

/** Holds the server-side cart and wishlist ids so every page can show live counts. */
export function CartProvider({ children }) {
  const { user } = useAuth();
  const [cart, setCart] = useState(null);
  const [wishIds, setWishIds] = useState([]);

  const refresh = useCallback(async () => {
    if (!user) { setCart(null); setWishIds([]); return; }
    try {
      const [c, w] = await Promise.all([cartService.get(), productService.wishlist()]);
      setCart(c); setWishIds(w.map((p) => p.id));
    } catch { /* ignore */ }
  }, [user]);
  useEffect(() => { refresh(); }, [refresh]);

  const act = async (fn, okMsg) => {
    try { const c = await fn(); setCart(c); if (okMsg) toast.success(okMsg); return c; }
    catch (e) { toast.error(errMsg(e)); throw e; }
  };

  const toggleWish = async (id) => {
    try {
      const list = wishIds.includes(id) ? await productService.removeWish(id) : await productService.addWish(id);
      setWishIds(list.map((p) => p.id));
    } catch (e) { toast.error(errMsg(e)); }
  };

  const value = {
    cart, wishIds, refresh, toggleWish, setWishIds, itemCount: cart?.itemCount || 0,
    add: (id, q = 1) => act(() => cartService.add(id, q), 'Added to cart').catch(() => {}),
    update: (itemId, q) => act(() => cartService.update(itemId, q)).catch(() => {}),
    remove: (itemId) => act(() => cartService.remove(itemId), 'Removed').catch(() => {}),
    clear: () => act(() => cartService.clear(), 'Cart cleared').catch(() => {}),
    applyCoupon: (code) => act(() => cartService.applyCoupon(code), 'Coupon applied').catch(() => {}),
    removeCoupon: () => act(() => cartService.removeCoupon()).catch(() => {}),
  };
  return <Ctx.Provider value={value}>{children}</Ctx.Provider>;
}
