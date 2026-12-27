import { FormEvent, useEffect, useState } from 'react';
import { api } from '../api';
import type { ServiceItem } from '../types';

const blank = { name: '', description: '', durationMinutes: 30, price: null as number | null, active: true };

export default function AdminServicesPage() {
  const token = localStorage.getItem('veloraAdminToken') || '';
  const [services, setServices] = useState<ServiceItem[]>([]);
  const [form, setForm] = useState(blank);
  const [editingId, setEditingId] = useState<number | null>(null);
  const [error, setError] = useState('');

  const load = () => api.getAdminServices(token).then(setServices).catch((e: Error) => setError(e.message));
  useEffect(() => {
    load();
  }, [token]);

  const submit = async (event: FormEvent) => {
    event.preventDefault();
    setError('');
    try {
      if (editingId) await api.updateService(token, editingId, form);
      else await api.createService(token, form);
      setForm(blank); setEditingId(null); load();
    } catch (e) { setError((e as Error).message); }
  };

  const edit = (service: ServiceItem) => {
    setEditingId(service.id);
    setForm({ name: service.name, description: service.description, durationMinutes: service.durationMinutes, price: service.price, active: service.active });
  };

  const remove = async (id: number) => {
    if (!confirm('Deactivate this service? It will disappear from public booking but remain in admin history.')) return;
    try { await api.deleteService(token, id); load(); } catch (e) { setError((e as Error).message); }
  };

  return (
    <div>
      <div className="admin-page-header"><div><span className="eyebrow">Services</span><h1>Manage bookable services.</h1></div></div>
      {error && <div className="alert alert-error">{error}</div>}
      <div className="admin-two-column">
        <form className="admin-form admin-panel" onSubmit={submit}>
          <h2>{editingId ? 'Edit service' : 'Add service'}</h2>
          <label>Name<input value={form.name} onChange={(e) => setForm({ ...form, name: e.target.value })} required /></label>
          <label>Description<textarea rows={3} value={form.description} onChange={(e) => setForm({ ...form, description: e.target.value })} /></label>
          <div className="two-column"><label>Duration (minutes)<input type="number" min="15" step="5" value={form.durationMinutes} onChange={(e) => setForm({ ...form, durationMinutes: Number(e.target.value) })} required /></label><label>Price (LKR, optional)<input type="number" min="0" step="1" value={form.price ?? ''} onChange={(e) => setForm({ ...form, price: e.target.value === '' ? null : Number(e.target.value) })} /></label></div>
          <label className="checkbox"><input type="checkbox" checked={form.active} onChange={(e) => setForm({ ...form, active: e.target.checked })} /> Available for booking</label>
          <div className="inline-actions"><button className="button" type="submit">{editingId ? 'Save changes' : 'Add service'}</button>{editingId && <button type="button" className="button button-ghost" onClick={() => { setEditingId(null); setForm(blank); }}>Cancel</button>}</div>
        </form>
        <section className="admin-panel">
          <h2>Current services</h2>
          <div className="catalog-list">
            {services.map((service) => <article key={service.id}><div><strong>{service.name}</strong><span>{service.durationMinutes} min · {service.price == null ? 'Price not set' : `LKR ${service.price.toLocaleString()}`} · {service.active ? 'Active' : 'Hidden'}</span></div><div className="inline-actions"><button className="text-button" onClick={() => edit(service)}>Edit</button><button className="text-button danger" onClick={() => remove(service.id)}>Deactivate</button></div></article>)}
          </div>
        </section>
      </div>
    </div>
  );
}
