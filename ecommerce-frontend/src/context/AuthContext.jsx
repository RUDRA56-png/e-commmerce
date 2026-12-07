import { createContext, useContext, useState, useCallback } from 'react';
import { authService } from '../services/authService';

const Ctx = createContext(null);
export const useAuth = () => useContext(Ctx);

export function AuthProvider({ children }) {
  const [user, setUser] = useState(() => { try { return JSON.parse(localStorage.getItem('user')); } catch { return null; } });

  const persist = (u) => { setUser(u); localStorage.setItem('user', JSON.stringify(u)); };

  const login = useCallback(async (email, password) => {
    const res = await authService.login({ email, password });
    localStorage.setItem('token', res.token); persist(res.user);
    return res.user;
  }, []);

  const adminLogin = useCallback(async (email, password) => {
    const res = await authService.adminLogin({ email, password });
    localStorage.setItem('token', res.token); persist(res.user);
    return res.user;
  }, []);

  const logout = useCallback(async () => {
    await authService.logout();
    localStorage.removeItem('token'); localStorage.removeItem('user'); setUser(null);
  }, []);

  const isAdmin = !!user?.roles?.includes('ROLE_ADMIN');
  return <Ctx.Provider value={{ user, isAdmin, login, adminLogin, logout, updateUser: persist }}>{children}</Ctx.Provider>;
}
