import React, { useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import api from '../services/api';
import { dashboardPathForRole, persistAuthSession } from '../services/auth';

function MailIcon() {
  return <svg className="icon" viewBox="0 0 24 24"><rect x="3" y="5" width="18" height="14" rx="2" /><path d="m3 7 9 6 9-6" /></svg>;
}
function LockIcon() {
  return <svg className="icon" viewBox="0 0 24 24"><rect x="4" y="10" width="16" height="11" rx="2" /><path d="M8 10V7a4 4 0 0 1 8 0v3" /></svg>;
}

export default function Login() {
  const [formData, setFormData] = useState({ email: '', password: '' });
  const [error, setError] = useState('');
  const [forgotMessage, setForgotMessage] = useState('');
  const [loading, setLoading] = useState(false);
  const navigate = useNavigate();

  const handleChange = (e) => {
    setFormData({ ...formData, [e.target.name]: e.target.value });
  };

  const handleSubmit = async (e) => {
    e.preventDefault();
    setLoading(true);
    setError('');

    try {
      const response = await api.post('/auth/login', formData);
      const userData = persistAuthSession(response.data, { checkRoleChange: true });
      navigate(dashboardPathForRole(userData), { replace: true });
    } catch (err) {
      setError(err.response?.data?.message || 'Login failed');
    } finally {
      setLoading(false);
    }
  };

  return (
    <main className="auth-shell">
      <section className="auth-story">
        <Link className="brand" to="/login"><span className="brand-mark">O</span> OpenPath</Link>
        <div className="story-content">
          <span className="story-kicker">Learning without barriers</span>
          <h1>Knowledge should be <em>within reach.</em></h1>
          <p>Find accessible, multi-language and low-bandwidth learning resources, then follow a path at your own pace.</p>
          <div className="story-proof"><div><strong>Inclusive access</strong><small>SDG 4 · SDG 10 alignment</small></div></div>
        </div>
      </section>
      <section className="auth-panel">
        <div className="auth-form-wrap">
          <div className="auth-heading">
            <h2>Welcome back</h2>
            <p>Sign in to continue your OpenPath learning journey.</p>
          </div>
          {error && <p className="error-message" role="alert">{error}</p>}
          {forgotMessage && (
            <p className="portal-success" role="status">{forgotMessage}</p>
          )}
          <form className="auth-form" onSubmit={handleSubmit}>
            <div className="field">
              <label htmlFor="email">Email address</label>
              <div className="input-wrap">
                <MailIcon />
                <input id="email" type="email" name="email" placeholder="you@example.com" value={formData.email} onChange={handleChange} required />
              </div>
            </div>
            <div className="field">
              <label htmlFor="password">Password</label>
              <div className="input-wrap">
                <LockIcon />
                <input id="password" type="password" name="password" placeholder="Enter your password" value={formData.password} onChange={handleChange} required />
              </div>
            </div>
            <div className="form-options">
              <span />
              <button
                type="button"
                className="portal-inline-action"
                style={{ minHeight: 'auto', padding: 0 }}
                onClick={() =>
                  setForgotMessage('Forgot password will be introduced soon. Please contact an administrator if you need help accessing your account.')
                }
              >
                Forgot password?
              </button>
            </div>
            <button className="primary-button" type="submit" disabled={loading}>
              {loading ? 'Signing in...' : 'Sign in to your account'}
            </button>
          </form>
          <p className="auth-switch">New to OpenPath? <Link className="text-link" to="/register">Create an account</Link></p>
        </div>
      </section>
    </main>
  );
}
