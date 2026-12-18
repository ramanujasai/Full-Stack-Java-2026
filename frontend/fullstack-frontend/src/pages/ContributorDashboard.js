import React, { useCallback, useEffect, useState } from 'react';
import api, { getErrorMessage, getPageItems } from '../services/api';
import PortalLayout from '../components/PortalLayout';

const checklistDefaults = { captionsOrTranscript: false, keyboardNavigation: false, altText: false, readableContrast: false, accessibleFormat: false };
const emptyResource = { title: '', topic: '', description: '', language: 'en', level: 'BEGINNER', format: 'ARTICLE', durationMinutes: '', url: '', fileSizeMb: '', lowBandwidth: false, saveAsDraft: false, checklist: checklistDefaults };

export default function ContributorDashboard() {
  const [user, setUser] = useState(null);
  const [resources, setResources] = useState([]);
  const [approved, setApproved] = useState([]);
  const [paths, setPaths] = useState([]);
  const [form, setForm] = useState(emptyResource);
  const [editingId, setEditingId] = useState(null);
  const [pathForm, setPathForm] = useState({ title: '', description: '', topic: '', language: 'en', level: 'BEGINNER', sequentialPrereqs: true, resourceIds: [] });
  const [error, setError] = useState('');
  const [message, setMessage] = useState('');
  const [pathMessage, setPathMessage] = useState('');
  const [loading, setLoading] = useState(true);
  const [saving, setSaving] = useState(false);

  useEffect(() => { try { setUser(JSON.parse(localStorage.getItem('user') || 'null')); } catch { setUser(null); } }, []);

  const loadData = useCallback(async () => {
    setLoading(true);
    setError('');
    const results = await Promise.allSettled([
      api.get('/resources/mine', { params: { page: 0, size: 50 } }),
      api.get('/resources', { params: { status: 'APPROVED', page: 0, size: 50 } }),
      api.get('/learning-paths/mine', { params: { page: 0, size: 50 } }),
    ]);
    if (results[0].status === 'fulfilled') setResources(getPageItems(results[0].value.data));
    if (results[1].status === 'fulfilled') setApproved(getPageItems(results[1].value.data));
    if (results[2].status === 'fulfilled') setPaths(getPageItems(results[2].value.data));
    const failed = results.find((result) => result.status === 'rejected');
    if (failed) setError(getErrorMessage(failed.reason, 'Some contributor data could not be loaded.'));
    setLoading(false);
  }, []);

  useEffect(() => { loadData(); }, [loadData]);

  const updateForm = (event) => setForm((current) => ({ ...current, [event.target.name]: event.target.type === 'checkbox' ? event.target.checked : event.target.value }));
  const updateChecklist = (key) => setForm((current) => ({ ...current, checklist: { ...current.checklist, [key]: !current.checklist[key] } }));
  const resetForm = () => { setForm({ ...emptyResource, checklist: { ...checklistDefaults } }); setEditingId(null); };

  const startEdit = (resource) => {
    setEditingId(resource.id);
    setForm({
      title: resource.title || '', topic: resource.topic || '', description: resource.description || '',
      language: resource.language || 'en', level: resource.level || 'BEGINNER', format: resource.format || 'ARTICLE',
      durationMinutes: resource.durationMinutes || '', url: resource.url || '', fileSizeMb: resource.fileSizeMb || '',
      lowBandwidth: Boolean(resource.lowBandwidth), saveAsDraft: resource.status === 'DRAFT',
      checklist: resource.selfReportedChecklist || { ...checklistDefaults },
    });
    setMessage('');
    window.scrollTo({ top: 0, behavior: 'smooth' });
  };

  const deleteDraft = async (resourceId) => {
    setError('');
    try {
      await api.delete(`/resources/${resourceId}`);
      setResources((curr) => curr.filter((r) => r.id !== resourceId));
      if (editingId === resourceId) resetForm();
    } catch (requestError) {
      setError(getErrorMessage(requestError, 'Could not delete draft.'));
    }
  };

  const submitResource = async (event) => {
    event.preventDefault();
    setSaving(true);
    setMessage('');
    setError('');
    const payload = {
      ...form,
      durationMinutes: Number(form.durationMinutes),
      fileSizeMb: Number(form.fileSizeMb || 0),
    };
    try {
      if (editingId) await api.put(`/resources/${editingId}`, payload);
      else await api.post('/resources', payload);
      setMessage(editingId ? 'Resource updated and sent for review.' : form.saveAsDraft ? 'Draft saved.' : 'Resource submitted for review.');
      resetForm();
      await loadData();
    } catch (requestError) {
      setError(getErrorMessage(requestError, 'Could not save this resource.'));
    } finally { setSaving(false); }
  };

  const createPath = async (event) => {
    event.preventDefault();
    setPathMessage('');
    setError('');
    const selected = pathForm.resourceIds;
    if (!selected.length) { setPathMessage('Select at least one approved resource.'); return; }
    try {
      await api.post('/learning-paths', {
        title: pathForm.title,
        description: pathForm.description,
        topic: pathForm.topic,
        language: pathForm.language,
        level: pathForm.level,
        items: selected.map((resourceId, index) => ({
          resourceId: Number(resourceId),
          sequenceNo: index + 1,
          prerequisiteSequenceNo: pathForm.sequentialPrereqs && index > 0 ? index : null,
        })),
      });
      setPathMessage('Learning path created and published.');
      setPathForm({ title: '', description: '', topic: '', language: 'en', level: 'BEGINNER', sequentialPrereqs: true, resourceIds: [] });
      await loadData();
    } catch (requestError) {
      setError(getErrorMessage(requestError, 'Could not create the learning path.'));
    }
  };

  const deletePath = async (pathId) => {
    setError('');
    try {
      await api.delete(`/learning-paths/${pathId}`);
      setPaths((curr) => curr.filter((p) => p.id !== pathId));
    } catch (requestError) {
      setError(getErrorMessage(requestError, 'Could not delete learning path.'));
    }
  };

  const togglePathResource = (id) => {
    const value = String(id);
    setPathForm((current) => ({
      ...current,
      resourceIds: current.resourceIds.includes(value)
        ? current.resourceIds.filter((item) => item !== value)
        : [...current.resourceIds, value],
    }));
  };

  return (
    <PortalLayout user={user} title="Contributor studio">
      <div className="portal-content">
        <div className="portal-welcome"><div><span className="portal-eyebrow">CONTRIBUTOR WORKSPACE</span><p>Share useful resources, provide accessibility details, and assemble them into learning paths.</p></div><div className="portal-stat-chip">{resources.length} submissions · {paths.length} paths</div></div>
        {error && <p className="portal-alert" role="alert">{error}</p>}
        <div className="portal-contributor-grid">
          <div className="portal-contributor-main">
            <section className="portal-panel">
              <div className="portal-section-heading"><div><span className="portal-eyebrow">RESOURCE DETAILS</span><h2>{editingId ? 'Edit resource' : 'Submit a resource'}</h2></div></div>
              {message && <p className="portal-success" role="status">{message}</p>}
              <form className="portal-form-grid" onSubmit={submitResource}>
                <label><span>Title *</span><input name="title" value={form.title} onChange={updateForm} required maxLength="255" /></label>
                <label><span>Topic *</span><input name="topic" value={form.topic} onChange={updateForm} required /></label>
                <label className="portal-field-wide"><span>Description</span><textarea name="description" value={form.description} onChange={updateForm} rows="3" /></label>
                <label><span>Resource URL *</span><input type="url" name="url" value={form.url} onChange={updateForm} required placeholder="https://" /></label>
                <label><span>Format *</span><select name="format" value={form.format} onChange={updateForm}><option value="VIDEO">Video</option><option value="ARTICLE">Article</option><option value="PDF">PDF</option><option value="INTERACTIVE">Interactive</option><option value="AUDIO">Audio</option><option value="TEXT">Text</option></select></label>
                <label><span>Language *</span><select name="language" value={form.language} onChange={updateForm}><option value="en">English</option><option value="te">Telugu</option><option value="hi">Hindi</option><option value="ta">Tamil</option></select></label>
                <label><span>Level *</span><select name="level" value={form.level} onChange={updateForm}><option value="BEGINNER">Beginner</option><option value="INTERMEDIATE">Intermediate</option><option value="ADVANCED">Advanced</option></select></label>
                <label><span>Duration (minutes) *</span><input type="number" min="1" name="durationMinutes" value={form.durationMinutes} onChange={updateForm} required /></label>
                <label><span>File size (MB)</span><input type="number" min="0" step="0.1" name="fileSizeMb" value={form.fileSizeMb} onChange={updateForm} /></label>
                <label className="portal-checkbox"><input type="checkbox" name="lowBandwidth" checked={form.lowBandwidth} onChange={updateForm} /><span>Suitable for low bandwidth</span></label>
                <fieldset className="portal-checklist portal-field-wide"><legend>Accessibility information (self-reported)</legend>{Object.entries({ captionsOrTranscript: 'Captions / transcript', keyboardNavigation: 'Keyboard navigation', altText: 'Alternative text', readableContrast: 'Readable contrast', accessibleFormat: 'Accessible format' }).map(([key, label]) => <label key={key}><input type="checkbox" checked={Boolean(form.checklist[key])} onChange={() => updateChecklist(key)} />{label}</label>)}</fieldset>
                <label className="portal-checkbox"><input type="checkbox" name="saveAsDraft" checked={form.saveAsDraft} onChange={updateForm} /><span>Save as draft</span></label>
                <div className="portal-form-actions portal-field-wide"><button className="portal-button portal-button-primary" type="submit" disabled={saving}>{saving ? 'Saving…' : editingId ? 'Save changes' : form.saveAsDraft ? 'Save draft' : 'Submit for review'}</button>{editingId && <button className="portal-button portal-button-secondary" type="button" onClick={resetForm}>Cancel edit</button>}</div>
              </form>
            </section>

            <section className="portal-panel">
              <div className="portal-section-heading"><div><span className="portal-eyebrow">CURATE CONTENT</span><h2>Create a learning path</h2></div></div>
              {pathMessage && <p className="portal-success" role="status">{pathMessage}</p>}
              <form className="portal-form-grid" onSubmit={createPath}>
                <label><span>Path title *</span><input value={pathForm.title} onChange={(e) => setPathForm({ ...pathForm, title: e.target.value })} required /></label>
                <label><span>Topic</span><input value={pathForm.topic} onChange={(e) => setPathForm({ ...pathForm, topic: e.target.value })} /></label>
                <label className="portal-field-wide"><span>Description *</span><textarea value={pathForm.description} onChange={(e) => setPathForm({ ...pathForm, description: e.target.value })} rows="3" required /></label>
                <label><span>Language</span><select value={pathForm.language} onChange={(e) => setPathForm({ ...pathForm, language: e.target.value })}><option value="en">English</option><option value="te">Telugu</option><option value="hi">Hindi</option><option value="ta">Tamil</option></select></label>
                <label><span>Level</span><select value={pathForm.level} onChange={(e) => setPathForm({ ...pathForm, level: e.target.value })}><option value="BEGINNER">Beginner</option><option value="INTERMEDIATE">Intermediate</option><option value="ADVANCED">Advanced</option></select></label>
                <label className="portal-checkbox portal-field-wide"><input type="checkbox" checked={pathForm.sequentialPrereqs} onChange={(e) => setPathForm({ ...pathForm, sequentialPrereqs: e.target.checked })} /><span>Enforce sequential prerequisites (step N requires step N-1)</span></label>
                <fieldset className="portal-checklist portal-field-wide">
                  <legend>Choose approved resources in order ({pathForm.resourceIds.length} selected)</legend>
                  {approved.map((resource) => {
                    const orderIdx = pathForm.resourceIds.indexOf(String(resource.id));
                    return (
                      <label key={resource.id}>
                        <input type="checkbox" checked={orderIdx >= 0} onChange={() => togglePathResource(resource.id)} />
                        <span>{orderIdx >= 0 ? `#${orderIdx + 1} · ` : ''}{resource.title}</span>
                      </label>
                    );
                  })}
                  {approved.length === 0 && <p className="portal-empty-inline">No approved resources are available for path building.</p>}
                </fieldset>
                <button className="portal-button portal-button-primary portal-field-wide" type="submit" disabled={approved.length === 0}>Create learning path</button>
              </form>
            </section>
          </div>
          <aside className="portal-panel portal-submissions">
            <div className="portal-section-heading"><div><span className="portal-eyebrow">STATUS TRACKING</span><h2>Your submissions</h2></div></div>
            {loading && <p className="portal-empty-inline">Loading…</p>}
            {!loading && resources.length === 0 && <p className="portal-empty-inline">No submissions yet.</p>}
            {resources.map((resource) => (
              <article className="portal-submission" key={resource.id}>
                <span className={`portal-status status-${String(resource.status || '').toLowerCase()}`}>{resource.status}</span>
                <h3>{resource.title}</h3>
                <p>{resource.topic} · {resource.format}</p>
                {resource.review?.comments && <blockquote>Reviewer feedback: {resource.review.comments}</blockquote>}
                <div className="portal-inline-links">
                  {(resource.status === 'DRAFT' || resource.status === 'CHANGES_REQUESTED') && (
                    <button type="button" className="portal-inline-action" onClick={() => startEdit(resource)}>Edit and resubmit</button>
                  )}
                  {resource.status === 'DRAFT' && (
                    <button type="button" className="portal-inline-action portal-danger-link" onClick={() => deleteDraft(resource.id)}>Delete draft</button>
                  )}
                </div>
              </article>
            ))}
            <div className="portal-section-heading portal-submission-path-heading"><div><span className="portal-eyebrow">YOUR COLLECTIONS</span><h2>Learning paths</h2></div></div>
            {paths.map((path) => (
              <article className="portal-submission" key={path.id}>
                <span className={`portal-status status-${String(path.status || '').toLowerCase()}`}>{path.status}</span>
                <h3>{path.title}</h3>
                <p>{path.totalItems || 0} resources · {path.totalDurationMinutes || 0} min</p>
                <button type="button" className="portal-inline-action portal-danger-link" onClick={() => deletePath(path.id)}>Delete path</button>
              </article>
            ))}
          </aside>
        </div>
      </div>
    </PortalLayout>
  );
}
