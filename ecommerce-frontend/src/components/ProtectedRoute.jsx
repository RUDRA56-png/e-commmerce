import { Navigate, useLocation } from 'react-router-dom';
import { useAuth } from '../context/AuthContext';

/** <ProtectedRoute admin> also requires ROLE_ADMIN. (The backend enforces this too - this is only UX.) */
export default function ProtectedRoute({ children, admin = false }) {
  const { user, isAdmin } = useAuth();
  const loc = useLocation();
  if (!user) return <Navigate to={admin ? '/admin/login' : '/login'} state={{ from: loc.pathname }} replace />;
  if (admin && !isAdmin) return <Navigate to="/admin/login" replace />;
  return children;
}
