import { FormEvent, useEffect, useMemo, useState } from 'react';
import { useSearchParams } from 'react-router-dom';
import { api } from '../api';
import type { Appointment, AvailabilitySlot, ServiceItem, StaffMember } from '../types';

const today = new Date().toISOString().split('T')[0];

export default function BookPage() {
  const [searchParams] = useSearchParams();
  const [services, setServices] = useState<ServiceItem[]>([]);
  const [staff, setStaff] = useState<StaffMember[]>([]);
  const [serviceId, setServiceId] = useState(searchParams.get('service') || '');
  const [staffId, setStaffId] = useState('');
  const [date, setDate] = useState(today);
  const [slots, setSlots] = useState<AvailabilitySlot[]>([]);
  const [selectedSlot, setSelectedSlot] = useState<AvailabilitySlot | null>(null);
  const [loadingSlots, setLoadingSlots] = useState(false);
  const [customerName, setCustomerName] = useState('');
  const [email, setEmail] = useState('');
  const [notes, setNotes] = useState('');
  const [error, setError] = useState('');
  const [submitting, setSubmitting] = useState(false);
  const [created, setCreated] = useState<Appointment | null>(null);

  useEffect(() => {
    Promise.all([api.getServices(), api.getStaff()])
      .then(([serviceData, staffData]) => {
        setServices(serviceData);
        setStaff(staffData);
      })
      .catch((e: Error) => setError(e.message));
  }, []);

  useEffect(() => {
    setSelectedSlot(null);
    if (!serviceId || !date) {
      setSlots([]);
      return;
    }
    setLoadingSlots(true);
    setError('');
    api.getAvailability(Number(serviceId), date, staffId ? Number(staffId) : undefined)
      .then(setSlots)
      .catch((e: Error) => {
        setSlots([]);
        setError(e.message);
      })
      .finally(() => setLoadingSlots(false));
  }, [serviceId, staffId, date]);

  const selectedService = useMemo(
    () => services.find((service) => service.id === Number(serviceId)),
    [services, serviceId],
  );

  const submit = async (event: FormEvent) => {
    event.preventDefault();
    if (!serviceId || !selectedSlot) {
      setError('Choose a service and an available time slot first.');
      return;
    }
    setError('');
    setSubmitting(true);
    try {
      const result = await api.createAppointment({
        serviceId: Number(serviceId),
        staffId: selectedSlot.staffId,
        appointmentDate: date,
        startTime: selectedSlot.startTime,
        customerName,
        email,
        notes: notes || undefined,
      });
      setCreated(result);
    } catch (e) {
      setError((e as Error).message);
    } finally {
      setSubmitting(false);
    }
  };

  if (created) {
    return (
      <section className="section page-width narrow">
        <div className="success-card">
          <span className="success-icon">✓</span>
          <span className="eyebrow">Appointment booked</span>
          <h1>You're booked for {created.serviceName}.</h1>
          <p>A confirmation email has been sent to <strong>{created.email}</strong>. Keep this reference to view or cancel your booking.</p>
          <div className="booking-reference">{created.referenceCode}</div>
          <dl className="booking-details">
            <div><dt>Date</dt><dd>{created.appointmentDate}</dd></div>
            <div><dt>Time</dt><dd>{created.startTime.slice(0, 5)} – {created.endTime.slice(0, 5)}</dd></div>
            <div><dt>Professional</dt><dd>{created.staffName}</dd></div>
            <div><dt>Status</dt><dd>{created.status.replace(/_/g, ' ')}</dd></div>
          </dl>
        </div>
      </section>
    );
  }

  return (
    <section className="section page-width booking-layout">
      <div className="booking-intro">
        <span className="eyebrow">Appointment booking</span>
        <h1>Pick a service, an available time, and you're done.</h1>
        <p>Availability is generated from staff schedules and existing non-cancelled appointments, so the same person cannot be double-booked.</p>
        {selectedService && (
          <div className="selected-summary">
            <span>Selected service</span>
            <strong>{selectedService.name}</strong>
            <small>{selectedService.durationMinutes} minutes</small>
          </div>
        )}
      </div>

      <form className="booking-form" onSubmit={submit}>
        {error && <div className="alert alert-error">{error}</div>}
        <div className="form-section">
          <div className="form-section-title"><span>1</span><div><strong>Service & professional</strong><small>Choose what you need.</small></div></div>
          <label>
            Service
            <select value={serviceId} onChange={(e) => setServiceId(e.target.value)} required>
              <option value="">Select a service</option>
              {services.map((service) => <option key={service.id} value={service.id}>{service.name} · {service.durationMinutes} min</option>)}
            </select>
          </label>
          <label>
            Professional
            <select value={staffId} onChange={(e) => setStaffId(e.target.value)}>
              <option value="">Any available professional</option>
              {staff.map((member) => <option key={member.id} value={member.id}>{member.name} · {member.title}</option>)}
            </select>
          </label>
        </div>

        <div className="form-section">
          <div className="form-section-title"><span>2</span><div><strong>Date & time</strong><small>Only genuinely available slots are shown.</small></div></div>
          <label>
            Date
            <input type="date" min={today} value={date} onChange={(e) => setDate(e.target.value)} required />
          </label>
          <div>
            <span className="field-label">Available times</span>
            {loadingSlots ? <p className="muted">Checking availability…</p> : (
              <div className="slot-grid">
                {slots.map((slot) => (
                  <button
                    type="button"
                    key={`${slot.staffId}-${slot.startTime}`}
                    className={`slot ${selectedSlot?.staffId === slot.staffId && selectedSlot?.startTime === slot.startTime ? 'selected' : ''}`}
                    onClick={() => setSelectedSlot(slot)}
                  >
                    <strong>{slot.startTime.slice(0, 5)}</strong>
                    <small>{slot.staffName}</small>
                  </button>
                ))}
                {!loadingSlots && serviceId && slots.length === 0 && <p className="muted">No available slots for this date.</p>}
              </div>
            )}
          </div>
        </div>

        <div className="form-section">
          <div className="form-section-title"><span>3</span><div><strong>Your details</strong><small>We'll use your email for the booking confirmation and lookup.</small></div></div>
          <label>Name<input value={customerName} onChange={(e) => setCustomerName(e.target.value)} required minLength={2} maxLength={120} /></label>
          <label>Email<input type="email" value={email} onChange={(e) => setEmail(e.target.value)} required maxLength={160} placeholder="you@example.com" /></label>
          <label>Notes (optional)<textarea value={notes} onChange={(e) => setNotes(e.target.value)} rows={3} maxLength={500} placeholder="Anything the salon should know?" /></label>
        </div>

        <button className="button button-full" type="submit" disabled={!selectedSlot || submitting}>
          {submitting ? 'Booking...' : 'Confirm appointment'}
        </button>
      </form>
    </section>
  );
}
