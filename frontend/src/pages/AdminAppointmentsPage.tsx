import { useEffect, useMemo, useState } from 'react';
import { api } from '../api';
import type { Appointment, AppointmentStatus } from '../types';

const statuses: AppointmentStatus[] = ['BOOKED', 'CONFIRMED', 'IN_PROGRESS', 'COMPLETED', 'CANCELLED', 'NO_SHOW'];

export default function AdminAppointmentsPage() {
  const token = localStorage.getItem('veloraAdminToken') || '';
  const [appointments, setAppointments] = useState<Appointment[]>([]);
  const [statusFilter, setStatusFilter] = useState('ALL');
  const [dateFilter, setDateFilter] = useState('');
  const [error, setError] = useState('');

  const load = () => api.getAdminAppointments(token).then(setAppointments).catch((e: Error) => setError(e.message));
  useEffect(() => {
    load();
  }, [token]);

  const filtered = useMemo(() => appointments.filter((a) =>
    (statusFilter === 'ALL' || a.status === statusFilter) && (!dateFilter || a.appointmentDate === dateFilter)
  ), [appointments, statusFilter, dateFilter]);

  const updateStatus = async (appointment: Appointment, status: AppointmentStatus) => {
    setError('');
    try {
      const updated = await api.updateAppointmentStatus(token, appointment.id, status);
      setAppointments((current) => current.map((a) => a.id === updated.id ? updated : a));
    } catch (e) {
      setError((e as Error).message);
    }
  };

  return (
    <div>
      <div className="admin-page-header"><div><span className="eyebrow">Appointments</span><h1>Run the salon day from one queue.</h1></div></div>
      {error && <div className="alert alert-error">{error}</div>}
      <div className="filter-bar">
        <label>Status<select value={statusFilter} onChange={(e) => setStatusFilter(e.target.value)}><option value="ALL">All statuses</option>{statuses.map((s) => <option key={s}>{s}</option>)}</select></label>
        <label>Date<input type="date" value={dateFilter} onChange={(e) => setDateFilter(e.target.value)} /></label>
        <button className="button button-ghost" onClick={() => { setStatusFilter('ALL'); setDateFilter(''); }}>Clear filters</button>
      </div>
      <div className="admin-table-wrap">
        <table className="admin-table">
          <thead><tr><th>Date / time</th><th>Customer</th><th>Service</th><th>Professional</th><th>Reference</th><th>Status</th></tr></thead>
          <tbody>
            {filtered.map((a) => (
              <tr key={a.id}>
                <td><strong>{a.appointmentDate}</strong><small>{a.startTime.slice(0, 5)}–{a.endTime.slice(0, 5)}</small></td>
                <td><strong>{a.customerName}</strong><small>{a.email}</small></td>
                <td>{a.serviceName}</td>
                <td>{a.staffName}</td>
                <td><code>{a.referenceCode}</code></td>
                <td><select value={a.status} onChange={(e) => updateStatus(a, e.target.value as AppointmentStatus)}>{statuses.map((s) => <option key={s}>{s}</option>)}</select></td>
              </tr>
            ))}
          </tbody>
        </table>
        {filtered.length === 0 && <p className="empty-state">No appointments match these filters.</p>}
      </div>
    </div>
  );
}
