import React, { useCallback, useEffect, useMemo, useState } from 'react';
import { Link } from 'react-router-dom';
import api, { getErrorMessage, getPageItems } from '../services/api';
import LearningResources from '../components/LearningResources';
import PortalLayout from '../components/PortalLayout';

const checklistEntries = [
  ['captionsOrTranscript', 'Captions / transcript'],
  ['keyboardNavigation', 'Keyboard navigation'],
  ['altText', 'Alternative text'],
  ['readableContrast', 'Readable contrast'],
  ['accessibleFormat', 'Accessible format'],
];

function readInitialFilters() {
  const params = new URLSearchParams(window.location.search);
  return {
    q: params.get('q') || '',
    language: params.get('language') || '',
    level: params.get('level') || '',
    format: params.get('format') || '',
    topic: params.get('topic') || '',
    lowBandwidth: params.get('lowBandwidth') === 'true',
  };
}

export default function Resources() {
  const [filters, setFilters] = useState(readInitialFilters);
  const [applied, setApplied] = useState(readInitialFilters);
  const [resources, setResources] = useState([]);
  const [selectedResource, setSelectedResource] = useState(null);
  const [sort, setSort] = useState('newest');
  const [page, setPage] = useState(0);
  const [totalPages, setTotalPages] = useState(1);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [actionError, setActionError] = useState('');
  const [user, setUser] = useState(null);
  const isAuthenticated = Boolean(localStorage.getItem('token') && user);

  useEffect(() => {
    try { setUser(JSON.parse(localStorage.getItem('user') || 'null')); } catch { setUser(null); }
  }, []);

  const fetchResources = useCallback(async () => {
    setLoading(true);
    setError('');
    try {
      const params = {
        ...applied,
        q: applied.q || undefined,
        language: applied.language || undefined,
        level: applied.level || undefined,
        format: applied.format || undefined,
        topic: applied.topic || undefined,
        lowBandwidth: applied.lowBandwidth || undefined,
        page,
        size: 12,
      };
      const { data } = await api.get('/resources', { params });
      setResources(getPageItems(data));
      setTotalPages(data.totalPages || 1);
    } catch (requestError) {
      setError(getErrorMessage(requestError, 'Could not load learning resources.'));
    } finally { setLoading(false); }
  }, [applied, page]);

  useEffect(() => { fetchResources(); }, [fetchResources]);

  const sortedResources = useMemo(() => [...resources].sort((a, b) => {
    if (sort === 'most-viewed') return (b.viewCount || 0) - (a.viewCount || 0);
    if (sort === 'trending') return Number(Boolean(b.lowBandwidth)) - Number(Boolean(a.lowBandwidth)) || (b.viewCount || 0) - (a.viewCount || 0);
    return new Date(b.createdAt || 0) - new Date(a.createdAt || 0);
  }), [resources, sort]);

  const toggleBookmark = async (resource) => {
    setActionError('');
    try {
      if (resource.bookmarkedByCurrentUser) await api.delete(`/resources/${resource.id}/bookmarks`);
      else await api.post(`/resources/${resource.id}/bookmarks`);
      setResources((current) => current.map((item) => item.id === resource.id
        ? { ...item, bookmarkedByCurrentUser: !item.bookmarkedByCurrentUser }
        : item));
      if (selectedResource?.id === resource.id) {
        setSelectedResource((curr) => (curr ? { ...curr, bookmarkedByCurrentUser: !curr.bookmarkedByCurrentUser } : null));
      }
    } catch (requestError) {
      setActionError(getErrorMessage(requestError, 'Could not update bookmark.'));
    }
  };

  const trackView = async (resource) => {
    try {
      const { data } = await api.post(`/resources/${resource.id}/view`);
      setResources((current) => current.map((item) => (item.id === resource.id ? { ...item, viewCount: data.viewCount } : item)));
    } catch { /* non-blocking analytics */ }
  };

  const applyFilters = (event) => {
    event.preventDefault();
    setPage(0);
    setApplied(filters);
  };

  const resetFilters = () => {
    const empty = { q: '', language: '', level: '', format: '', topic: '', lowBandwidth: false };
    setFilters(empty);
    setApplied(empty);
    setPage(0);
  };

  return (
    <PortalLayout user={user} title="Find accessible learning">
      <div className="portal-content">
        <p className="portal-intro">Explore learning resources that fit your language, level, format and connectivity needs.</p>
        <form className="portal-filter-panel" onSubmit={applyFilters}>
          <label className="portal-search-field"><span>Search</span><input value={filters.q} onChange={(e) => setFilters({ ...filters, q: e.target.value })} placeholder="Title, topic or description" /></label>
          <label><span>Language</span><select value={filters.language} onChange={(e) => setFilters({ ...filters, language: e.target.value })}><option value="">All languages</option><option value="en">English</option><option value="te">Telugu</option><option value="hi">Hindi</option><option value="ta">Tamil</option></select></label>
          <label><span>Level</span><select value={filters.level} onChange={(e) => setFilters({ ...filters, level: e.target.value })}><option value="">All levels</option><option value="BEGINNER">Beginner</option><option value="INTERMEDIATE">Intermediate</option><option value="ADVANCED">Advanced</option></select></label>
          <label><span>Format</span><select value={filters.format} onChange={(e) => setFilters({ ...filters, format: e.target.value })}><option value="">All formats</option><option value="VIDEO">Video</option><option value="AUDIO">Audio</option><option value="PDF">PDF</option><option value="ARTICLE">Article</option><option value="TEXT">Text</option><option value="INTERACTIVE">Interactive</option></select></label>
          <label><span>Topic</span><input value={filters.topic} onChange={(e) => setFilters({ ...filters, topic: e.target.value })} placeholder="Any topic" /></label>
          <label className="portal-checkbox"><input type="checkbox" checked={filters.lowBandwidth} onChange={(e) => setFilters({ ...filters, lowBandwidth: e.target.checked })} /><span>Low bandwidth</span></label>
          <button className="portal-button portal-button-primary" type="submit">Apply filters</button>
        </form>

        <div className="portal-list-heading">
          <div><span className="portal-eyebrow">THE CATALOGUE</span><h2>Learning resources</h2></div>
          <div className="portal-list-controls">
            <button type="button" className="portal-inline-action" onClick={resetFilters}>Reset filters</button>
            <label className="sort-control">Sort by <select value={sort} onChange={(e) => setSort(e.target.value)}><option value="newest">Newest</option><option value="most-viewed">Most viewed</option><option value="trending">Low-bandwidth first</option></select></label>
          </div>
        </div>
        {actionError && <p className="portal-alert" role="alert">{actionError}</p>}
        {error && <div className="portal-state portal-state-error" role="alert"><b>Catalogue unavailable</b><p>{error}</p><button className="portal-button portal-button-secondary" onClick={fetchResources} type="button">Try again</button></div>}
        {loading && !error && <p className="portal-state">Loading resources…</p>}
        {!loading && !error && sortedResources.length === 0 && <p className="portal-state">No resources match those filters. Try broadening your search.</p>}
        <div className="portal-resource-grid">
          {sortedResources.map((resource) => (
            <article className="portal-resource-card" key={resource.id}>
              <div className={`portal-resource-art format-${String(resource.format || 'resource').toLowerCase()}`}>
                <span className="portal-format">{resource.format}</span>
                {resource.accessibilityVerified && <span className="portal-verified">✓ Accessibility verified</span>}
                <span className="portal-resource-glyph">{resource.format === 'VIDEO' ? '▶' : resource.format === 'AUDIO' ? '◉' : 'Aa'}</span>
              </div>
              <div className="portal-resource-info">
                <p className="portal-meta">{resource.topic} · {resource.language?.toUpperCase()} · {resource.durationMinutes || 0} min{resource.lowBandwidth ? ' · Low-bandwidth' : ''}</p>
                <h3>{resource.title}</h3>
                <p className="portal-description">{resource.description || 'Learning material shared with the OpenPath community.'}</p>
                <div className="portal-card-actions">
                  {resource.url && <a href={resource.url} target="_blank" rel="noreferrer" onClick={() => trackView(resource)}>Open source ↗</a>}
                  <button type="button" onClick={() => { setSelectedResource(resource); trackView(resource); }}>Details</button>
                  {isAuthenticated && <button type="button" onClick={() => toggleBookmark(resource)}>{resource.bookmarkedByCurrentUser ? 'Saved ★' : 'Save ☆'}</button>}
                </div>
                {!resource.accessibilityVerified && <small className="portal-disclaimer">Accessibility details are contributor-reported and not yet verified.</small>}
              </div>
            </article>
          ))}
        </div>
        {!error && totalPages > 1 && <div className="portal-pagination"><button type="button" disabled={page === 0} onClick={() => setPage((current) => current - 1)}>Previous</button><span>Page {page + 1} of {totalPages}</span><button type="button" disabled={page + 1 >= totalPages} onClick={() => setPage((current) => current + 1)}>Next</button></div>}
        <footer className="portal-footer"><p>External links are provided for discovery; OpenPath does not claim ownership of linked material.</p><LearningResources /></footer>
        <p className="portal-discovery-link"><Link to="/paths">Explore structured learning paths →</Link></p>
      </div>

      {selectedResource && (
        <div className="portal-modal-backdrop" role="dialog" aria-modal="true" aria-labelledby="resource-detail-title" onClick={() => setSelectedResource(null)}>
          <article className="portal-modal" onClick={(e) => e.stopPropagation()}>
            <div className="portal-section-heading">
              <div>
                <span className="portal-eyebrow">{selectedResource.format} · {selectedResource.level}</span>
                <h2 id="resource-detail-title">{selectedResource.title}</h2>
              </div>
              <button type="button" className="portal-button portal-button-secondary" onClick={() => setSelectedResource(null)}>Close</button>
            </div>
            <p className="portal-review-description">{selectedResource.description || 'No description provided.'}</p>
            <dl className="portal-review-facts">
              <div><dt>Topic</dt><dd>{selectedResource.topic}</dd></div>
              <div><dt>Language</dt><dd>{selectedResource.language?.toUpperCase()}</dd></div>
              <div><dt>Duration / Size</dt><dd>{selectedResource.durationMinutes || 0} min · {selectedResource.fileSizeMb || 0} MB</dd></div>
              <div><dt>Connectivity</dt><dd>{selectedResource.lowBandwidth ? 'Low-bandwidth friendly' : 'Standard'}</dd></div>
              <div><dt>Contributor</dt><dd>{selectedResource.creatorName || 'OpenPath contributor'}</dd></div>
              <div><dt>Views</dt><dd>{selectedResource.viewCount || 0}</dd></div>
            </dl>
            <div className="portal-self-reported">
              <span className="portal-eyebrow">{selectedResource.accessibilityVerified ? 'VERIFIED ACCESSIBILITY' : 'CONTRIBUTOR-REPORTED ACCESSIBILITY'}</span>
              <div className="portal-badge-row">
                {checklistEntries.map(([key, label]) => {
                  const ok = Boolean(selectedResource.selfReportedChecklist?.[key]);
                  return <span key={key} className={`portal-status ${ok ? 'status-approved' : ''}`}>{ok ? '✓' : '—'} {label}</span>;
                })}
              </div>
            </div>
            <div className="portal-review-actions">
              {selectedResource.url && <a className="portal-button portal-button-primary" href={selectedResource.url} target="_blank" rel="noreferrer">Open external resource ↗</a>}
              {isAuthenticated && <button type="button" className="portal-button portal-button-secondary" onClick={() => toggleBookmark(selectedResource)}>{selectedResource.bookmarkedByCurrentUser ? 'Remove bookmark ★' : 'Bookmark resource ☆'}</button>}
            </div>
          </article>
        </div>
      )}
    </PortalLayout>
  );
}
