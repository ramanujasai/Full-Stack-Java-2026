import React from 'react';
import { Link, useLocation } from 'react-router-dom';

export default function Unauthorized() {
  const location = useLocation();
  const isSignedIn = Boolean(localStorage.getItem('token'));
  let user = null;
  try { user = JSON.parse(localStorage.getItem('user') || 'null'); } catch { /* malformed session is treated as signed out */ }
  const role = String(user?.role || '').replaceAll(',', ', ');

  return (
    <main className="access-denied">
      <span className="access-denied-code">403</span>
      <p className="portal-eyebrow">ACCESS RESTRICTED</p>
      <h1>Access denied</h1>
      <p>{isSignedIn ? `Your ${role || 'current'} account cannot access this page.` : 'Sign in with an account that has permission to continue.'}</p>
      <div className="access-denied-actions">
        <Link className="portal-button portal-button-primary" to={isSignedIn ? '/home' : '/login'}>{isSignedIn ? 'Go to my dashboard' : 'Sign in'}</Link>
        {isSignedIn && <Link className="portal-button portal-button-secondary" to="/resources">Browse resources</Link>}
        {location.state?.requestedPath && <span className="access-denied-path">Requested: {location.state.requestedPath}</span>}
      </div>
    </main>
  );
}
