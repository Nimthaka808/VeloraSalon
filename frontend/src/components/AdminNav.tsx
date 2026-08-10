import { NavLink, useNavigate } from 'react-router-dom';
import { api } from '../api';
import { business } from '../business';

export default function AdminNav() {
  const navigate = useNavigate();

  const logout = async () => {
    const token = localStorage.getItem('maxSalonAdminToken');
    try {
      if (token) await api.adminLogout(token);
    } catch {
      // Local logout still proceeds if the backend is unavailable.
    }
    localStorage.removeItem('maxSalonAdminToken');
    localStorage.removeItem('maxSalonAdminName');
    navigate('/admin/login');
  };

  return (
    <aside className="admin-nav">
      <div className="admin-brand">
        <img src={business.logoImage} alt="Max Salon logo" />
        <div>
          <span className="eyebrow">Operations</span>
          <h2>Max Salon Admin</h2>
        </div>
      </div>
      <nav>
        <NavLink to="/admin">Dashboard</NavLink>
        <NavLink to="/admin/appointments">Appointments</NavLink>
        <NavLink to="/admin/services">Services</NavLink>
        <NavLink to="/admin/staff">Staff</NavLink>
      </nav>
      <button className="button button-ghost" onClick={logout}>Log out</button>
    </aside>
  );
}
