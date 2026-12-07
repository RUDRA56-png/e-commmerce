import { Outlet } from 'react-router-dom';

export default function AuthLayout() {
  return (
    <div className="unimart-auth">
      <div className="unimart-blobs" aria-hidden="true" />
      <Outlet />
    </div>
  );
}
