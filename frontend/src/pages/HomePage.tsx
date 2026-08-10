import { Link } from 'react-router-dom';
import { business } from '../business';

export default function HomePage() {
  return (
    <>
      <section className="hero page-width">
        <div className="hero-copy">
          <span className="eyebrow">Boralesgamuwa · {business.category} · Online appointments</span>
          <h1>Plan your next Max Salon visit before you arrive.</h1>
          <p>
            Browse services, choose an available time and receive a booking reference — while the salon team manages
            the day from one simple dashboard.
          </p>
          <div className="hero-actions">
            <Link className="button" to="/book">Book an appointment</Link>
            <a className="button button-secondary" href={`https://wa.me/${business.phoneE164}`} target="_blank" rel="noreferrer">
              WhatsApp salon
            </a>
          </div>
          <div className="trust-row">
            <div><strong>9:00 AM</strong><span>Opening time shown on listing</span></div>
            <div><strong>Call / WhatsApp</strong><span>{business.phoneDisplay}</span></div>
            <div><strong>{business.googleRating} ★</strong><span>{business.googleReviewCount} reviews in supplied listing</span></div>
          </div>
        </div>

        <div className="hero-visual">
          <img className="hero-photo" src={business.heroImage} alt="Inside Max Salon in Boralesgamuwa" />
          <div className="hero-overlay">
            <img src={business.logoImage} alt="" aria-hidden="true" />
            <div>
              <span className="eyebrow">Visit us</span>
              <h2>{business.name}</h2>
              <p>{business.address}</p>
              <a className="text-link" href={business.mapUrl} target="_blank" rel="noreferrer">Open directions →</a>
            </div>
          </div>
        </div>
      </section>

      <section className="section page-width salon-section">
        <div className="salon-story">
          <span className="eyebrow">Built for this business</span>
          <h2>A booking system shaped around how Max Salon already serves customers.</h2>
          <p>
            Customers currently visit, wait, call or use WhatsApp. This prototype adds a structured appointment option
            without removing those familiar ways of contacting the salon.
          </p>
          <div className="listing-card">
            <span>{business.category}</span>
            <strong>{business.address}</strong>
            <a href={`tel:${business.phoneDisplay.replace(/\s/g, '')}`}>{business.phoneDisplay}</a>
          </div>
        </div>
        <div className="salon-gallery">
          <figure className="gallery-logo">
            <img src={business.logoImage} alt="Max Salon logo" />
          </figure>
          <figure className="gallery-interior">
            <img src={business.interiorImage} alt="Max Salon interior" />
          </figure>
        </div>
      </section>

      <section className="section page-width">
        <div className="section-heading">
          <span className="eyebrow">A clearer appointment workflow</span>
          <h2>Less waiting for customers. Less booking confusion for staff.</h2>
        </div>
        <div className="feature-grid">
          <article className="feature-card"><span>01</span><h3>Browse services</h3><p>Customers can understand available services before calling or arriving.</p></article>
          <article className="feature-card"><span>02</span><h3>Choose an open slot</h3><p>The backend checks staff schedules and existing appointments before offering a time.</p></article>
          <article className="feature-card"><span>03</span><h3>Manage the day</h3><p>Staff can confirm bookings and move appointments through the workflow from one dashboard.</p></article>
        </div>
      </section>

      <section className="section page-width callout">
        <div>
          <span className="eyebrow">Already booked?</span>
          <h2>Check your appointment using your reference and phone number.</h2>
        </div>
        <Link className="button" to="/booking">Find my booking</Link>
      </section>
    </>
  );
}
