import React from 'react';
import { BrowserRouter as Router, Navigate, Route, Routes } from 'react-router-dom';
import Login from './pages/Login';
import Register from './pages/Register';
import LearnerDashboard from './pages/LearnerDashboard';
import ContributorDashboard from './pages/ContributorDashboard';
import ReviewerDashboard from './pages/ReviewerDashboard';
import Resources from './pages/Resources';
import LearningPaths from './pages/LearningPaths';
import Unauthorized from './pages/Unauthorized';
import AdminUsers from './pages/AdminUsers';
import ProtectedRoute from './components/ProtectedRoute';
import { dashboardPathForRole } from './services/auth';

function DashboardRedirect() {
  if (!localStorage.getItem('token')) return <Navigate to="/login" replace />;
  let user = null;
  try { user = JSON.parse(localStorage.getItem('user') || 'null'); } catch { /* route guard handles invalid sessions */ }
  return <Navigate to={dashboardPathForRole(user?.role)} replace />;
}

function App() {
  return (
    <Router future={{ v7_startTransition: true, v7_relativeSplatPath: true }}>
      <Routes>
        <Route path="/" element={<Navigate to="/resources" replace />} />
        <Route path="/login" element={<Login />} />
        <Route path="/register" element={<Register />} />
        <Route path="/home" element={<DashboardRedirect />} />
        <Route path="/resources" element={<Resources />} />
        <Route path="/paths" element={<LearningPaths />} />
        <Route path="/unauthorized" element={<Unauthorized />} />
        <Route path="/dashboard" element={<ProtectedRoute allowedRoles={['LEARNER']}><LearnerDashboard /></ProtectedRoute>} />
        <Route path="/contributor" element={<ProtectedRoute allowedRoles={['CONTRIBUTOR']}><ContributorDashboard /></ProtectedRoute>} />
        <Route path="/contributor/dashboard" element={<ProtectedRoute allowedRoles={['CONTRIBUTOR']}><ContributorDashboard /></ProtectedRoute>} />
        <Route path="/reviewer" element={<ProtectedRoute allowedRoles={['REVIEWER']}><ReviewerDashboard /></ProtectedRoute>} />
        <Route path="/admin/users" element={<ProtectedRoute allowedRoles={['ADMIN']}><AdminUsers /></ProtectedRoute>} />
        <Route path="*" element={<Navigate to="/" replace />} />
      </Routes>
    </Router>
  );
}

export default App;
