import React, { useState } from 'react';
import axios from 'axios';
import { useNavigate } from 'react-router-dom';
import { Link } from 'react-router-dom';

function MailIcon() {
  return <svg className="icon" viewBox="0 0 24 24"><rect x="3" y="5" width="18" height="14" rx="2"/><path d="m3 7 9 6 9-6"/></svg>;
}
function LockIcon() {
  return <svg className="icon" viewBox="0 0 24 24"><rect x="4" y="10" width="16" height="11" rx="2"/><path d="M8 10V7a4 4 0 0 1 8 0v3"/></svg>;
}

export default function Login() {
  const [formData, setFormData] = useState({
    email: '',
    password: ''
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
        `${process.env.REACT_APP_API_URL}/api/auth/login`,
        formData
      );
      localStorage.setItem('token', response.data.token);
      localStorage.setItem('user', JSON.stringify(response.data));
      navigate('/home');
    } catch (err) {
      setError(err.response?.data?.message || 'Login failed');
    } finally {
      setLoading(false);
    }
  };

  return (
    <main className="auth-shell">
      <section className="auth-story">
        <Link className="brand" to="/login"><span className="brand-mark">&lt;/&gt;</span> CodeCraft</Link>
        <div className="story-content">
          <span className="story-kicker">Build your future</span>
          <h1>Learn by building <em>real things.</em></h1>
          <p>Structured learning paths, hands-on projects, and a community that helps you grow from beginner to job-ready.</p>
          <div className="story-proof">
            <div className="avatar-stack"><span>AK</span><span>JM</span><span>SR</span><span>+8</span></div>
            <div><strong>12,000+ learners</strong><small>building better careers</small></div>
          </div>
        </div>
      </section>
      <section className="auth-panel">
        <div className="auth-form-wrap">
          <div className="auth-heading">
            <h2>Welcome back</h2>
            <p>Continue learning from where you left off.</p>
          </div>
          {error && <p className="error-message">{error}</p>}
          <form className="auth-form" onSubmit={handleSubmit}>
            <div className="field">
              <label htmlFor="email">Email address</label>
              <div className="input-wrap"><MailIcon/><input id="email" type="email" name="email" placeholder="you@example.com" value={formData.email} onChange={handleChange} required /></div>
            </div>
            <div className="field">
              <label htmlFor="password">Password</label>
              <div className="input-wrap"><LockIcon/><input id="password" type="password" name="password" placeholder="Enter your password" value={formData.password} onChange={handleChange} required /></div>
            </div>
            <div className="form-options">
              <label className="check-label"><input type="checkbox" /> Remember me</label>
              <a className="text-link" href="#forgot">Forgot password?</a>
            </div>
            <button className="primary-button" type="submit" disabled={loading}>{loading ? 'Signing in...' : 'Sign in to your account'}</button>
          </form>
          <p className="auth-switch">New to CodeCraft? <Link className="text-link" to="/register">Create an account</Link></p>
        </div>
      </section>
    </main>
  );
}