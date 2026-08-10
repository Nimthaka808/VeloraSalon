import { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { api } from '../api';
import type { ServiceItem } from '../types';

export default function ServicesPage() {
  const [services, setServices] = useState<ServiceItem[]>([]);
  const [error, setError] = useState('');

  useEffect(() => {
    api.getServices().then(setServices).catch((e: Error) => setError(e.message));
  }, []);

  return (
    <section className="section page-width">
      <div className="section-heading">
        <span className="eyebrow">Services</span>
        <h1>Choose what you need, then reserve a suitable time.</h1>
        <p>Prices can be configured by the business. Demo services without a confirmed price display “Contact for price”.</p>
      </div>
      {error && <div className="alert alert-error">{error}</div>}
      <div className="service-grid">
        {services.map((service) => (
          <article key={service.id} className="service-card">
            <div>
              <span className="service-duration">{service.durationMinutes} min</span>
              <h3>{service.name}</h3>
              <p>{service.description}</p>
            </div>
            <div className="service-footer">
              <strong>{service.price != null ? `LKR ${service.price.toLocaleString()}` : 'Contact for price'}</strong>
              <Link className="text-link" to={`/book?service=${service.id}`}>Book →</Link>
            </div>
          </article>
        ))}
      </div>
    </section>
  );
}
