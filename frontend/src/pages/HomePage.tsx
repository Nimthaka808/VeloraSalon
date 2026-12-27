import { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { api } from '../api';
import { business } from '../business';
import type { ServiceItem } from '../types';

export default function HomePage() {
  const [services, setServices] = useState<ServiceItem[]>([]);

  useEffect(() => {
    api.getServices().then(setServices).catch(() => setServices([]));
  }, []);

  return (
    <>
      <section className="hero">
        <img className="hero-photo" src={business.heroImage} alt="Velora Salon interior" />
        <div className="hero-shade" />
        <div className="hero-content page-width">
          <span className="eyebrow">{business.name} · Colombo 05</span>
          <h1>Skip the salon wait.</h1>
          <p>Book your slot online and arrive when it's your turn.</p>
          <div className="hero-actions">
            <Link className="button button-light" to="/book">Book an appointment</Link>
            <a
              className="button button-outline-light"
              href={`https://wa.me/${business.phoneE164}`}
              target="_blank"
              rel="noreferrer"
            >
              WhatsApp us
            </a>
          </div>
        </div>
      </section>

      <section className="section page-width">
        <div className="section-head">
          <div>
            <span className="eyebrow">Services</span>
            <h2>What we offer</h2>
          </div>
          <Link className="text-link" to="/services">View full catalogue →</Link>
        </div>
        <div className="home-services">
          {services.map((service) => (
            <article key={service.id} className="home-service-card">
              <div>
                <span className="service-duration">{service.durationMinutes} min</span>
                <h3>{service.name}</h3>
                <p>{service.description}</p>
              </div>
              <div className="home-service-footer">
                <strong>{service.price != null ? `LKR ${service.price.toLocaleString()}` : 'Contact for price'}</strong>
                <Link className="text-link" to={`/book?service=${service.id}`}>Book →</Link>
              </div>
            </article>
          ))}
        </div>
      </section>

      <section className="section gallery-section">
        <div className="page-width">
          <div className="section-head">
            <div>
              <span className="eyebrow">Our work</span>
              <h2>A look inside Velora</h2>
            </div>
          </div>
          <div className="work-grid">
            <figure className="work-tile work-tile-feature">
              <img src="/images/work-haircut.jpg" alt="Precision haircut and styling" />
              <figcaption>Cuts &amp; styling</figcaption>
            </figure>
            <figure className="work-tile work-tile-top">
              <img src="/images/work-styling.jpg" alt="Hair finishing at the salon" />
              <figcaption>Blow-dry &amp; finish</figcaption>
            </figure>
            <figure className="work-tile work-tile-wide">
              <img src="/images/work-spa.jpg" alt="Relaxing treatment" />
              <figcaption>Care &amp; massage</figcaption>
            </figure>
          </div>
        </div>
      </section>

      <section className="section page-width">
        <div className="visit-grid">
          <div className="visit-info">
            <span className="eyebrow">Visit us</span>
            <h2>Find us in Colombo 05</h2>
            <dl className="visit-list">
              <div><dt>Address</dt><dd>{business.address}</dd></div>
              <div><dt>Hours</dt><dd>{business.openingHours}</dd></div>
              <div><dt>Phone</dt><dd><a href={`tel:${business.phoneDisplay.replace(/\s/g, '')}`}>{business.phoneDisplay}</a></dd></div>
            </dl>
            <div className="inline-actions">
              <Link className="button" to="/book">Book an appointment</Link>
              <a className="button button-secondary" href={`https://wa.me/${business.phoneE164}`} target="_blank" rel="noreferrer">WhatsApp us</a>
            </div>
          </div>
          <figure className="visit-photo">
            <img src="/images/work-salon.jpg" alt="Velora Salon styling area" loading="lazy" />
          </figure>
        </div>
      </section>
    </>
  );
}
