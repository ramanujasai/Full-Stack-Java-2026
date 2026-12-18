import React, { useCallback, useEffect, useState } from 'react';
import api, { getErrorMessage, getPageItems } from '../services/api';
import { formatLanguageLabel } from '../constants/languages';
import PortalLayout from '../components/PortalLayout';

const checklistLabels = [
  ['captionsOrTranscript', 'Captions or transcript'],
  ['keyboardNavigation', 'Keyboard navigation'],
  ['altText', 'Alternative text'],
  ['readableContrast', 'Readable contrast'],
  ['accessibleFormat', 'Accessible format'],
];

export default function ReviewDashboard() {
  const [user, setUser] = useState(null);
  const [queue, setQueue] = useState([]);
  const [history, setHistory] = useState([]);
  const [selected, setSelected] = useState(null);
  const [checklist, setChecklist] = useState({});
  const [comments, setComments] = useState('');
  const [error, setError] = useState('');
  const [loading, setLoading] = useState(true);
  const [saving, setSaving] = useState(false);
  const [completedThisSession, setCompletedThisSession] = useState(0);
  const [notice, setNotice] = useState('');

  useEffect(() => {
    try {
      setUser(JSON.parse(localStorage.getItem('user') || 'null'));
    } catch {
      setUser(null);
    }
  }, []);

  const loadQueue = useCallback(async () => {
    setLoading(true);
    setError('');
    const results = await Promise.allSettled([
      api.get('/reviews/queue', { params: { page: 0, size: 50 } }),
      api.get('/reviews/history', { params: { page: 0, size: 15 } }),
    ]);
    if (results[0].status === 'fulfilled') setQueue(getPageItems(results[0].value.data));
    else setError(getErrorMessage(results[0].reason, 'Could not load the review queue.'));
    if (results[1].status === 'fulfilled') setHistory(getPageItems(results[1].value.data));
    setLoading(false);
  }, []);

  useEffect(() => {
    loadQueue();
  }, [loadQueue]);

  const selectResource = (resource) => {
    setSelected(resource);
    setChecklist({});
    setComments('');
    setNotice('');
    setError('');
  };

  const submitReview = async (decision) => {
    if (!selected) return;
    if (decision === 'REJECTED' && !comments.trim()) {
      setError('Add reviewer feedback before rejecting a resource.');
      return;
    }
    if (decision === 'APPROVED' && checklistLabels.some(([key]) => !checklist[key])) {
      setError('Verify all five accessibility criteria before approving.');
      return;
    }
    setSaving(true);
    setError('');
    try {
      await api.patch(`/resources/${selected.id}/review`, {
        decision,
        checklist,
        comments: comments.trim(),
      });
      setQueue((current) => current.filter((item) => item.id !== selected.id));
      setSelected(null);
      setChecklist({});
      setComments('');
      setCompletedThisSession((current) => current + 1);
      setNotice(
        decision === 'APPROVED'
          ? 'Resource and all its language variants approved and published.'
          : 'Resource rejected. Contributor will see your feedback.'
      );
      const historyRes = await api.get('/reviews/history', { params: { page: 0, size: 15 } });
      setHistory(getPageItems(historyRes.data));
    } catch (requestError) {
      setError(getErrorMessage(requestError, 'Could not submit this review.'));
    } finally {
      setSaving(false);
    }
  };

  return (
    <PortalLayout user={user} title="Accessibility review">
      <div className="portal-content">
        <div className="portal-welcome">
          <div>
            <span className="portal-eyebrow">REVIEW WORKSPACE</span>
            <p>Verify accessibility metadata across all language variants before publishing a resource.</p>
          </div>
          <div className="d-flex gap-3">
            <div className="portal-stat" style={{ minHeight: 'auto', minWidth: '120px' }}>
              <span>Pending</span>
              <b>{queue.length}</b>
            </div>
            <div className="portal-stat" style={{ minHeight: 'auto', minWidth: '140px' }}>
              <span>Reviewed now</span>
              <b>{completedThisSession}</b>
            </div>
          </div>
        </div>

        {notice && <p className="portal-success" role="status">{notice}</p>}
        {error && <p className="portal-alert" role="alert">{error}</p>}

        <div className="portal-review-layout">
          <section className="portal-review-queue">
            <div className="portal-section-heading">
              <div>
                <span className="portal-eyebrow">WAITING FOR REVIEW</span>
                <h2>Submitted resources</h2>
              </div>
              <button className="portal-button portal-button-secondary" type="button" onClick={loadQueue}>
                Refresh
              </button>
            </div>
            {loading && <p className="portal-state">Loading review queue…</p>}
            {!loading && !error && queue.length === 0 && (
              <p className="portal-empty-inline">No resources are waiting for review.</p>
            )}
            {queue.map((resource) => (
              <button
                className={`portal-review-item ${selected?.id === resource.id ? 'is-selected' : ''}`}
                key={resource.id}
                type="button"
                onClick={() => selectResource(resource)}
              >
                <span className="portal-badge portal-badge-warn">{resource.status || 'PENDING_REVIEW'}</span>
                <strong>{resource.title}</strong>
                <small className="portal-meta">
                  {resource.topic} · {(resource.availableLanguages || []).join(', ').toUpperCase()}
                </small>
              </button>
            ))}

            {history.length > 0 && (
              <div className="mt-4">
                <div className="portal-section-heading">
                  <div>
                    <span className="portal-eyebrow">RECENT ACTIVITY</span>
                    <h2>Review history</h2>
                  </div>
                </div>
                {history.slice(0, 6).map((item) => (
                  <article className="portal-submission" key={item.id}>
                    <span className={`portal-badge ${item.decision === 'APPROVED' ? 'portal-badge-accent' : 'portal-badge-danger'}`}>
                      {item.decision}
                    </span>
                    <h3>{item.resourceTitle}</h3>
                    {item.comments && <p>{item.comments}</p>}
                  </article>
                ))}
              </div>
            )}
          </section>

          <section className="portal-panel">
            {!selected ? (
              <div className="portal-empty">
                <h2>Select a resource to review</h2>
                <p>Inspect all language variants and verify each accessibility criterion.</p>
              </div>
            ) : (
              <>
                <span className="portal-eyebrow">RESOURCE REVIEW (ALL VARIANTS)</span>
                <h2>{selected.title}</h2>
                <p className="portal-intro mt-2 mb-3">{selected.description || 'No description supplied.'}</p>

                <dl className="portal-review-facts">
                  <div><dt>Topic</dt><dd>{selected.topic || '—'}</dd></div>
                  <div><dt>Level</dt><dd>{selected.level}</dd></div>
                  <div><dt>Duration</dt><dd>{selected.durationMinutes || 0} min</dd></div>
                  <div><dt>Low bandwidth</dt><dd>{selected.lowBandwidth ? 'Available (≤ 10 MB)' : 'Standard'}</dd></div>
                  <div><dt>Contributor</dt><dd>{selected.creatorName || '—'}</dd></div>
                  <div><dt>Languages</dt><dd>{(selected.availableLanguages || []).join(', ').toUpperCase()}</dd></div>
                </dl>

                <div className="mb-3">
                  <span className="portal-eyebrow">LANGUAGE VARIANTS TO REVIEW</span>
                  <div className="portal-table-wrap mt-2">
                    <table className="portal-table">
                      <thead>
                        <tr>
                          <th scope="col">Language</th>
                          <th scope="col">Format</th>
                          <th scope="col">Size</th>
                          <th scope="col">Source</th>
                        </tr>
                      </thead>
                      <tbody>
                        {(selected.variants || []).map((v) => (
                          <tr key={v.id || v.languageCode}>
                            <td>{formatLanguageLabel(v.languageCode)}</td>
                            <td>{v.format}</td>
                            <td>{Number(v.fileSizeMb ?? 0).toFixed(1)} MB</td>
                            <td>
                              <a className="text-link" href={v.url} target="_blank" rel="noreferrer">
                                Inspect source ↗
                              </a>
                            </td>
                          </tr>
                        ))}
                      </tbody>
                    </table>
                  </div>
                </div>

                <div className="mb-3">
                  <span className="portal-eyebrow">CONTRIBUTOR SELF-REPORT</span>
                  <div className="portal-badge-row mt-2">
                    {checklistLabels.map(([key, label]) => {
                      const claimed = Boolean(selected.selfReportedChecklist?.[key]);
                      return (
                        <span key={key} className={`portal-badge ${claimed ? 'portal-badge-accent' : ''}`}>
                          {claimed ? '✓' : '✕'} {label}
                        </span>
                      );
                    })}
                  </div>
                </div>

                <fieldset className="portal-review-checklist">
                  <legend>Reviewer accessibility verification</legend>
                  {checklistLabels.map(([key, label]) => (
                    <label key={key} htmlFor={`rev-check-${key}`}>
                      <input
                        id={`rev-check-${key}`}
                        type="checkbox"
                        checked={Boolean(checklist[key])}
                        onChange={(e) => setChecklist((current) => ({ ...current, [key]: e.target.checked }))}
                      />
                      <span>{label}</span>
                    </label>
                  ))}
                </fieldset>

                <div className="portal-field mt-3">
                  <label htmlFor="review-comments">Feedback for contributor</label>
                  <textarea
                    id="review-comments"
                    className="portal-textarea"
                    rows="3"
                    value={comments}
                    onChange={(e) => setComments(e.target.value)}
                    placeholder="Explain what needs changing, or note verification details."
                  />
                </div>

                <div className="d-flex flex-wrap gap-2 mt-3">
                  <button
                    className="portal-button portal-button-primary"
                    type="button"
                    disabled={saving}
                    onClick={() => submitReview('APPROVED')}
                  >
                    {saving ? 'Submitting…' : 'Approve all variants'}
                  </button>
                  <button
                    className="portal-button portal-button-danger"
                    type="button"
                    disabled={saving}
                    onClick={() => submitReview('REJECTED')}
                  >
                    Reject resource
                  </button>
                </div>

                <p className="portal-meta mt-3">
                  Approval applies to the entire resource and all its language variants.
                </p>
              </>
            )}
          </section>
        </div>
      </div>
    </PortalLayout>
  );
}
