import { FormEvent, useEffect, useState } from 'react';
import { api } from '../api';
import type { StaffMember } from '../types';

const blank = { name: '', title: 'Stylist', active: true };

export default function AdminStaffPage() {
  const token = localStorage.getItem('veloraAdminToken') || '';
  const [staff, setStaff] = useState<StaffMember[]>([]);
  const [form, setForm] = useState(blank);
  const [editingId, setEditingId] = useState<number | null>(null);
  const [error, setError] = useState('');

  const load = () => api.getAdminStaff(token).then(setStaff).catch((e: Error) => setError(e.message));
  useEffect(() => {
    load();
  }, [token]);

  const submit = async (event: FormEvent) => {
    event.preventDefault();
    try {
      if (editingId) await api.updateStaff(token, editingId, form);
      else await api.createStaff(token, form);
      setEditingId(null); setForm(blank); load();
    } catch (e) { setError((e as Error).message); }
  };

  return (
    <div>
      <div className="admin-page-header"><div><span className="eyebrow">Staff</span><h1>Control who can receive bookings.</h1></div></div>
      {error && <div className="alert alert-error">{error}</div>}
      <div className="admin-two-column">
        <form className="admin-form admin-panel" onSubmit={submit}>
          <h2>{editingId ? 'Edit professional' : 'Add professional'}</h2>
          <label>Name<input value={form.name} onChange={(e) => setForm({ ...form, name: e.target.value })} required /></label>
          <label>Title<input value={form.title} onChange={(e) => setForm({ ...form, title: e.target.value })} required /></label>
          <label className="checkbox"><input type="checkbox" checked={form.active} onChange={(e) => setForm({ ...form, active: e.target.checked })} /> Accepting bookings</label>
          <div className="inline-actions"><button className="button" type="submit">{editingId ? 'Save changes' : 'Add professional'}</button>{editingId && <button className="button button-ghost" type="button" onClick={() => { setEditingId(null); setForm(blank); }}>Cancel</button>}</div>
        </form>
        <section className="admin-panel">
          <h2>Team</h2>
          <div className="catalog-list">
            {staff.map((member) => <article key={member.id}><div><strong>{member.name}</strong><span>{member.title} · {member.active ? 'Accepting bookings' : 'Inactive'}</span></div><button className="text-button" onClick={() => { setEditingId(member.id); setForm({ name: member.name, title: member.title, active: member.active }); }}>Edit</button></article>)}
          </div>
          <p className="muted top-gap">New staff receive a default demo schedule of 9:00–18:00 every day. Replace this after speaking with the business.</p>
        </section>
      </div>
    </div>
  );
}
