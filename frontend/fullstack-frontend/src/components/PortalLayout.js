import React, { useEffect, useState } from 'react';
import { Link, NavLink, useNavigate } from 'react-router-dom';
import {
  clearSession,
  consumeRoleUpdateNotice,
  dashboardPathForRole,
  getActiveRole,
  ROLE_LABELS,
  useRoles,
} from '../services/auth';

export default function PortalLayout({ children, user, title }) {
  const navigate = useNavigate();
  const isSignedIn = Boolean(localStorage.getItem('token') && user);
  const { userRoles, hasRole } = useRoles(user);
  const activeRole = getActiveRole(user);
  const [roleNotice, setRoleNotice] = useState('');

  useEffect(() => {
    const msg = consumeRoleUpdateNotice();
    if (msg) {
      setRoleNotice(msg);
    }
  }, []);

  const logout = () => {
    clearSession();
    navigate('/login', { replace: true });
  };

  return (
    <div className="portal-shell">
      <header className="portal-header">
        <Link
          className="portal-brand"
          to={isSignedIn ? dashboardPathForRole(activeRole) : '/login'}
          aria-label="OpenPath home"
        >
          <span className="portal-brand-mark" aria-hidden="true">
            <svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2.2" strokeLinecap="round" strokeLinejoin="round">
              <path d="M4 19.5v-15A2.5 2.5 0 0 1 6.5 2H20v20H6.5a2.5 2.5 0 0 1 0-5H20" />
            </svg>
          </span>
          <span>Open<span className="portal-brand-accent">Path</span></span>
        </Link>
        <nav className="portal-nav" aria-label="Main navigation">
          {isSignedIn && hasRole('LEARNER') && (
            <>
              <NavLink to="/resources">Browse Resources</NavLink>
              <NavLink to="/dashboard#bookmarks">My Bookmarks</NavLink>
              <NavLink to="/dashboard">My Enrollments</NavLink>
            </>
          )}
          {isSignedIn && !hasRole('LEARNER') && <NavLink to="/resources">Browse Resources</NavLink>}
          {isSignedIn && <NavLink to="/paths">Learning Paths</NavLink>}
          {isSignedIn && (hasRole('CONTRIBUTOR') || hasRole('ADMIN')) && <NavLink to="/contributor">Submit Resource</NavLink>}
          {isSignedIn && (hasRole('REVIEWER') || hasRole('ADMIN')) && <NavLink to="/reviewer">Review Queue</NavLink>}
          {isSignedIn && (hasRole('REVIEWER') || hasRole('ADMIN')) && <NavLink to="/analytics">Analytics</NavLink>}
          {isSignedIn && hasRole('ADMIN') && <NavLink to="/admin/users">Admin Panel</NavLink>}
          {isSignedIn && <NavLink to="/profile">Profile</NavLink>}
        </nav>
        <div className="portal-user">
          {isSignedIn ? (
            <>
              <span className="portal-avatar" aria-hidden="true">
                {user?.name?.charAt(0)?.toUpperCase() || user?.email?.charAt(0)?.toUpperCase() || 'U'}
              </span>
              <div className="d-flex flex-column align-items-start gap-1">
                <span className="portal-user-name">{user?.name || user?.email || 'Account'}</span>
                <div className="d-flex flex-wrap gap-1" aria-label="User roles">
                  {userRoles.map((r) => (
                    <span key={r} className="portal-badge portal-badge-accent" style={{ fontSize: '0.75rem', padding: '2px 8px' }}>
                      {ROLE_LABELS[r] || r}
                    </span>
                  ))}
                </div>
              </div>
              <button type="button" className="portal-logout" onClick={logout}>Sign out</button>
            </>
          ) : (
            <div className="d-flex align-items-center gap-2">
              <Link className="portal-button portal-button-secondary" to="/login">Sign in</Link>
              <Link className="portal-button portal-button-primary" to="/register">Join free</Link>
            </div>
          )}
        </div>
      </header>
      {roleNotice && (
        <div className="portal-content pb-0">
          <div className="portal-success d-flex justify-content-between align-items-center" role="status">
            <span>{roleNotice}</span>
            <button type="button" className="portal-inline-action" onClick={() => setRoleNotice('')}>
              Dismiss
            </button>
          </div>
        </div>
      )}
      {title && <div className="portal-page-title"><h1>{title}</h1></div>}
      <main className="portal-main">{children}</main>
    </div>
  );
}
