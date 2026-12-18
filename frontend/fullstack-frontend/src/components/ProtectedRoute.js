import React from 'react';
import { Navigate, useLocation } from 'react-router-dom';
import { getStoredUser, hasRole } from '../services/auth';

export function RoleRoute({ children, allowedRoles }) {
  const location = useLocation();
  const token = localStorage.getItem('token');
  const user = getStoredUser();

  if (!token || !user) {
    return <Navigate to="/login" replace state={{ from: location }} />;
  }

  if (allowedRoles?.length && !allowedRoles.some((role) => hasRole(role, user))) {
    return <Navigate to="/unauthorized" replace state={{ requestedPath: location.pathname }} />;
  }

  return children;
}

export default RoleRoute;
