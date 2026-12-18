import React from 'react';
import { Link, NavLink, useNavigate } from 'react-router-dom';
import { dashboardPathForRole } from '../services/auth';

export default function PortalLayout({ children, user, title }) {
  const navigate = useNavigate();
  const isSignedIn = Boolean(localStorage.getItem('token') && user);
  const role = String(user?.role || '').toUpperCase();
  const logout = () => {
    localStorage.removeItem('token');
    localStorage.removeItem('user');
    navigate('/login', { replace: true });
  };

  return (
    <div className="portal-shell">
      <header className="portal-header">
        <Link className="portal-brand" to={isSignedIn ? dashboardPathForRole(role) : '/resources'} aria-label="OpenPath home">
          <span className="portal-brand-mark" aria-hidden="true">O</span>
          Open<span>Path</span>
        </Link>
        <nav className="portal-nav" aria-label="Main navigation">
          <NavLink to="/resources">Discover</NavLink>
          <NavLink to="/paths">Learning paths</NavLink>
          {isSignedIn && role.includes('LEARNER') && <NavLink to="/dashboard">My learning</NavLink>}
          {isSignedIn && role.includes('CONTRIBUTOR') && <NavLink to="/contributor">Contribute</NavLink>}
          {isSignedIn && role.includes('REVIEWER') && <NavLink to="/reviewer">Review</NavLink>}
          {isSignedIn && role.includes('ADMIN') && <NavLink to="/admin/users">Admin</NavLink>}
        </nav>
        <div className="portal-user">
          {isSignedIn ? (
            <>
              <span className="portal-avatar">{user?.name?.charAt(0)?.toUpperCase() || user?.email?.charAt(0)?.toUpperCase() || 'U'}</span>
              <span className="portal-user-name">{user?.name || user?.email || 'Account'}</span>
              <button type="button" className="portal-logout" onClick={logout}>Sign out</button>
            </>
          ) : (
            <div className="portal-auth-links">
              <Link className="portal-button portal-button-secondary" to="/login">Sign in</Link>
              <Link className="portal-button portal-button-primary" to="/register">Join free</Link>
            </div>
          )}
        </div>
      </header>
      {title && <div className="portal-page-title"><h1>{title}</h1></div>}
      <main className="portal-main">{children}</main>
    </div>
  );
}
