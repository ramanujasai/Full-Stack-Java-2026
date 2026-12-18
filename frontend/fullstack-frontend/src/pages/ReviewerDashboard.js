import React, { useCallback, useEffect, useState } from 'react';
import api, { getErrorMessage, getPageItems } from '../services/api';
import PortalLayout from '../components/PortalLayout';

const checklistLabels = [
  ['captionsOrTranscript', 'Captions or transcript'],
  ['keyboardNavigation', 'Keyboard navigation'],
  ['altText', 'Alternative text'],
  ['readableContrast', 'Readable contrast'],
  ['accessibleFormat', 'Accessible format'],
];

export default function ReviewerDashboard() {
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

  useEffect(() => { try { setUser(JSON.parse(localStorage.getItem('user') || 'null')); } catch { setUser(null); } }, []);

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

  useEffect(() => { loadQueue(); }, [loadQueue]);

  const selectResource = (resource) => {
    setSelected(resource);
    setChecklist({});
    setComments('');
    setNotice('');
    setError('');
  };

  const submitReview = async (decision) => {
    if (!selected) return;
    if (decision === 'CHANGES_REQUESTED' && !comments.trim()) {
      setError('Add reviewer feedback before requesting changes.');
      return;
    }
    if (decision === 'APPROVED' && checklistLabels.some(([key]) => !checklist[key])) {
      setError('Verify all five accessibility criteria before approving.');
      return;
    }
    setSaving(true);
    setError('');
    try {
      await api.patch(`/resources/${selected.id}/review`, { decision, checklist, comments: comments.trim() });
      setQueue((current) => current.filter((item) => item.id !== selected.id));
      setSelected(null);
      setChecklist({});
      setComments('');
      setCompletedThisSession((current) => current + 1);
      setNotice(decision === 'APPROVED' ? 'Resource approved and published.' : 'Changes requested. Contributor will see your feedback.');
      const historyRes = await api.get('/reviews/history', { params: { page: 0, size: 15 } });
      setHistory(getPageItems(historyRes.data));
    } catch (requestError) {
      setError(getErrorMessage(requestError, 'Could not submit this review.'));
    } finally { setSaving(false); }
  };

  return (
    <PortalLayout user={user} title="Accessibility review">
      <div className="portal-content">
        <div className="portal-welcome">
          <div><span className="portal-eyebrow">REVIEW WORKSPACE</span><p>Verify accessibility metadata before a resource is published.</p></div>
          <div className="portal-review-stats"><div><b>{queue.length}</b><span>Pending</span></div><div><b>{completedThisSession}</b><span>Reviewed this session</span></div></div>
        </div>
        {notice && <p className="portal-success" role="status">{notice}</p>}
        {error && <p className="portal-alert" role="alert">{error}</p>}
        <div className="portal-review-layout">
          <section className="portal-review-queue">
            <div className="portal-section-heading"><div><span className="portal-eyebrow">WAITING FOR REVIEW</span><h2>Submitted resources</h2></div><button className="portal-inline-action" type="button" onClick={loadQueue}>Refresh</button></div>
            {loading && <p className="portal-state">Loading review queue…</p>}
            {!loading && !error && queue.length === 0 && <p className="portal-empty-inline">No resources are waiting for review.</p>}
            {queue.map((resource) => (
              <button className={`portal-review-item ${selected?.id === resource.id ? 'is-selected' : ''}`} key={resource.id} type="button" onClick={() => selectResource(resource)}>
                <span className="portal-status status-submitted">{resource.status || 'SUBMITTED'}</span>
                <b>{resource.title}</b>
                <small>{resource.topic} · {resource.format} · {resource.language?.toUpperCase()}</small>
              </button>
            ))}

            {history.length > 0 && (
              <div className="portal-review-history">
                <div className="portal-section-heading portal-submission-path-heading">
                  <div><span className="portal-eyebrow">RECENT ACTIVITY</span><h2>Review history</h2></div>
                </div>
                {history.slice(0, 6).map((item) => (
                  <article className="portal-submission" key={item.id}>
                    <span className={`portal-status status-${String(item.decision || '').toLowerCase()}`}>{item.decision}</span>
                    <h3>{item.resourceTitle}</h3>
                    {item.comments && <p>{item.comments}</p>}
                  </article>
                ))}
              </div>
            )}
          </section>

          <section className="portal-panel portal-review-detail">
            {!selected ? (
              <div className="portal-review-placeholder"><span>✓</span><h2>Select a resource to review</h2><p>Review the submission details and verify each accessibility criterion.</p></div>
            ) : (
              <>
                <span className="portal-eyebrow">RESOURCE REVIEW</span>
                <h2>{selected.title}</h2>
                <p className="portal-review-description">{selected.description || 'No description supplied.'}</p>
                <dl className="portal-review-facts">
                  <div><dt>Topic</dt><dd>{selected.topic || '—'}</dd></div>
                  <div><dt>Language</dt><dd>{selected.language || '—'}</dd></div>
                  <div><dt>Level / format</dt><dd>{selected.level} · {selected.format}</dd></div>
                  <div><dt>Bandwidth</dt><dd>{selected.lowBandwidth ? 'Low-bandwidth friendly' : 'Standard access'}</dd></div>
                  <div><dt>Duration / size</dt><dd>{selected.durationMinutes || 0} min · {selected.fileSizeMb || 0} MB</dd></div>
                  <div><dt>Link</dt><dd>{selected.url ? <a href={selected.url} target="_blank" rel="noreferrer">Inspect source ↗</a> : '—'}</dd></div>
                </dl>

                <div className="portal-self-reported">
                  <span className="portal-eyebrow">CONTRIBUTOR SELF-REPORT</span>
                  <div className="portal-badge-row">
                    {checklistLabels.map(([key, label]) => {
                      const claimed = Boolean(selected.selfReportedChecklist?.[key]);
                      return (
                        <span key={key} className={`portal-status ${claimed ? 'status-approved' : ''}`}>
                          {claimed ? '✓' : '✕'} {label}
                        </span>
                      );
                    })}
                  </div>
                </div>

                <fieldset className="portal-review-checklist">
                  <legend>Reviewer accessibility verification</legend>
                  {checklistLabels.map(([key, label]) => (
                    <label key={key}>
                      <input type="checkbox" checked={Boolean(checklist[key])} onChange={(e) => setChecklist((current) => ({ ...current, [key]: e.target.checked }))} />
                      <span>{label}</span>
                    </label>
                  ))}
                </fieldset>
                <label className="portal-review-feedback">
                  <span>Feedback for contributor</span>
                  <textarea rows="3" value={comments} onChange={(e) => setComments(e.target.value)} placeholder="Explain what needs changing, or note verification details." />
                </label>
                <div className="portal-review-actions">
                  <button className="portal-button portal-button-primary" type="button" disabled={saving} onClick={() => submitReview('APPROVED')}>{saving ? 'Submitting…' : 'Approve resource'}</button>
                  <button className="portal-button portal-button-secondary" type="button" disabled={saving} onClick={() => submitReview('CHANGES_REQUESTED')}>Request changes</button>
                </div>
                <p className="portal-disclaimer">Checklist attributes remain self-reported until reviewed. Approval verifies metadata; it is not a guarantee of learning outcomes.</p>
              </>
            )}
          </section>
        </div>
      </div>
    </PortalLayout>
  );
}
