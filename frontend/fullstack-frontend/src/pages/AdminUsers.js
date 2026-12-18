import React, { useCallback, useEffect, useState } from 'react';
import api, { getErrorMessage, getPageItems } from '../services/api';
import PortalLayout from '../components/PortalLayout';

const ROLES = ['LEARNER', 'CONTRIBUTOR', 'REVIEWER', 'ADMIN'];
const RESOURCE_STATUSES = ['APPROVED', 'SUBMITTED', 'CHANGES_REQUESTED', 'DRAFT', 'ARCHIVED'];

export default function AdminUsers() {
  const [currentUser, setCurrentUser] = useState(null);
  const [users, setUsers] = useState([]);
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
    try { setCurrentUser(JSON.parse(localStorage.getItem('user') || 'null')); } catch { setCurrentUser(null); }
  }, []);

  const loadAdminData = useCallback(async () => {
    setLoading(true);
    setError('');
    const results = await Promise.allSettled([
      api.get('/admin/users', { params: { q: query || undefined, role: roleFilter || undefined } }),
      api.get('/admin/stats'),
      api.get('/admin/resources', { params: { page: 0, size: 50 } }),
    ]);

    if (results[0].status === 'fulfilled') setUsers(getPageItems(results[0].value.data));
    else setError(getErrorMessage(results[0].reason, 'User administration is not available from the API.'));

    if (results[1].status === 'fulfilled') setStats(results[1].value.data);
    if (results[2].status === 'fulfilled') setResources(getPageItems(results[2].value.data));
    setLoading(false);
  }, [query, roleFilter]);

  useEffect(() => { loadAdminData(); }, [loadAdminData]);

  const changeUserRole = async (userId, newRole) => {
    setBusyId(`role-${userId}`);
    setError('');
    setNotice('');
    try {
      const { data } = await api.patch(`/admin/users/${userId}/role`, { role: newRole });
      setUsers((curr) => curr.map((u) => (u.id === userId ? data : u)));
      setNotice(`Updated ${data.name || data.email} to ${data.role}.`);
      const statsRes = await api.get('/admin/stats');
      setStats(statsRes.data);
    } catch (requestError) {
      setError(getErrorMessage(requestError, 'Could not update user role.'));
    } finally { setBusyId(null); }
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
    } finally { setBusyId(null); }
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
    } finally { setBusyId(null); }
  };

  return (
    <PortalLayout user={currentUser} title="Platform administration">
      <div className="portal-content">
        <div className="portal-welcome">
          <div>
            <span className="portal-eyebrow">ADMINISTRATION</span>
            <p>Manage user roles, account status, accessibility review flow, and platform catalogue health.</p>
          </div>
          <div className="portal-tab-group" role="tablist" aria-label="Admin sections">
            <button type="button" role="tab" aria-selected={activeTab === 'users'} className={`portal-button ${activeTab === 'users' ? 'portal-button-primary' : 'portal-button-secondary'}`} onClick={() => setActiveTab('users')}>Users ({users.length})</button>
            <button type="button" role="tab" aria-selected={activeTab === 'resources'} className={`portal-button ${activeTab === 'resources' ? 'portal-button-primary' : 'portal-button-secondary'}`} onClick={() => setActiveTab('resources')}>Resources ({resources.length})</button>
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
              <div><span className="portal-eyebrow">ACCESS CONTROL</span><h2>Platform users</h2></div>
              <div className="portal-admin-filters">
                <input
                  type="search"
                  value={query}
                  onChange={(e) => setQuery(e.target.value)}
                  placeholder="Search name or email"
                  aria-label="Search users"
                />
                <select value={roleFilter} onChange={(e) => setRoleFilter(e.target.value)} aria-label="Filter by role">
                  <option value="">All roles</option>
                  {ROLES.map((role) => <option key={role} value={role}>{role}</option>)}
                </select>
              </div>
            </div>

            {loading && <p className="portal-state">Loading users…</p>}
            {!loading && users.length === 0 && <p className="portal-empty-inline">No matching user records found.</p>}

            <div className="portal-admin-list">
              {users.map((account) => {
                const isSelf = currentUser?.id === account.id;
                return (
                  <article className="portal-admin-row" key={account.id}>
                    <div className="portal-admin-identity">
                      <h3>{account.name || account.email} {isSelf && <span className="portal-status status-approved">YOU</span>}</h3>
                      <p>{account.email} · Language: {(account.preferredLanguage || 'en').toUpperCase()}</p>
                    </div>
                    <div className="portal-admin-controls">
                      <span className={`portal-status ${account.active ? 'status-approved' : 'status-changes_requested'}`}>
                        {account.active ? 'ACTIVE' : 'INACTIVE'}
                      </span>
                      <select
                        aria-label={`Role for ${account.email}`}
                        value={account.role}
                        disabled={isSelf || busyId === `role-${account.id}`}
                        onChange={(e) => changeUserRole(account.id, e.target.value)}
                      >
                        {ROLES.map((role) => <option key={role} value={role}>{role}</option>)}
                      </select>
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
              <div><span className="portal-eyebrow">CATALOGUE MODERATION</span><h2>All submitted resources</h2></div>
            </div>
            {loading && <p className="portal-state">Loading resources…</p>}
            {!loading && resources.length === 0 && <p className="portal-empty-inline">No resources found.</p>}
            <div className="portal-admin-list">
              {resources.map((res) => (
                <article className="portal-admin-row" key={res.id}>
                  <div className="portal-admin-identity">
                    <h3>{res.title}</h3>
                    <p>{res.topic} · {res.format} · {(res.language || 'en').toUpperCase()} · by {res.creatorName || 'Contributor'}</p>
                  </div>
                  <div className="portal-admin-controls">
                    <span className={`portal-status status-${String(res.status || '').toLowerCase()}`}>{res.status}</span>
                    <select
                      aria-label={`Status for ${res.title}`}
                      value={res.status}
                      disabled={busyId === `res-${res.id}`}
                      onChange={(e) => changeResourceStatus(res.id, e.target.value)}
                    >
                      {RESOURCE_STATUSES.map((s) => <option key={s} value={s}>{s}</option>)}
                    </select>
                  </div>
                </article>
              ))}
            </div>
          </section>
        )}
      </div>
    </PortalLayout>
  );
}
