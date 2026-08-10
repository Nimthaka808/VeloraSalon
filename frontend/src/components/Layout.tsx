import { NavLink, Outlet } from 'react-router-dom';
import { business } from '../business';

export default function Layout() {
  return (
    <div className="app-shell">
      <header className="site-header">
        <NavLink to="/" className="brand" aria-label="Max Salon home">
          <img className="brand-logo" src={business.logoImage} alt="Max Salon logo" />
          <span>
            <strong>{business.name}</strong>
            <small>Booking & care</small>
          </span>
        </NavLink>
        <nav className="nav-links" aria-label="Primary navigation">
          <NavLink to="/services">Services</NavLink>
          <NavLink to="/book">Book</NavLink>
          <NavLink to="/booking">My booking</NavLink>
          <NavLink to="/admin/login">Staff</NavLink>
        </nav>
        <a className="button button-small" href={`tel:${business.phoneDisplay.replace(/\s/g, '')}`}>
          Call
        </a>
      </header>
      <main>
        <Outlet />
      </main>
      <footer className="footer">
        <div>
          <strong>{business.name}</strong>
          <p>{business.address}</p>
        </div>
        <div className="footer-actions">
          <a href={`https://wa.me/${business.phoneE164}`} target="_blank" rel="noreferrer">WhatsApp</a>
          <a href={business.mapUrl} target="_blank" rel="noreferrer">Directions</a>
          <span>{business.phoneDisplay}</span>
        </div>
        <p className="prototype-note">
          Portfolio / sales prototype — not an official Max Salon website yet. Service durations, staff records,
          schedules and prices are demo configuration until confirmed by the business.
        </p>
      </footer>
    </div>
  );
}
