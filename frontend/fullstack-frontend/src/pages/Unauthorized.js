import React from 'react';
import { Link, useLocation } from 'react-router-dom';
import { getStoredUser, getUserRoles } from '../services/auth';

export default function Unauthorized() {
  const location = useLocation();
  const isSignedIn = Boolean(localStorage.getItem('token'));
  const user = getStoredUser();
  const roleText = getUserRoles(user).join(', ');

  return (
    <main className="access-denied">
      <span className="access-denied-code">403</span>
      <p className="portal-eyebrow">ACCESS RESTRICTED</p>
      <h1>Access denied</h1>
      <p>
        {isSignedIn
          ? `Your ${roleText || 'current'} account cannot access this page.`
          : 'Sign in with an account that has permission to continue.'}
      </p>
      <div className="d-flex flex-wrap justify-content-center gap-2 mt-2">
        <Link className="portal-button portal-button-primary" to={isSignedIn ? '/home' : '/login'}>
          {isSignedIn ? 'Go to my dashboard' : 'Sign in'}
        </Link>
        {isSignedIn && (
          <Link className="portal-button portal-button-secondary" to="/resources">Browse resources</Link>
        )}
      </div>
      {location.state?.requestedPath && (
        <span className="portal-meta">Requested: {location.state.requestedPath}</span>
      )}
    </main>
  );
}
