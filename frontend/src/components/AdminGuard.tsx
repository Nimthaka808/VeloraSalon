import { Navigate, Outlet } from 'react-router-dom';

export default function AdminGuard() {
  const token = localStorage.getItem('veloraAdminToken');
  return token ? <Outlet /> : <Navigate to="/admin/login" replace />;
}
