import React, { useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import api, { getErrorMessage } from '../services/api';
import { dashboardPathForRole, persistAuthSession } from '../services/auth';
import { LANGUAGE_OPTIONS } from '../constants/languages';

function MailIcon() { return <svg className="icon" viewBox="0 0 24 24"><rect x="3" y="5" width="18" height="14" rx="2" /><path d="m3 7 9 6 9-6" /></svg>; }
function UserIcon() { return <svg className="icon" viewBox="0 0 24 24"><circle cx="12" cy="8" r="4" /><path d="M4 21a8 8 0 0 1 16 0" /></svg>; }
function LockIcon() { return <svg className="icon" viewBox="0 0 24 24"><rect x="4" y="10" width="16" height="11" rx="2" /><path d="M8 10V7a4 4 0 0 1 8 0v3" /></svg>; }

export default function Register() {
  const [formData, setFormData] = useState({
    name: '',
    email: '',
    password: '',
    includeContributor: false,
    preferredLanguage: 'en',
  });
  const [error, setError] = useState('');
  const [loading, setLoading] = useState(false);
  const navigate = useNavigate();

  const handleChange = (e) => {
    const { name, type, checked, value } = e.target;
    setFormData((curr) => ({ ...curr, [name]: type === 'checkbox' ? checked : value }));
  };

  const handleSubmit = async (e) => {
    e.preventDefault();
    const roles = formData.includeContributor ? ['LEARNER', 'CONTRIBUTOR'] : ['LEARNER'];
    setLoading(true);
    setError('');

    try {
      const response = await api.post('/auth/register', {
        name: formData.name,
        email: formData.email,
        password: formData.password,
        role: roles.join(','),
        roles,
        preferredLanguage: formData.preferredLanguage,
      });
      const userData = persistAuthSession(response.data);
      navigate(dashboardPathForRole(userData), { replace: true });
    } catch (err) {
      setError(getErrorMessage(err, 'Registration failed'));
    } finally {
      setLoading(false);
    }
  };

  return (
    <main className="auth-shell">
      <section className="auth-story">
        <Link className="brand" to="/login"><span className="brand-mark">O</span> OpenPath</Link>
        <div className="story-content">
          <span className="story-kicker">Start your learning journey</span>
          <h1>Learning belongs <em>to everyone.</em></h1>
          <p>Discover accessible resources and structured learning paths shaped around your language, level and connectivity.</p>
          <div className="story-proof"><div><strong>Inclusive access</strong><small>SDG 4 · SDG 10 alignment</small></div></div>
        </div>
      </section>
      <section className="auth-panel">
        <div className="auth-form-wrap">
          <div className="auth-heading">
            <h2>Create your account</h2>
            <p>Start as a Learner and optionally contribute multi-language resources too.</p>
          </div>
          {error && <p className="error-message" role="alert">{error}</p>}
          <form className="auth-form" onSubmit={handleSubmit}>
            <div className="field">
              <label htmlFor="name">Full name</label>
              <div className="input-wrap"><UserIcon /><input id="name" type="text" name="name" placeholder="Alex Morgan" value={formData.name} onChange={handleChange} required /></div>
            </div>
            <div className="field">
              <label htmlFor="email">Email address</label>
              <div className="input-wrap"><MailIcon /><input id="email" type="email" name="email" placeholder="you@example.com" value={formData.email} onChange={handleChange} required /></div>
            </div>
            <div className="field">
              <label htmlFor="password">Password</label>
              <div className="input-wrap"><LockIcon /><input id="password" type="password" name="password" placeholder="Min. 6 characters" minLength={6} value={formData.password} onChange={handleChange} required /></div>
            </div>
            <fieldset className="field p-0 border-0">
              <legend className="fw-bold mb-1" style={{ fontSize: '0.9375rem' }}>Account roles</legend>
              <div className="d-flex flex-column gap-2">
                <label className="check-label" htmlFor="reg-role-LEARNER">
                  <input
                    id="reg-role-LEARNER"
                    type="checkbox"
                    checked
                    readOnly
                    aria-disabled="true"
                  />
                  <span>Learner (required)</span>
                </label>
                <label className="check-label" htmlFor="reg-role-CONTRIBUTOR">
                  <input
                    id="reg-role-CONTRIBUTOR"
                    name="includeContributor"
                    type="checkbox"
                    checked={formData.includeContributor}
                    onChange={handleChange}
                  />
                  <span>Contributor (submit resources &amp; learning paths)</span>
                </label>
              </div>
            </fieldset>
            <div className="field">
              <label htmlFor="preferredLanguage">Preferred language</label>
              <select id="preferredLanguage" name="preferredLanguage" value={formData.preferredLanguage} onChange={handleChange}>
                {LANGUAGE_OPTIONS.map((lang) => (
                  <option key={lang.code} value={lang.code}>
                    {lang.label} ({lang.code})
                  </option>
                ))}
              </select>
            </div>
            <button className="primary-button" type="submit" disabled={loading}>{loading ? 'Creating account...' : 'Create free account'}</button>
          </form>
          <p className="auth-switch">Already have an account? <Link className="text-link" to="/login">Sign in</Link></p>
        </div>
      </section>
    </main>
  );
}
