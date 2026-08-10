import { Navigate, Route, Routes } from 'react-router-dom';
import Layout from './components/Layout';
import AdminGuard from './components/AdminGuard';
import HomePage from './pages/HomePage';
import ServicesPage from './pages/ServicesPage';
import BookPage from './pages/BookPage';
import BookingLookupPage from './pages/BookingLookupPage';
import AdminLoginPage from './pages/AdminLoginPage';
import AdminShell from './pages/AdminShell';
import AdminDashboardPage from './pages/AdminDashboardPage';
import AdminAppointmentsPage from './pages/AdminAppointmentsPage';
import AdminServicesPage from './pages/AdminServicesPage';
import AdminStaffPage from './pages/AdminStaffPage';

export default function App() {
  return (
    <Routes>
      <Route element={<Layout />}>
        <Route path="/" element={<HomePage />} />
        <Route path="/services" element={<ServicesPage />} />
        <Route path="/book" element={<BookPage />} />
        <Route path="/booking" element={<BookingLookupPage />} />
      </Route>
      <Route path="/admin/login" element={<AdminLoginPage />} />
      <Route element={<AdminGuard />}>
        <Route element={<AdminShell />}>
          <Route path="/admin" element={<AdminDashboardPage />} />
          <Route path="/admin/appointments" element={<AdminAppointmentsPage />} />
          <Route path="/admin/services" element={<AdminServicesPage />} />
          <Route path="/admin/staff" element={<AdminStaffPage />} />
        </Route>
      </Route>
      <Route path="*" element={<Navigate to="/" replace />} />
    </Routes>
  );
}
