import { FormEvent, useState } from 'react';
import { Navigate, useNavigate } from 'react-router-dom';
import { api } from '../api';
import { business } from '../business';

export default function AdminLoginPage() {
  const navigate = useNavigate();
  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [error, setError] = useState('');

  if (localStorage.getItem('maxSalonAdminToken')) return <Navigate to="/admin" replace />;

  const submit = async (event: FormEvent) => {
    event.preventDefault();
    setError('');
    try {
      const result = await api.adminLogin(email, password);
      localStorage.setItem('maxSalonAdminToken', result.token);
      localStorage.setItem('maxSalonAdminName', result.name);
      navigate('/admin');
    } catch (e) {
      setError((e as Error).message);
    }
  };

  return (
    <section className="admin-login-page">
      <form className="admin-login-card" onSubmit={submit}>
        <img className="admin-login-logo" src={business.logoImage} alt="Max Salon logo" />
        <span className="eyebrow">Staff access</span>
        <h1>Salon operations</h1>
        <p>Protected access for appointment and service management.</p>
        {error && <div className="alert alert-error">{error}</div>}
        <label>Email<input type="email" value={email} onChange={(e) => setEmail(e.target.value)} required /></label>
        <label>Password<input type="password" value={password} onChange={(e) => setPassword(e.target.value)} required /></label>
        <button className="button button-full" type="submit">Sign in</button>
      </form>
    </section>
  );
}
