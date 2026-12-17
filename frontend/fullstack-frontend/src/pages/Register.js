import React, { useState } from 'react';
import axios from 'axios';
import { useNavigate } from 'react-router-dom';
import { Link } from 'react-router-dom';

function MailIcon() { return <svg className="icon" viewBox="0 0 24 24"><rect x="3" y="5" width="18" height="14" rx="2"/><path d="m3 7 9 6 9-6"/></svg>; }
function UserIcon() { return <svg className="icon" viewBox="0 0 24 24"><circle cx="12" cy="8" r="4"/><path d="M4 21a8 8 0 0 1 16 0"/></svg>; }
function LockIcon() { return <svg className="icon" viewBox="0 0 24 24"><rect x="4" y="10" width="16" height="11" rx="2"/><path d="M8 10V7a4 4 0 0 1 8 0v3"/></svg>; }

export default function Register() {
  const [formData, setFormData] = useState({
    name: '',
    email: '',
    password: '',
    role: 'LEARNER',
    preferredLanguage: 'en'
  });
  const [error, setError] = useState('');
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
      const response = await axios.post(
        `${process.env.REACT_APP_API_URL}/api/auth/register`,
        formData
      );
      localStorage.setItem('token', response.data.token);
      localStorage.setItem('user', JSON.stringify(response.data));
      navigate('/home');
    } catch (err) {
      setError(err.response?.data?.message || 'Registration failed');
    } finally {
      setLoading(false);
    }
  };

  return (
    <main className="auth-shell">
      <section className="auth-story">
        <Link className="brand" to="/login"><span className="brand-mark">&lt;/&gt;</span> CodeCraft</Link>
        <div className="story-content">
          <span className="story-kicker">Start today</span>
          <h1>Turn curiosity into <em>capability.</em></h1>
          <p>Follow guided paths, complete practical challenges, and build a portfolio that proves what you know.</p>
          <div className="story-proof">
            <div className="avatar-stack"><span>AK</span><span>JM</span><span>SR</span><span>+8</span></div>
            <div><strong>12,000+ learners</strong><small>building better careers</small></div>
          </div>
        </div>
      </section>
      <section className="auth-panel">
        <div className="auth-form-wrap">
          <div className="auth-heading">
            <h2>Create your account</h2>
            <p>Start your learning journey in under a minute.</p>
          </div>
          {error && <p className="error-message">{error}</p>}
          <form className="auth-form" onSubmit={handleSubmit}>
            <div className="field">
              <label htmlFor="name">Full name</label>
              <div className="input-wrap"><UserIcon/><input id="name" type="text" name="name" placeholder="Alex Morgan" value={formData.name} onChange={handleChange} required /></div>
            </div>
            <div className="field">
              <label htmlFor="email">Email address</label>
              <div className="input-wrap"><MailIcon/><input id="email" type="email" name="email" placeholder="you@example.com" value={formData.email} onChange={handleChange} required /></div>
            </div>
            <div className="field-row">
              <div className="field">
                <label htmlFor="password">Password</label>
                <div className="input-wrap"><LockIcon/><input id="password" type="password" name="password" placeholder="Create password" value={formData.password} onChange={handleChange} required /></div>
              </div>
              <div className="field">
                <label htmlFor="role">Join as</label>
                <select id="role" name="role" value={formData.role} onChange={handleChange}><option value="LEARNER">Learner</option><option value="CONTRIBUTOR">Contributor</option></select>
              </div>
            </div>
            <button className="primary-button" type="submit" disabled={loading}>{loading ? 'Creating account...' : 'Create free account'}</button>
          </form>
          <p className="auth-switch">Already have an account? <Link className="text-link" to="/login">Sign in</Link></p>
        </div>
      </section>
    </main>
  );
}