import { useEffect, useMemo, useState } from 'react';
import { Link } from 'react-router-dom';
import { api } from '../api';
import type { Appointment } from '../types';

export default function AdminDashboardPage() {
  const [appointments, setAppointments] = useState<Appointment[]>([]);
  const [error, setError] = useState('');
  const token = localStorage.getItem('maxSalonAdminToken') || '';
  const today = new Date().toISOString().split('T')[0];

  useEffect(() => {
    api.getAdminAppointments(token).then(setAppointments).catch((e: Error) => setError(e.message));
  }, [token]);

  const stats = useMemo(() => ({
    today: appointments.filter((a) => a.appointmentDate === today && !['CANCELLED', 'NO_SHOW'].includes(a.status)).length,
    confirmed: appointments.filter((a) => a.status === 'CONFIRMED').length,
    upcoming: appointments.filter((a) => a.appointmentDate >= today && !['COMPLETED', 'CANCELLED', 'NO_SHOW'].includes(a.status)).length,
    completed: appointments.filter((a) => a.status === 'COMPLETED').length,
  }), [appointments, today]);

  const next = appointments.filter((a) => a.appointmentDate >= today && !['COMPLETED', 'CANCELLED', 'NO_SHOW'].includes(a.status)).slice(0, 5);

  return (
    <div>
      <div className="admin-page-header"><div><span className="eyebrow">Dashboard</span><h1>Good day, {localStorage.getItem('maxSalonAdminName') || 'team'}.</h1></div><Link className="button" to="/admin/appointments">Manage appointments</Link></div>
      {error && <div className="alert alert-error">{error}</div>}
      <div className="stat-grid">
        <article><span>Today's bookings</span><strong>{stats.today}</strong></article>
        <article><span>Confirmed</span><strong>{stats.confirmed}</strong></article>
        <article><span>Upcoming</span><strong>{stats.upcoming}</strong></article>
        <article><span>Completed</span><strong>{stats.completed}</strong></article>
      </div>
      <section className="admin-panel">
        <div className="panel-heading"><div><span className="eyebrow">Next up</span><h2>Upcoming appointments</h2></div></div>
        <div className="appointment-list">
          {next.map((a) => (
            <article key={a.id} className="appointment-row">
              <div className="time-block"><strong>{a.startTime.slice(0, 5)}</strong><span>{a.appointmentDate}</span></div>
              <div><strong>{a.customerName}</strong><span>{a.serviceName} · {a.staffName}</span></div>
              <span className={`status-pill status-${a.status.toLowerCase()}`}>{a.status.replace(/_/g, ' ')}</span>
            </article>
          ))}
          {next.length === 0 && <p className="muted">No upcoming appointments yet.</p>}
        </div>
      </section>
    </div>
  );
}
