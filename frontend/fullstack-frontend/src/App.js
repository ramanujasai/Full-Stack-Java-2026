import React, { Suspense, lazy } from 'react';
import { BrowserRouter as Router, Navigate, Route, Routes } from 'react-router-dom';
import ProtectedRoute, { RoleRoute } from './components/ProtectedRoute';
import { dashboardPathForRole, getStoredUser } from './services/auth';

const DiscoveryPage = lazy(() => import('./pages/DiscoveryPage'));
const ResourceDetail = lazy(() => import('./pages/ResourceDetail'));
const ReviewDashboard = lazy(() => import('./pages/ReviewDashboard'));
const AdminPanel = lazy(() => import('./pages/AdminPanel'));
const AnalyticsPage = lazy(() => import('./pages/AnalyticsPage'));
const ContributorDashboard = lazy(() => import('./pages/ContributorDashboard'));
const LearnerDashboard = lazy(() => import('./pages/LearnerDashboard'));
const LearningPaths = lazy(() => import('./pages/LearningPaths'));
const Login = lazy(() => import('./pages/Login'));
const Register = lazy(() => import('./pages/Register'));
const Profile = lazy(() => import('./pages/Profile'));
const Unauthorized = lazy(() => import('./pages/Unauthorized'));

function LoadingFallback() {
  return (
    <div className="portal-content" role="status" aria-live="polite">
      <div className="portal-state">Loading OpenPath view…</div>
    </div>
  );
}

function DefaultEntryRedirect() {
  const token = localStorage.getItem('token');
  const user = getStoredUser();
  if (!token || !user) {
    return <Navigate to="/login" replace />;
  }
  return <Navigate to={dashboardPathForRole(user)} replace />;
}

function App() {
  return (
    <Router future={{ v7_startTransition: true, v7_relativeSplatPath: true }}>
      <Suspense fallback={<LoadingFallback />}>
        <Routes>
          <Route path="/" element={<DefaultEntryRedirect />} />
          <Route path="/login" element={<Login />} />
          <Route path="/register" element={<Register />} />
          <Route path="/home" element={<DefaultEntryRedirect />} />
          <Route
            path="/resources"
            element={
              <ProtectedRoute>
                <DiscoveryPage />
              </ProtectedRoute>
            }
          />
          <Route
            path="/resources/:id"
            element={
              <ProtectedRoute>
                <ResourceDetail />
              </ProtectedRoute>
            }
          />
          <Route
            path="/paths"
            element={
              <ProtectedRoute>
                <LearningPaths />
              </ProtectedRoute>
            }
          />
          <Route
            path="/profile"
            element={
              <ProtectedRoute>
                <Profile />
              </ProtectedRoute>
            }
          />
          <Route path="/unauthorized" element={<Unauthorized />} />
          <Route
            path="/dashboard"
            element={
              <ProtectedRoute allowedRoles={['LEARNER']}>
                <LearnerDashboard />
              </ProtectedRoute>
            }
          />
          <Route
            path="/contributor"
            element={
              <RoleRoute allowedRoles={['CONTRIBUTOR', 'ADMIN']}>
                <ContributorDashboard />
              </RoleRoute>
            }
          />
          <Route
            path="/contributor/dashboard"
            element={
              <RoleRoute allowedRoles={['CONTRIBUTOR', 'ADMIN']}>
                <ContributorDashboard />
              </RoleRoute>
            }
          />
          <Route
            path="/reviewer"
            element={
              <RoleRoute allowedRoles={['REVIEWER', 'ADMIN']}>
                <ReviewDashboard />
              </RoleRoute>
            }
          />
          <Route
            path="/analytics"
            element={
              <ProtectedRoute allowedRoles={['REVIEWER', 'ADMIN']}>
                <AnalyticsPage />
              </ProtectedRoute>
            }
          />
          <Route
            path="/admin/users"
            element={
              <ProtectedRoute allowedRoles={['ADMIN']}>
                <AdminPanel />
              </ProtectedRoute>
            }
          />
          <Route
            path="/admin"
            element={
              <ProtectedRoute allowedRoles={['ADMIN']}>
                <AdminPanel />
              </ProtectedRoute>
            }
          />
          <Route path="*" element={<DefaultEntryRedirect />} />
        </Routes>
      </Suspense>
    </Router>
  );
}

export default App;
