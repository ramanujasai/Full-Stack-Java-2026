import React, { useEffect, useState } from 'react';
import api, { getErrorMessage } from '../services/api';
import PortalLayout from '../components/PortalLayout';

export default function AdminUsers() {
  const [user, setUser] = useState(null);
  const [users, setUsers] = useState([]);
  const [error, setError] = useState('');
  const [loading, setLoading] = useState(true);
  useEffect(() => {
    try { setUser(JSON.parse(localStorage.getItem('user') || 'null')); } catch { setUser(null); }
    api.get('/admin/users').then(({ data }) => setUsers(Array.isArray(data) ? data : data.content || [])).catch((requestError) => setError(getErrorMessage(requestError, 'User administration is not available from the API.'))).finally(() => setLoading(false));
  }, []);
  return <PortalLayout user={user} title="User administration"><div className="portal-content"><section className="portal-panel"><div className="portal-section-heading"><div><span className="portal-eyebrow">ADMINISTRATION</span><h2>Platform users</h2></div></div>{error && <p className="portal-alert" role="alert">{error}</p>}{loading && <p className="portal-state">Loading users…</p>}{!loading && !error && users.length === 0 && <p className="portal-empty-inline">No user records found.</p>}{users.map((account) => <article className="portal-submission" key={account.id}><h3>{account.name || account.email}</h3><p>{account.email} · {account.role}</p></article>)}</section></div></PortalLayout>;
}
