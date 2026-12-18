import React from 'react';
import { Navigate, useLocation } from 'react-router-dom';

function readUser() {
  try {
    return JSON.parse(localStorage.getItem('user') || 'null');
  } catch {
    localStorage.removeItem('user');
    return null;
  }
}

export default function ProtectedRoute({ children, allowedRoles }) {
  const location = useLocation();
  const token = localStorage.getItem('token');
  const user = readUser();

  if (!token || !user) {
    return <Navigate to="/login" replace state={{ from: location }} />;
  }

  const roles = String(user.role || '')
    .split(',')
    .map((role) => role.trim().replace(/^ROLE_/, '').toUpperCase());
  if (allowedRoles?.length && !allowedRoles.some((role) => roles.includes(role))) {
    return <Navigate to="/unauthorized" replace state={{ requestedPath: location.pathname }} />;
  }

  return children;
}
