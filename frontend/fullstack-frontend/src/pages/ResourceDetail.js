import React, { useEffect, useState } from 'react';
import { Link, useParams } from 'react-router-dom';
import api, { getErrorMessage } from '../services/api';
import { formatLanguageLabel } from '../constants/languages';
import PortalLayout from '../components/PortalLayout';

const checklistEntries = [
  ['captionsOrTranscript', 'Captions / transcript'],
  ['keyboardNavigation', 'Keyboard navigation'],
  ['altText', 'Alternative text'],
  ['readableContrast', 'Readable contrast'],
  ['accessibleFormat', 'Accessible format'],
];

export default function ResourceDetail() {
  const { id } = useParams();
  const [user, setUser] = useState(null);
  const [resource, setResource] = useState(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [bookmarkError, setBookmarkError] = useState('');
  const isAuthenticated = Boolean(localStorage.getItem('token') && user);

  useEffect(() => {
    try {
      setUser(JSON.parse(localStorage.getItem('user') || 'null'));
    } catch {
      setUser(null);
    }
  }, []);

  useEffect(() => {
    let active = true;
    setLoading(true);
    setError('');
    api.get(`/resources/${id}`)
      .then(({ data }) => {
        if (active) setResource(data);
        api.post(`/resources/${id}/view`).catch(() => {});
      })
      .catch((requestError) => {
        if (active) setError(getErrorMessage(requestError, 'Could not load resource details.'));
      })
      .finally(() => {
        if (active) setLoading(false);
      });
    return () => {
      active = false;
    };
  }, [id]);

  const toggleBookmark = async () => {
    if (!resource) return;
    setBookmarkError('');
    try {
      if (resource.bookmarkedByCurrentUser) {
        await api.delete(`/resources/${resource.id}/bookmarks`);
      } else {
        await api.post(`/resources/${resource.id}/bookmarks`);
      }
      setResource((curr) => (curr ? { ...curr, bookmarkedByCurrentUser: !curr.bookmarkedByCurrentUser } : null));
    } catch (requestError) {
      setBookmarkError(getErrorMessage(requestError, 'Could not update bookmark.'));
    }
  };

  return (
    <PortalLayout user={user} title={resource ? resource.title : 'Resource details'}>
      <div className="portal-content">
        <p className="mb-3">
          <Link className="text-link" to="/resources">← Back to discovery catalogue</Link>
        </p>

        {loading && <p className="portal-state" role="status">Loading resource details…</p>}
        {error && <div className="portal-alert" role="alert">{error}</div>}
        {bookmarkError && <div className="portal-alert" role="alert">{bookmarkError}</div>}

        {!loading && resource && (
          <div className="d-grid gap-4">
            <section className="portal-panel">
              <div className="d-flex flex-wrap justify-content-between align-items-start gap-3 mb-3">
                <div>
                  <span className="portal-eyebrow">{resource.topic} · {resource.level}</span>
                  <h2 className="mt-1">{resource.title}</h2>
                </div>
                <div className="d-flex flex-wrap gap-2">
                  {resource.lowBandwidth && (
                    <span className="portal-badge portal-badge-accent">Low bandwidth available</span>
                  )}
                  <span className={`portal-badge ${resource.accessibilityVerified ? 'portal-badge-accent' : 'portal-badge-warn'}`}>
                    {resource.accessibilityVerified ? '✓ Accessibility verified' : 'Self-reported metadata'}
                  </span>
                  {isAuthenticated && (
                    <button type="button" className="portal-button portal-button-secondary" onClick={toggleBookmark}>
                      {resource.bookmarkedByCurrentUser ? 'Saved ★' : 'Bookmark ☆'}
                    </button>
                  )}
                </div>
              </div>

              <p className="portal-intro mb-3">{resource.description || 'No description provided.'}</p>

              <dl className="portal-review-facts">
                <div><dt>Topic</dt><dd>{resource.topic}</dd></div>
                <div><dt>Level</dt><dd>{resource.level}</dd></div>
                <div><dt>Estimated duration</dt><dd>{resource.durationMinutes || 0} minutes</dd></div>
                <div><dt>Contributor</dt><dd>{resource.creatorName || 'OpenPath contributor'}</dd></div>
                <div><dt>Status</dt><dd>{resource.status}</dd></div>
                <div><dt>Views</dt><dd>{resource.viewCount || 0}</dd></div>
              </dl>

              <div className="mt-3">
                <span className="portal-eyebrow">
                  {resource.accessibilityVerified ? 'VERIFIED ACCESSIBILITY ATTRIBUTES' : 'CONTRIBUTOR-REPORTED ACCESSIBILITY'}
                </span>
                <div className="portal-badge-row mt-2">
                  {checklistEntries.map(([key, label]) => {
                    const ok = Boolean(resource.selfReportedChecklist?.[key]);
                    return (
                      <span key={key} className={`portal-badge ${ok ? 'portal-badge-accent' : ''}`}>
                        {ok ? '✓' : '—'} {label}
                      </span>
                    );
                  })}
                </div>
              </div>
            </section>

            <section className="portal-panel" aria-labelledby="variants-heading">
              <div className="portal-section-heading">
                <div>
                  <span className="portal-eyebrow">LANGUAGE VARIANTS</span>
                  <h2 id="variants-heading">Available languages & access links ({resource.variants?.length || 0})</h2>
                </div>
              </div>

              {!resource.variants?.length ? (
                <p className="portal-empty-inline">No language variants available for this resource.</p>
              ) : (
                <div className="portal-table-wrap">
                  <table className="portal-table">
                    <thead>
                      <tr>
                        <th scope="col">Language</th>
                        <th scope="col">Format</th>
                        <th scope="col">File size</th>
                        <th scope="col">Connectivity</th>
                        <th scope="col">Access</th>
                      </tr>
                    </thead>
                    <tbody>
                      {resource.variants.map((variant) => (
                        <tr key={variant.id || variant.languageCode}>
                          <td className="fw-bold">{formatLanguageLabel(variant.languageCode)}</td>
                          <td>
                            <span className="portal-badge">{variant.format}</span>
                          </td>
                          <td>{Number(variant.fileSizeMb ?? 0).toFixed(1)} MB</td>
                          <td>
                            {variant.lowBandwidth ? (
                              <span className="portal-badge portal-badge-accent">Low bandwidth (≤ 10 MB)</span>
                            ) : (
                              <span className="portal-badge">Standard</span>
                            )}
                          </td>
                          <td>
                            <a
                              className="portal-button portal-button-primary"
                              href={variant.url}
                              target="_blank"
                              rel="noreferrer"
                            >
                              Open / Download ↗
                            </a>
                          </td>
                        </tr>
                      ))}
                    </tbody>
                  </table>
                </div>
              )}

              <p className="portal-meta mt-3">
                External URLs are validated for format only; OpenPath does not claim ownership of linked third-party content.
              </p>
            </section>
          </div>
        )}
      </div>
    </PortalLayout>
  );
}
