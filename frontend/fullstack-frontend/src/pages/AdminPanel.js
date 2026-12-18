import React, { useCallback, useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import api, { getErrorMessage, getPageItems } from '../services/api';
import { getStoredUser, getUserRoles, ROLE_LABELS } from '../services/auth';
import PortalLayout from '../components/PortalLayout';

const ROLES = ['LEARNER', 'CONTRIBUTOR', 'REVIEWER', 'ADMIN'];
const RESOURCE_STATUSES = ['APPROVED', 'PENDING_REVIEW', 'REJECTED', 'DRAFT'];

export default function AdminPanel() {
  const [currentUser, setCurrentUser] = useState(null);
  const [users, setUsers] = useState([]);
  const [editingUser, setEditingUser] = useState(null);
  const [modalRoles, setModalRoles] = useState([]);
  const [resources, setResources] = useState([]);
  const [stats, setStats] = useState(null);
  const [query, setQuery] = useState('');
  const [roleFilter, setRoleFilter] = useState('');
  const [activeTab, setActiveTab] = useState('users');
  const [error, setError] = useState('');
  const [notice, setNotice] = useState('');
  const [loading, setLoading] = useState(true);
  const [busyId, setBusyId] = useState(null);

  useEffect(() => {
    setCurrentUser(getStoredUser());
  }, []);

  const loadAdminData = useCallback(async () => {
    setLoading(true);
    setError('');
    const results = await Promise.allSettled([
      api.get('/admin/users', { params: { q: query || undefined, role: roleFilter || undefined } }),
      api.get('/admin/stats'),
      api.get('/admin/resources', { params: { page: 0, size: 50 } }),
    ]);

    if (results[0].status === 'fulfilled') {
      setUsers(getPageItems(results[0].value.data));
    } else {
      setError(getErrorMessage(results[0].reason, 'User administration is not available from the API.'));
    }

    if (results[1].status === 'fulfilled') setStats(results[1].value.data);
    if (results[2].status === 'fulfilled') setResources(getPageItems(results[2].value.data));
    setLoading(false);
  }, [query, roleFilter]);

  useEffect(() => {
    loadAdminData();
  }, [loadAdminData]);

  const openEditRolesModal = (account) => {
    setEditingUser(account);
    setModalRoles(getUserRoles(account));
    setError('');
  };

  const toggleModalRole = (role) => {
    setModalRoles((curr) => (curr.includes(role) ? curr.filter((r) => r !== role) : [...curr, role]));
  };

  const saveModalRoles = async (event) => {
    event.preventDefault();
    if (!editingUser) return;
    if (modalRoles.length === 0) {
      setError('Select at least one role for this user.');
      return;
    }
    setBusyId(`role-${editingUser.id}`);
    setError('');
    setNotice('');
    try {
      const { data } = await api.patch(`/admin/users/${editingUser.id}/roles`, {
        roles: modalRoles,
      });
      setUsers((curr) => curr.map((u) => (u.id === editingUser.id ? data : u)));
      setNotice(`Updated roles for ${data.name || data.email} to ${getUserRoles(data).join(', ')}.`);
      setEditingUser(null);
      const statsRes = await api.get('/admin/stats');
      setStats(statsRes.data);
    } catch (requestError) {
      setError(getErrorMessage(requestError, 'Could not update user roles.'));
    } finally {
      setBusyId(null);
    }
  };

  const toggleUserStatus = async (account) => {
    setBusyId(`status-${account.id}`);
    setError('');
    setNotice('');
    try {
      const { data } = await api.patch(`/admin/users/${account.id}/status`, { active: !account.active });
      setUsers((curr) => curr.map((u) => (u.id === account.id ? data : u)));
      setNotice(`${data.name || data.email} is now ${data.active ? 'active' : 'deactivated'}.`);
    } catch (requestError) {
      setError(getErrorMessage(requestError, 'Could not update account status.'));
    } finally {
      setBusyId(null);
    }
  };

  const changeResourceStatus = async (resourceId, status) => {
    setBusyId(`res-${resourceId}`);
    setError('');
    setNotice('');
    try {
      const { data } = await api.patch(`/admin/resources/${resourceId}/status`, { status });
      setResources((curr) => curr.map((r) => (r.id === resourceId ? data : r)));
      setNotice(`Updated "${data.title}" status to ${data.status}.`);
    } catch (requestError) {
      setError(getErrorMessage(requestError, 'Could not update resource status.'));
    } finally {
      setBusyId(null);
    }
  };

  return (
    <PortalLayout user={currentUser} title="Platform administration">
      <div className="portal-content">
        <div className="portal-welcome">
          <div>
            <span className="portal-eyebrow">ADMINISTRATION</span>
            <p>Assign multiple roles per user, manage account status, and oversee multi-language resources.</p>
          </div>
          <div className="d-flex flex-wrap gap-2" role="tablist" aria-label="Admin sections">
            <button
              type="button"
              role="tab"
              aria-selected={activeTab === 'users'}
              className={`portal-button ${activeTab === 'users' ? 'portal-button-primary' : 'portal-button-secondary'}`}
              onClick={() => setActiveTab('users')}
            >
              Users ({users.length})
            </button>
            <button
              type="button"
              role="tab"
              aria-selected={activeTab === 'resources'}
              className={`portal-button ${activeTab === 'resources' ? 'portal-button-primary' : 'portal-button-secondary'}`}
              onClick={() => setActiveTab('resources')}
            >
              Resources ({resources.length})
            </button>
            <Link className="portal-button portal-button-secondary" to="/analytics">
              View analytics →
            </Link>
          </div>
        </div>

        <div className="portal-stat-grid">
          <div className="portal-stat"><span>Total users</span><b>{stats ? stats.totalUsers : '—'}</b></div>
          <div className="portal-stat"><span>Approved resources</span><b>{stats ? stats.approvedResources : '—'}</b></div>
          <div className="portal-stat"><span>Pending reviews</span><b>{stats ? stats.pendingReviews : '—'}</b></div>
          <div className="portal-stat"><span>Path enrollments</span><b>{stats ? stats.totalEnrollments : '—'}</b></div>
        </div>

        {notice && <p className="portal-success" role="status">{notice}</p>}
        {error && <p className="portal-alert" role="alert">{error}</p>}

        {activeTab === 'users' && (
          <section className="portal-panel">
            <div className="portal-section-heading">
              <div>
                <span className="portal-eyebrow">MULTI-ROLE ACCESS CONTROL</span>
                <h2>Platform users</h2>
              </div>
              <div className="d-flex flex-wrap gap-2 portal-admin-filters">
                <label htmlFor="admin-user-search" className="visually-hidden">Search users</label>
                <input
                  id="admin-user-search"
                  type="search"
                  value={query}
                  onChange={(e) => setQuery(e.target.value)}
                  placeholder="Search name or email"
                  aria-label="Search users"
                  style={{ width: '240px' }}
                />
                <label htmlFor="admin-role-filter" className="visually-hidden">Filter by role</label>
                <select
                  id="admin-role-filter"
                  value={roleFilter}
                  onChange={(e) => setRoleFilter(e.target.value)}
                  aria-label="Filter by role"
                  style={{ width: '160px' }}
                >
                  <option value="">All roles</option>
                  {ROLES.map((role) => (
                    <option key={role} value={role}>{role}</option>
                  ))}
                </select>
              </div>
            </div>

            {loading && <p className="portal-state">Loading users…</p>}
            {!loading && users.length === 0 && <p className="portal-empty-inline">No matching user records found.</p>}

            <div>
              {users.map((account) => {
                const isSelf = currentUser?.id === account.id;
                const savedRoles = getUserRoles(account);

                return (
                  <article className="portal-admin-row" key={account.id}>
                    <div>
                      <h3 className="m-0 mb-1" style={{ fontSize: '1.125rem' }}>
                        {account.name || account.email} {isSelf && <span className="portal-badge portal-badge-accent">YOU</span>}
                      </h3>
                      <p className="portal-meta mb-2">
                        {account.email} · Language: {(account.preferredLanguage || 'en').toUpperCase()}
                      </p>
                      <div className="d-flex flex-wrap gap-2" aria-label={`Assigned roles for ${account.email}`}>
                        {savedRoles.map((r) => (
                          <span key={r} className="portal-badge portal-badge-accent">
                            {ROLE_LABELS[r] || r}
                          </span>
                        ))}
                      </div>
                    </div>
                    <div className="d-flex align-items-center flex-wrap gap-2 portal-admin-controls">
                      <span className={`portal-badge ${account.active ? 'portal-badge-accent' : 'portal-badge-danger'}`}>
                        {account.active ? 'ACTIVE' : 'INACTIVE'}
                      </span>
                      <button
                        type="button"
                        className="portal-button portal-button-primary"
                        onClick={() => openEditRolesModal(account)}
                      >
                        Edit roles
                      </button>
                      <button
                        type="button"
                        className="portal-button portal-button-secondary"
                        disabled={isSelf || busyId === `status-${account.id}`}
                        onClick={() => toggleUserStatus(account)}
                      >
                        {account.active ? 'Deactivate' : 'Activate'}
                      </button>
                    </div>
                  </article>
                );
              })}
            </div>
          </section>
        )}

        {activeTab === 'resources' && (
          <section className="portal-panel">
            <div className="portal-section-heading">
              <div>
                <span className="portal-eyebrow">CATALOGUE MODERATION</span>
                <h2>All submitted resources</h2>
              </div>
            </div>
            {loading && <p className="portal-state">Loading resources…</p>}
            {!loading && resources.length === 0 && <p className="portal-empty-inline">No resources found.</p>}
            <div>
              {resources.map((res) => (
                <article className="portal-admin-row" key={res.id}>
                  <div>
                    <h3 className="m-0 mb-1" style={{ fontSize: '1.125rem' }}>{res.title}</h3>
                    <p className="portal-meta">
                      {res.topic} · {res.level} · Languages: {(res.availableLanguages || []).join(', ').toUpperCase() || '—'} · by {res.creatorName || 'Contributor'}
                    </p>
                  </div>
                  <div className="d-flex align-items-center flex-wrap gap-2 portal-admin-controls">
                    <span className={`portal-badge ${res.status === 'APPROVED' ? 'portal-badge-accent' : res.status === 'REJECTED' ? 'portal-badge-danger' : 'portal-badge-warn'}`}>
                      {res.status}
                    </span>
                    <select
                      aria-label={`Status for ${res.title}`}
                      value={res.status}
                      disabled={busyId === `res-${res.id}`}
                      onChange={(e) => changeResourceStatus(res.id, e.target.value)}
                      style={{ width: '190px' }}
                    >
                      {RESOURCE_STATUSES.map((s) => (
                        <option key={s} value={s}>{s}</option>
                      ))}
                    </select>
                  </div>
                </article>
              ))}
            </div>
          </section>
        )}
      </div>

      {editingUser && (
        <div
          className="portal-modal-backdrop"
          role="dialog"
          aria-modal="true"
          aria-labelledby="edit-roles-title"
          onClick={() => setEditingUser(null)}
        >
          <form
            className="portal-modal"
            onClick={(e) => e.stopPropagation()}
            onSubmit={saveModalRoles}
          >
            <div className="portal-section-heading">
              <div>
                <span className="portal-eyebrow">ASSIGN ROLES</span>
                <h2 id="edit-roles-title">Edit roles for {editingUser.name || editingUser.email}</h2>
              </div>
              <button
                type="button"
                className="portal-button portal-button-secondary"
                onClick={() => setEditingUser(null)}
              >
                Cancel
              </button>
            </div>
            <p className="portal-meta mb-3">
              Select all roles this account should hold simultaneously.
            </p>
            <fieldset className="portal-checklist mb-4">
              <legend>Roles</legend>
              {ROLES.map((role) => {
                const isSelfAdmin = currentUser?.id === editingUser.id && role === 'ADMIN';
                const checked = modalRoles.includes(role);
                return (
                  <label key={role} htmlFor={`modal-role-${role}`}>
                    <input
                      id={`modal-role-${role}`}
                      type="checkbox"
                      checked={checked}
                      disabled={isSelfAdmin}
                      onChange={() => toggleModalRole(role)}
                    />
                    <span>{ROLE_LABELS[role] || role} ({role})</span>
                  </label>
                );
              })}
            </fieldset>
            <div className="d-flex justify-content-end gap-2">
              <button
                type="button"
                className="portal-button portal-button-secondary"
                onClick={() => setEditingUser(null)}
              >
                Close
              </button>
              <button
                type="submit"
                className="portal-button portal-button-primary"
                disabled={busyId === `role-${editingUser.id}`}
              >
                {busyId === `role-${editingUser.id}` ? 'Saving…' : 'Save roles'}
              </button>
            </div>
          </form>
        </div>
      )}
    </PortalLayout>
  );
}
