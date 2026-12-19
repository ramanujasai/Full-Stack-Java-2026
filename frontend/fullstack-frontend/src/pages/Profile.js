import React, { useState } from 'react';
import api, { getErrorMessage } from '../services/api';
import { getStoredUser, persistAuthSession, ROLE_LABELS, useRoles } from '../services/auth';
import { LANGUAGE_OPTIONS } from '../constants/languages';
import PortalLayout from '../components/PortalLayout';

export default function Profile() {
  const [user, setUser] = useState(() => getStoredUser());
  const { userRoles } = useRoles(user);
  const [name, setName] = useState(user?.name || '');
  const [preferredLanguage, setPreferredLanguage] = useState(user?.preferredLanguage || 'en');
  const [saving, setSaving] = useState(false);
  const [message, setMessage] = useState('');
  const [error, setError] = useState('');

  const handleSubmit = async (event) => {
    event.preventDefault();
    if (!name.trim()) {
      setError('Full name is required.');
      return;
    }
    setSaving(true);
    setError('');
    setMessage('');
    try {
      const { data } = await api.put('/auth/me', {
        name: name.trim(),
        preferredLanguage,
      });
      const existingToken = localStorage.getItem('token');
      const updated = persistAuthSession({ ...user, ...data, token: existingToken });
      setUser(updated);
      setMessage('Profile updated successfully.');
    } catch (requestError) {
      setError(getErrorMessage(requestError, 'Could not update your profile.'));
    } finally {
      setSaving(false);
    }
  };

  return (
    <PortalLayout user={user} title="Account settings">
      <div className="portal-content">
        <section className="portal-panel" style={{ maxWidth: '640px' }}>
          <div className="portal-section-heading">
            <div>
              <span className="portal-eyebrow">YOUR PROFILE</span>
              <h2>Personal details</h2>
            </div>
          </div>

          <p className="portal-meta mb-3">
            Signed in as <strong>{user?.email}</strong>
          </p>

          <div className="d-flex flex-wrap gap-2 mb-4" aria-label="Your assigned roles">
            {userRoles.map((r) => (
              <span key={r} className="portal-badge portal-badge-accent">
                {ROLE_LABELS[r] || r}
              </span>
            ))}
          </div>

          {message && <p className="portal-success" role="status">{message}</p>}
          {error && <p className="portal-alert" role="alert">{error}</p>}

          <form className="d-grid gap-3" onSubmit={handleSubmit}>
            <div className="portal-field">
              <label htmlFor="profile-name">Full name</label>
              <input
                id="profile-name"
                className="portal-input"
                type="text"
                value={name}
                onChange={(e) => setName(e.target.value)}
                required
                maxLength={120}
              />
            </div>

            <div className="portal-field">
              <label htmlFor="profile-language">Preferred language</label>
              <select
                id="profile-language"
                className="portal-select"
                value={preferredLanguage}
                onChange={(e) => setPreferredLanguage(e.target.value)}
              >
                {LANGUAGE_OPTIONS.map((lang) => (
                  <option key={lang.code} value={lang.code}>
                    {lang.label} ({lang.code})
                  </option>
                ))}
              </select>
            </div>

            <div>
              <button type="submit" className="portal-button portal-button-primary" disabled={saving}>
                {saving ? 'Saving…' : 'Save changes'}
              </button>
            </div>
          </form>
        </section>
      </div>
    </PortalLayout>
  );
}
