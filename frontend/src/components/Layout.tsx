import { NavLink, Outlet } from 'react-router-dom';
import { business } from '../business';

export default function Layout() {
  return (
    <div className="app-shell">
      <header className="site-header">
        <NavLink to="/" end className="brand" aria-label="Velora Salon home">
          <img className="brand-logo" src={business.logoImage} alt="Velora Salon logo" />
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
        <div className="page-width footer-grid">
          <div className="footer-brand">
            <NavLink to="/" end className="brand" aria-label="Velora Salon home">
              <img className="brand-logo" src={business.logoImage} alt="Velora Salon logo" />
              <span>
                <strong>{business.name}</strong>
                <small>Booking & care</small>
              </span>
            </NavLink>
            <p>{business.openingHours}</p>
          </div>
          <div className="footer-col">
            <h3>Explore</h3>
            <NavLink to="/services">Services</NavLink>
            <NavLink to="/book">Book an appointment</NavLink>
            <NavLink to="/booking">Find my booking</NavLink>
            <NavLink to="/admin/login">Staff login</NavLink>
          </div>
          <div className="footer-col">
            <h3>Contact</h3>
            <a href={business.mapUrl} target="_blank" rel="noreferrer">{business.address}</a>
            <a href={`tel:${business.phoneDisplay.replace(/\s/g, '')}`}>{business.phoneDisplay}</a>
            <a href={`https://wa.me/${business.phoneE164}`} target="_blank" rel="noreferrer">WhatsApp</a>
          </div>
        </div>
        <div className="page-width footer-bottom">
          <span>© {new Date().getFullYear()} {business.name}</span>
          <span className="prototype-note">Concept demo</span>
        </div>
      </footer>
    </div>
  );
}
