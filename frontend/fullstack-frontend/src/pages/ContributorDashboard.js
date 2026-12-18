import React, { useCallback, useEffect, useState } from 'react';
import api, { getErrorMessage, getPageItems } from '../services/api';
import { FORMAT_OPTIONS, LANGUAGE_OPTIONS, LEVEL_OPTIONS } from '../constants/languages';
import PortalLayout from '../components/PortalLayout';

const checklistDefaults = {
  captionsOrTranscript: false,
  keyboardNavigation: false,
  altText: false,
  readableContrast: false,
  accessibleFormat: false,
};

const createEmptyVariant = (languageCode = 'en') => ({
  languageCode,
  url: '',
  fileSizeMb: '1.0',
  format: 'TEXT',
});

const createEmptyResource = () => ({
  title: '',
  topic: '',
  description: '',
  level: 'BEGINNER',
  durationMinutes: '20',
  lowBandwidth: false,
  saveAsDraft: false,
  checklist: { ...checklistDefaults },
  variants: [createEmptyVariant('en')],
});

export default function ContributorDashboard() {
  const [user, setUser] = useState(null);
  const [resources, setResources] = useState([]);
  const [approved, setApproved] = useState([]);
  const [paths, setPaths] = useState([]);
  const [form, setForm] = useState(createEmptyResource);
  const [editingId, setEditingId] = useState(null);
  const [pathForm, setPathForm] = useState({
    title: '',
    description: '',
    topic: '',
    language: 'en',
    level: 'BEGINNER',
    sequentialPrereqs: true,
    resourceIds: [],
  });
  const [error, setError] = useState('');
  const [message, setMessage] = useState('');
  const [pathMessage, setPathMessage] = useState('');
  const [loading, setLoading] = useState(true);
  const [saving, setSaving] = useState(false);

  useEffect(() => {
    try {
      setUser(JSON.parse(localStorage.getItem('user') || 'null'));
    } catch {
      setUser(null);
    }
  }, []);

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

  useEffect(() => {
    loadData();
  }, [loadData]);

  const updateForm = (event) => {
    const { name, type, checked, value } = event.target;
    setForm((current) => ({ ...current, [name]: type === 'checkbox' ? checked : value }));
  };

  const updateChecklist = (key) => {
    setForm((current) => ({
      ...current,
      checklist: { ...current.checklist, [key]: !current.checklist[key] },
    }));
  };

  const updateVariant = (index, field, value) => {
    setForm((current) => ({
      ...current,
      variants: current.variants.map((variant, i) => (i === index ? { ...variant, [field]: value } : variant)),
    }));
  };

  const addVariantRow = () => {
    setForm((current) => {
      const used = new Set(current.variants.map((v) => v.languageCode.toLowerCase()));
      const nextOption = LANGUAGE_OPTIONS.find((opt) => !used.has(opt.code));
      return {
        ...current,
        variants: [...current.variants, createEmptyVariant(nextOption ? nextOption.code : '')],
      };
    });
  };

  const removeVariantRow = (index) => {
    setForm((current) => ({
      ...current,
      variants: current.variants.filter((_, i) => i !== index),
    }));
  };

  const resetForm = () => {
    setForm(createEmptyResource());
    setEditingId(null);
  };

  const startEdit = (resource) => {
    setEditingId(resource.id);
    setForm({
      title: resource.title || '',
      topic: resource.topic || '',
      description: resource.description || '',
      level: resource.level || 'BEGINNER',
      durationMinutes: String(resource.durationMinutes || 20),
      lowBandwidth: Boolean(resource.lowBandwidth),
      saveAsDraft: resource.status === 'DRAFT',
      checklist: resource.selfReportedChecklist || { ...checklistDefaults },
      variants: resource.variants?.length
        ? resource.variants.map((v) => ({
            languageCode: v.languageCode || 'en',
            url: v.url || '',
            fileSizeMb: String(v.fileSizeMb ?? 0),
            format: v.format || 'TEXT',
          }))
        : [createEmptyVariant('en')],
    });
    setMessage('');
    setError('');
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

  const validateVariantsClientSide = (variants) => {
    if (!variants.length) return 'Add at least one language variant.';
    const seen = new Set();
    for (let i = 0; i < variants.length; i += 1) {
      const code = String(variants[i].languageCode || '').trim().toLowerCase();
      if (!code) return `Variant #${i + 1} is missing a language selection.`;
      if (seen.has(code)) return `Duplicate language code "${code}" is not allowed. Each variant must have a unique language.`;
      seen.add(code);
      if (!String(variants[i].url || '').trim().match(/^https?:\/\/.+/i)) {
        return `Variant #${i + 1} (${code.toUpperCase()}) requires a valid http:// or https:// URL.`;
      }
      if (Number(variants[i].fileSizeMb) < 0) {
        return `Variant #${i + 1} (${code.toUpperCase()}) cannot have a negative file size.`;
      }
    }
    return '';
  };

  const submitResource = async (event) => {
    event.preventDefault();
    setMessage('');
    setError('');

    const validationError = validateVariantsClientSide(form.variants);
    if (validationError) {
      setError(validationError);
      return;
    }

    setSaving(true);
    const payload = {
      title: form.title,
      topic: form.topic,
      description: form.description,
      level: form.level,
      durationMinutes: Number(form.durationMinutes || 15),
      lowBandwidth: form.lowBandwidth || form.variants.some((v) => Number(v.fileSizeMb || 0) <= 10),
      saveAsDraft: form.saveAsDraft,
      checklist: form.checklist,
      variants: form.variants.map((v) => ({
        languageCode: v.languageCode.trim().toLowerCase(),
        url: v.url.trim(),
        fileSizeMb: Number(v.fileSizeMb || 0),
        format: v.format,
      })),
    };

    try {
      if (editingId) await api.put(`/resources/${editingId}`, payload);
      else await api.post('/resources', payload);
      setMessage(
        editingId
          ? 'Resource updated and sent for review.'
          : form.saveAsDraft
            ? 'Draft saved with all language variants.'
            : 'Resource and language variants submitted for review.'
      );
      resetForm();
      await loadData();
    } catch (requestError) {
      setError(getErrorMessage(requestError, 'Could not save this resource.'));
    } finally {
      setSaving(false);
    }
  };

  const createPath = async (event) => {
    event.preventDefault();
    setPathMessage('');
    setError('');
    const selected = pathForm.resourceIds;
    if (!selected.length) {
      setPathMessage('Select at least one approved resource.');
      return;
    }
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
      setPathForm({
        title: '',
        description: '',
        topic: '',
        language: 'en',
        level: 'BEGINNER',
        sequentialPrereqs: true,
        resourceIds: [],
      });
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

  const anyLowBandwidthVariant = form.variants.some((v) => Number(v.fileSizeMb || 0) <= 10);

  return (
    <PortalLayout user={user} title="Contributor studio">
      <div className="portal-content">
        <div className="portal-welcome">
          <div>
            <span className="portal-eyebrow">CONTRIBUTOR WORKSPACE</span>
            <p>Submit multi-language learning resources, accessibility details, and learning paths.</p>
          </div>
          <div className="portal-badge portal-badge-accent">
            {resources.length} submissions · {paths.length} paths
          </div>
        </div>

        {error && <p className="portal-alert" role="alert">{error}</p>}

        <div className="portal-contributor-grid">
          <div className="portal-contributor-main">
            <section className="portal-panel">
              <div className="portal-section-heading">
                <div>
                  <span className="portal-eyebrow">MULTI-LANGUAGE RESOURCE</span>
                  <h2>{editingId ? 'Edit resource & variants' : 'Submit a resource'}</h2>
                </div>
              </div>
              {message && <p className="portal-success" role="status">{message}</p>}

              <form className="portal-form-grid" onSubmit={submitResource}>
                <label htmlFor="res-title">
                  <span>Title *</span>
                  <input id="res-title" name="title" value={form.title} onChange={updateForm} required maxLength={255} />
                </label>

                <label htmlFor="res-topic">
                  <span>Topic *</span>
                  <input id="res-topic" name="topic" value={form.topic} onChange={updateForm} required maxLength={120} />
                </label>

                <label className="portal-field-wide" htmlFor="res-description">
                  <span>Description</span>
                  <textarea id="res-description" name="description" value={form.description} onChange={updateForm} rows="3" />
                </label>

                <label htmlFor="res-level">
                  <span>Level *</span>
                  <select id="res-level" name="level" value={form.level} onChange={updateForm}>
                    {LEVEL_OPTIONS.map((opt) => (
                      <option key={opt.value} value={opt.value}>{opt.label}</option>
                    ))}
                  </select>
                </label>

                <label htmlFor="res-duration">
                  <span>Estimated duration (minutes) *</span>
                  <input
                    id="res-duration"
                    type="number"
                    min="1"
                    name="durationMinutes"
                    value={form.durationMinutes}
                    onChange={updateForm}
                    required
                  />
                </label>

                <div className="portal-field-wide d-flex flex-wrap align-items-center justify-content-between gap-2">
                  <label className="portal-checkbox" htmlFor="res-low-bw">
                    <input
                      id="res-low-bw"
                      type="checkbox"
                      name="lowBandwidth"
                      checked={form.lowBandwidth || anyLowBandwidthVariant}
                      onChange={updateForm}
                    />
                    <span>Low bandwidth suitable (auto-computed true if any variant ≤ 10 MB)</span>
                  </label>
                  <span className={`portal-badge ${anyLowBandwidthVariant ? 'portal-badge-accent' : ''}`}>
                    {anyLowBandwidthVariant ? '✓ Low-bandwidth variant included' : 'All variants > 10 MB'}
                  </span>
                </div>

                <div className="portal-field-wide">
                  <div className="d-flex justify-content-between align-items-center flex-wrap gap-2 mb-2">
                    <span className="fw-bold">Language variants * (each language code must be unique)</span>
                    <button
                      type="button"
                      className="portal-button portal-button-secondary"
                      onClick={addVariantRow}
                    >
                      + Add another language
                    </button>
                  </div>

                  <div className="d-grid gap-3">
                    {form.variants.map((variant, index) => {
                      const sizeVal = Number(variant.fileSizeMb || 0);
                      const isLowBw = sizeVal <= 10;
                      return (
                        <div className="portal-variant-card" key={`variant-${index}`}>
                          <div className="d-flex justify-content-between align-items-center mb-2">
                            <strong>Variant #{index + 1}</strong>
                            <div className="d-flex align-items-center gap-2">
                              <span className={`portal-badge ${isLowBw ? 'portal-badge-accent' : ''}`}>
                                {isLowBw ? 'Low bandwidth (≤ 10 MB)' : 'Standard (> 10 MB)'}
                              </span>
                              {form.variants.length > 1 && (
                                <button
                                  type="button"
                                  className="portal-button portal-button-danger"
                                  onClick={() => removeVariantRow(index)}
                                >
                                  Remove
                                </button>
                              )}
                            </div>
                          </div>

                          <div className="portal-variant-grid">
                            <div className="portal-field">
                              <label htmlFor={`variant-lang-${index}`}>Language *</label>
                              <select
                                id={`variant-lang-${index}`}
                                value={variant.languageCode}
                                onChange={(e) => updateVariant(index, 'languageCode', e.target.value)}
                                required
                              >
                                <option value="">Select language…</option>
                                {LANGUAGE_OPTIONS.map((lang) => (
                                  <option key={lang.code} value={lang.code}>
                                    {lang.label} ({lang.code})
                                  </option>
                                ))}
                              </select>
                            </div>

                            <div className="portal-field">
                              <label htmlFor={`variant-format-${index}`}>Format *</label>
                              <select
                                id={`variant-format-${index}`}
                                value={variant.format}
                                onChange={(e) => updateVariant(index, 'format', e.target.value)}
                                required
                              >
                                {FORMAT_OPTIONS.map((fmt) => (
                                  <option key={fmt.value} value={fmt.value}>{fmt.label}</option>
                                ))}
                              </select>
                            </div>

                            <div className="portal-field">
                              <label htmlFor={`variant-url-${index}`}>Resource URL *</label>
                              <input
                                id={`variant-url-${index}`}
                                type="url"
                                value={variant.url}
                                onChange={(e) => updateVariant(index, 'url', e.target.value)}
                                placeholder="https://example.org/resource"
                                required
                              />
                            </div>

                            <div className="portal-field">
                              <label htmlFor={`variant-size-${index}`}>File size (MB) *</label>
                              <input
                                id={`variant-size-${index}`}
                                type="number"
                                min="0"
                                step="0.1"
                                value={variant.fileSizeMb}
                                onChange={(e) => updateVariant(index, 'fileSizeMb', e.target.value)}
                                required
                              />
                            </div>
                          </div>
                        </div>
                      );
                    })}
                  </div>
                </div>

                <fieldset className="portal-checklist portal-field-wide">
                  <legend>Accessibility information (self-reported)</legend>
                  {Object.entries({
                    captionsOrTranscript: 'Captions / transcript',
                    keyboardNavigation: 'Keyboard navigation',
                    altText: 'Alternative text',
                    readableContrast: 'Readable contrast',
                    accessibleFormat: 'Accessible format',
                  }).map(([key, label]) => (
                    <label key={key} htmlFor={`check-${key}`}>
                      <input
                        id={`check-${key}`}
                        type="checkbox"
                        checked={Boolean(form.checklist[key])}
                        onChange={() => updateChecklist(key)}
                      />
                      <span>{label}</span>
                    </label>
                  ))}
                </fieldset>

                <label className="portal-checkbox portal-field-wide" htmlFor="res-draft">
                  <input id="res-draft" type="checkbox" name="saveAsDraft" checked={form.saveAsDraft} onChange={updateForm} />
                  <span>Save as draft</span>
                </label>

                <div className="d-flex flex-wrap gap-2 portal-field-wide">
                  <button className="portal-button portal-button-primary" type="submit" disabled={saving}>
                    {saving ? 'Saving…' : editingId ? 'Save changes' : form.saveAsDraft ? 'Save draft' : 'Submit for review'}
                  </button>
                  {editingId && (
                    <button className="portal-button portal-button-secondary" type="button" onClick={resetForm}>
                      Cancel edit
                    </button>
                  )}
                </div>
              </form>
            </section>

            <section className="portal-panel">
              <div className="portal-section-heading">
                <div>
                  <span className="portal-eyebrow">CURATE CONTENT</span>
                  <h2>Create a learning path</h2>
                </div>
              </div>
              {pathMessage && <p className="portal-success" role="status">{pathMessage}</p>}
              <form className="portal-form-grid" onSubmit={createPath}>
                <label htmlFor="path-title">
                  <span>Path title *</span>
                  <input id="path-title" value={pathForm.title} onChange={(e) => setPathForm({ ...pathForm, title: e.target.value })} required />
                </label>
                <label htmlFor="path-topic">
                  <span>Topic</span>
                  <input id="path-topic" value={pathForm.topic} onChange={(e) => setPathForm({ ...pathForm, topic: e.target.value })} />
                </label>
                <label className="portal-field-wide" htmlFor="path-desc">
                  <span>Description *</span>
                  <textarea id="path-desc" value={pathForm.description} onChange={(e) => setPathForm({ ...pathForm, description: e.target.value })} rows="3" required />
                </label>
                <label htmlFor="path-lang">
                  <span>Language</span>
                  <select id="path-lang" value={pathForm.language} onChange={(e) => setPathForm({ ...pathForm, language: e.target.value })}>
                    {LANGUAGE_OPTIONS.slice(0, 6).map((lang) => (
                      <option key={lang.code} value={lang.code}>{lang.label}</option>
                    ))}
                  </select>
                </label>
                <label htmlFor="path-level">
                  <span>Level</span>
                  <select id="path-level" value={pathForm.level} onChange={(e) => setPathForm({ ...pathForm, level: e.target.value })}>
                    {LEVEL_OPTIONS.map((opt) => (
                      <option key={opt.value} value={opt.value}>{opt.label}</option>
                    ))}
                  </select>
                </label>
                <label className="portal-checkbox portal-field-wide" htmlFor="path-seq">
                  <input
                    id="path-seq"
                    type="checkbox"
                    checked={pathForm.sequentialPrereqs}
                    onChange={(e) => setPathForm({ ...pathForm, sequentialPrereqs: e.target.checked })}
                  />
                  <span>Enforce sequential prerequisites (step N requires step N-1)</span>
                </label>
                <fieldset className="portal-checklist portal-field-wide">
                  <legend>Choose approved resources in order ({pathForm.resourceIds.length} selected)</legend>
                  {approved.map((resource) => {
                    const orderIdx = pathForm.resourceIds.indexOf(String(resource.id));
                    return (
                      <label key={resource.id} htmlFor={`path-res-${resource.id}`}>
                        <input
                          id={`path-res-${resource.id}`}
                          type="checkbox"
                          checked={orderIdx >= 0}
                          onChange={() => togglePathResource(resource.id)}
                        />
                        <span>{orderIdx >= 0 ? `#${orderIdx + 1} · ` : ''}{resource.title}</span>
                      </label>
                    );
                  })}
                  {approved.length === 0 && <p className="portal-empty-inline">No approved resources are available for path building.</p>}
                </fieldset>
                <button className="portal-button portal-button-primary portal-field-wide" type="submit" disabled={approved.length === 0}>
                  Create learning path
                </button>
              </form>
            </section>
          </div>

          <aside className="portal-panel portal-submissions">
            <div className="portal-section-heading">
              <div>
                <span className="portal-eyebrow">STATUS TRACKING</span>
                <h2>Your submissions</h2>
              </div>
            </div>
            {loading && <p className="portal-empty-inline">Loading…</p>}
            {!loading && resources.length === 0 && <p className="portal-empty-inline">No submissions yet.</p>}
            {resources.map((resource) => (
              <article className="portal-submission" key={resource.id}>
                <span className={`portal-badge ${resource.status === 'APPROVED' ? 'portal-badge-accent' : resource.status === 'REJECTED' ? 'portal-badge-danger' : 'portal-badge-warn'}`}>
                  {resource.status}
                </span>
                <h3>{resource.title}</h3>
                <p>
                  {resource.topic} · {(resource.availableLanguages || []).join(', ').toUpperCase() || '—'}
                </p>
                {resource.review?.comments && <blockquote>Reviewer feedback: {resource.review.comments}</blockquote>}
                <div className="d-flex gap-2 mt-2">
                  {(resource.status === 'DRAFT' || resource.status === 'REJECTED') && (
                    <button type="button" className="portal-inline-action" onClick={() => startEdit(resource)}>
                      Edit and resubmit
                    </button>
                  )}
                  {resource.status === 'DRAFT' && (
                    <button type="button" className="portal-inline-action portal-danger-link" onClick={() => deleteDraft(resource.id)}>
                      Delete draft
                    </button>
                  )}
                </div>
              </article>
            ))}

            <div className="portal-section-heading mt-4">
              <div>
                <span className="portal-eyebrow">YOUR COLLECTIONS</span>
                <h2>Learning paths</h2>
              </div>
            </div>
            {paths.map((path) => (
              <article className="portal-submission" key={path.id}>
                <span className="portal-badge portal-badge-accent">{path.status}</span>
                <h3>{path.title}</h3>
                <p>{path.totalItems || 0} resources · {path.totalDurationMinutes || 0} min</p>
                <button type="button" className="portal-inline-action portal-danger-link" onClick={() => deletePath(path.id)}>
                  Delete path
                </button>
              </article>
            ))}
          </aside>
        </div>
      </div>
    </PortalLayout>
  );
}
