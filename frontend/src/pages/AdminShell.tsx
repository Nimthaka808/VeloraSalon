import { Outlet } from 'react-router-dom';
import AdminNav from '../components/AdminNav';

export default function AdminShell() {
  return (
    <div className="admin-shell">
      <AdminNav />
      <main className="admin-content"><Outlet /></main>
    </div>
  );
}
