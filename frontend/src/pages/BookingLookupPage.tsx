import { FormEvent, useState } from 'react';
import { api } from '../api';
import type { Appointment } from '../types';

export default function BookingLookupPage() {
  const [reference, setReference] = useState('');
  const [phone, setPhone] = useState('');
  const [appointment, setAppointment] = useState<Appointment | null>(null);
  const [error, setError] = useState('');

  const submit = async (event: FormEvent) => {
    event.preventDefault();
    setError('');
    setAppointment(null);
    try {
      setAppointment(await api.lookupAppointment(reference.trim(), phone.trim()));
    } catch (e) {
      setError((e as Error).message);
    }
  };

  return (
    <section className="section page-width narrow">
      <div className="section-heading">
        <span className="eyebrow">My booking</span>
        <h1>Check the latest appointment status.</h1>
      </div>
      <form className="lookup-card" onSubmit={submit}>
        <label>Booking reference<input value={reference} onChange={(e) => setReference(e.target.value.toUpperCase())} placeholder="MAX-ABC123" required /></label>
        <label>Phone number<input value={phone} onChange={(e) => setPhone(e.target.value)} required /></label>
        <button className="button" type="submit">Find booking</button>
      </form>
      {error && <div className="alert alert-error top-gap">{error}</div>}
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
        </div>
      )}
    </section>
  );
}
