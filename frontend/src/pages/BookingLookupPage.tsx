import { FormEvent, useState } from 'react';
import { api } from '../api';
import type { Appointment } from '../types';

const CANCELLABLE_STATUSES = ['BOOKED', 'CONFIRMED'];

export default function BookingLookupPage() {
  const [reference, setReference] = useState('');
  const [email, setEmail] = useState('');
  const [appointment, setAppointment] = useState<Appointment | null>(null);
  const [error, setError] = useState('');
  const [notice, setNotice] = useState('');
  const [busy, setBusy] = useState(false);

  const submit = async (event: FormEvent) => {
    event.preventDefault();
    setError('');
    setNotice('');
    setAppointment(null);
    setBusy(true);
    try {
      setAppointment(await api.lookupAppointment(reference.trim(), email.trim()));
    } catch (e) {
      setError((e as Error).message);
    } finally {
      setBusy(false);
    }
  };

  const cancel = async () => {
    if (!appointment) return;
    if (!window.confirm(`Cancel booking ${appointment.referenceCode}? This cannot be undone online.`)) return;
    setError('');
    setNotice('');
    setBusy(true);
    try {
      setAppointment(await api.cancelAppointment(appointment.referenceCode, email.trim()));
      setNotice('Your appointment has been cancelled. The time slot is now available again.');
    } catch (e) {
      setError((e as Error).message);
    } finally {
      setBusy(false);
    }
  };

  return (
    <section className="section page-width narrow">
      <div className="section-heading">
        <span className="eyebrow">My booking</span>
        <h1>Check the latest appointment status.</h1>
      </div>
      <form className="lookup-card" onSubmit={submit}>
        <label>Booking reference<input value={reference} onChange={(e) => setReference(e.target.value.toUpperCase())} placeholder="VEL-ABC123" required /></label>
        <label>Email address<input type="email" value={email} onChange={(e) => setEmail(e.target.value)} placeholder="you@example.com" required /></label>
        <button className="button" type="submit" disabled={busy}>{busy ? 'Working...' : 'Find booking'}</button>
      </form>
      {error && <div className="alert alert-error top-gap">{error}</div>}
      {notice && <div className="alert alert-success top-gap">{notice}</div>}
      {appointment && (
        <div className="appointment-result top-gap">
          <div><span className="eyebrow">{appointment.referenceCode}</span><h2>{appointment.serviceName}</h2></div>
          <span className={`status-pill status-${appointment.status.toLowerCase()}`}>{appointment.status.replace(/_/g, ' ')}</span>
          <dl className="booking-details">
            <div><dt>Date</dt><dd>{appointment.appointmentDate}</dd></div>
            <div><dt>Time</dt><dd>{appointment.startTime.slice(0, 5)}</dd></div>
            <div><dt>Professional</dt><dd>{appointment.staffName}</dd></div>
            <div><dt>Name</dt><dd>{appointment.customerName}</dd></div>
          </dl>
          {CANCELLABLE_STATUSES.includes(appointment.status) && (
            <button className="button button-ghost button-small" type="button" onClick={cancel} disabled={busy}>
              Cancel this appointment
            </button>
          )}
        </div>
      )}
    </section>
  );
}
