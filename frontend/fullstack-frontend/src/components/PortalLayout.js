import React from 'react';
import { Link, NavLink, useNavigate } from 'react-router-dom';
import { dashboardPathForRole } from '../services/auth';

export default function PortalLayout({ children, user, title }) {
  const navigate = useNavigate();
  const role = String(user?.role || '').toUpperCase();
  const logout = () => {
    localStorage.removeItem('token');
    localStorage.removeItem('user');
    navigate('/login', { replace: true });
  };

  return (
    <div className="portal-shell">
      <header className="portal-header">
        <Link className="portal-brand" to={dashboardPathForRole(role)} aria-label="OpenPath home">
          <span className="portal-brand-mark" aria-hidden="true">O</span>
          Open<span>Path</span>
        </Link>
        <nav className="portal-nav" aria-label="Main navigation">
          <NavLink to="/resources">Discover</NavLink>
          <NavLink to="/paths">Learning paths</NavLink>
          {role.includes('LEARNER') && <NavLink to="/dashboard">My learning</NavLink>}
          {role.includes('CONTRIBUTOR') && <NavLink to="/contributor">Contribute</NavLink>}
          {role.includes('REVIEWER') && <NavLink to="/reviewer">Review</NavLink>}
          {role.includes('ADMIN') && <NavLink to="/admin/users">Admin</NavLink>}
        </nav>
        <div className="portal-user">
          <span className="portal-avatar">{user?.name?.charAt(0)?.toUpperCase() || user?.email?.charAt(0)?.toUpperCase() || 'U'}</span>
          <span className="portal-user-name">{user?.name || user?.email || 'Account'}</span>
          <button type="button" className="portal-logout" onClick={logout}>Sign out</button>
        </div>
      </header>
      {title && <div className="portal-page-title"><h1>{title}</h1></div>}
      <main className="portal-main">{children}</main>
    </div>
  );
}
