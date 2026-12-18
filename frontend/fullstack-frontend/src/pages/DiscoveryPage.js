import React, { useCallback, useEffect, useMemo, useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import api, { getErrorMessage, getPageItems } from '../services/api';
import { useRoles } from '../services/auth';
import { LANGUAGE_OPTIONS, LEVEL_OPTIONS } from '../constants/languages';
import LearningResources from '../components/LearningResources';
import PortalLayout from '../components/PortalLayout';

function readInitialFilters() {
  const params = new URLSearchParams(window.location.search);
  const rawLang = params.get('language') || '';
  const languages = rawLang
    .split(',')
    .map((s) => s.trim().toLowerCase())
    .filter(Boolean);
  return {
    q: params.get('q') || '',
    languages,
    level: params.get('level') || '',
    format: params.get('format') || '',
    topic: params.get('topic') || '',
    durationRange: params.get('durationRange') || '',
    lowBandwidth: params.get('lowBandwidth') === 'true',
  };
}

export default function DiscoveryPage() {
  const navigate = useNavigate();
  const [filters, setFilters] = useState(readInitialFilters);
  const [applied, setApplied] = useState(readInitialFilters);
  const [resources, setResources] = useState([]);
  const [sort, setSort] = useState('newest');
  const [page, setPage] = useState(0);
  const [totalPages, setTotalPages] = useState(1);
  const [totalElements, setTotalElements] = useState(0);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [actionError, setActionError] = useState('');
  const [user, setUser] = useState(null);
  const isAuthenticated = Boolean(localStorage.getItem('token') && user);
  const { hasRole } = useRoles(user);

  useEffect(() => {
    try {
      setUser(JSON.parse(localStorage.getItem('user') || 'null'));
    } catch {
      setUser(null);
    }
  }, []);

  const fetchResources = useCallback(async () => {
    setLoading(true);
    setError('');
    try {
      const params = {
        q: applied.q || undefined,
        language: applied.languages?.length ? applied.languages.join(',') : undefined,
        level: applied.level || undefined,
        format: applied.format || undefined,
        topic: applied.topic || undefined,
        durationRange: applied.durationRange || undefined,
        lowBandwidth: applied.lowBandwidth || undefined,
        page,
        size: 20,
      };
      const { data } = await api.get('/resources', { params });
      setResources(getPageItems(data));
      setTotalPages(Math.max(1, data?.totalPages || 1));
      setTotalElements(data?.totalElements || 0);
    } catch (requestError) {
      setError(getErrorMessage(requestError, 'Could not load learning resources.'));
    } finally {
      setLoading(false);
    }
  }, [applied, page]);

  useEffect(() => {
    fetchResources();
  }, [fetchResources]);

  const sortedResources = useMemo(() => {
    return [...resources].sort((a, b) => {
      if (sort === 'most-viewed') return (b.viewCount || 0) - (a.viewCount || 0);
      if (sort === 'low-bandwidth') {
        return Number(Boolean(b.lowBandwidth)) - Number(Boolean(a.lowBandwidth)) || (b.viewCount || 0) - (a.viewCount || 0);
      }
      return new Date(b.createdAt || 0) - new Date(a.createdAt || 0);
    });
  }, [resources, sort]);

  const toggleLanguage = (code) => {
    setFilters((current) => {
      const exists = current.languages.includes(code);
      return {
        ...current,
        languages: exists
          ? current.languages.filter((item) => item !== code)
          : [...current.languages, code],
      };
    });
  };

  const toggleBookmark = async (event, resource) => {
    event.stopPropagation();
    setActionError('');
    try {
      if (resource.bookmarkedByCurrentUser) {
        await api.delete(`/resources/${resource.id}/bookmarks`);
      } else {
        await api.post(`/resources/${resource.id}/bookmarks`);
      }
      setResources((current) =>
        current.map((item) =>
          item.id === resource.id ? { ...item, bookmarkedByCurrentUser: !item.bookmarkedByCurrentUser } : item
        )
      );
    } catch (requestError) {
      setActionError(getErrorMessage(requestError, 'Could not update bookmark.'));
    }
  };

  const applyFilters = (event) => {
    event.preventDefault();
    setPage(0);
    setApplied(filters);
  };

  const resetFilters = () => {
    const empty = {
      q: '',
      languages: [],
      level: '',
      format: '',
      topic: '',
      durationRange: '',
      lowBandwidth: false,
    };
    setFilters(empty);
    setApplied(empty);
    setPage(0);
  };

  return (
    <PortalLayout user={user} title="Discover accessible learning">
      <div className="portal-content">
        <p className="portal-intro">
          Find multi-language learning resources filtered by level, format, duration, and low-bandwidth availability.
        </p>

        <form className="portal-filter-panel" onSubmit={applyFilters} aria-label="Filter learning resources">
          <div className="portal-filter-grid">
            <div className="portal-field">
              <label htmlFor="filter-q">Search keyword</label>
              <input
                id="filter-q"
                value={filters.q}
                onChange={(e) => setFilters({ ...filters, q: e.target.value })}
                placeholder="Title, topic or description"
              />
            </div>

            <div className="portal-field">
              <label htmlFor="filter-level">Level</label>
              <select
                id="filter-level"
                value={filters.level}
                onChange={(e) => setFilters({ ...filters, level: e.target.value })}
              >
                <option value="">All levels</option>
                {LEVEL_OPTIONS.map((opt) => (
                  <option key={opt.value} value={opt.value}>{opt.label}</option>
                ))}
              </select>
            </div>

            <div className="portal-field">
              <label htmlFor="filter-format">Format</label>
              <select
                id="filter-format"
                value={filters.format}
                onChange={(e) => setFilters({ ...filters, format: e.target.value })}
              >
                <option value="">All formats</option>
                <option value="TEXT">Text (Articles, PDFs, Text)</option>
                <option value="AUDIO">Audio</option>
                <option value="VIDEO">Video</option>
                <option value="INTERACTIVE">Interactive</option>
              </select>
            </div>

            <div className="portal-field">
              <label htmlFor="filter-topic">Topic</label>
              <input
                id="filter-topic"
                value={filters.topic}
                onChange={(e) => setFilters({ ...filters, topic: e.target.value })}
                placeholder="e.g. Spring Boot, React"
              />
            </div>

            <div className="portal-field">
              <label htmlFor="filter-duration">Duration</label>
              <select
                id="filter-duration"
                value={filters.durationRange}
                onChange={(e) => setFilters({ ...filters, durationRange: e.target.value })}
              >
                <option value="">Any duration</option>
                <option value="SHORT">Short (≤ 15 min)</option>
                <option value="MEDIUM">Medium (16–30 min)</option>
                <option value="LONG">Long (&gt; 30 min)</option>
              </select>
            </div>

            <div className="portal-field justify-content-end">
              <label className="portal-checkbox" htmlFor="filter-low-bw">
                <input
                  id="filter-low-bw"
                  type="checkbox"
                  checked={filters.lowBandwidth}
                  onChange={(e) => setFilters({ ...filters, lowBandwidth: e.target.checked })}
                />
                <span>Low bandwidth only (≤ 10 MB)</span>
              </label>
            </div>
          </div>

          <fieldset className="mt-3 p-0 border-0">
            <legend className="fw-bold mb-2" style={{ fontSize: '0.875rem' }}>
              Languages (multi-select)
            </legend>
            <div className="portal-lang-pills">
              {LANGUAGE_OPTIONS.slice(0, 6).map((lang) => {
                const checked = filters.languages.includes(lang.code);
                return (
                  <label
                    key={lang.code}
                    className={`portal-lang-chip ${checked ? 'is-checked' : ''}`}
                    htmlFor={`lang-filter-${lang.code}`}
                  >
                    <input
                      id={`lang-filter-${lang.code}`}
                      type="checkbox"
                      checked={checked}
                      onChange={() => toggleLanguage(lang.code)}
                    />
                    <span>{lang.label} ({lang.code})</span>
                  </label>
                );
              })}
            </div>
          </fieldset>

          <div className="d-flex flex-wrap gap-2 mt-3">
            <button className="portal-button portal-button-primary" type="submit">Apply filters</button>
            <button className="portal-button portal-button-secondary" type="button" onClick={resetFilters}>Reset filters</button>
          </div>
        </form>

        <div className="portal-list-heading">
          <div>
            <span className="portal-eyebrow">THE CATALOGUE</span>
            <h2>Learning resources ({totalElements})</h2>
          </div>
          <div className="d-flex align-items-center flex-wrap gap-3">
            {(hasRole('CONTRIBUTOR') || hasRole('ADMIN')) && (
              <Link className="portal-button portal-button-primary" to="/contributor">
                Submit Resource
              </Link>
            )}
            <label htmlFor="sort-resources" className="fw-semibold">
              Sort by{' '}
              <select
                id="sort-resources"
                className="portal-select d-inline-block w-auto ms-1"
                value={sort}
                onChange={(e) => setSort(e.target.value)}
              >
                <option value="newest">Newest</option>
                <option value="most-viewed">Most viewed</option>
                <option value="low-bandwidth">Low-bandwidth first</option>
              </select>
            </label>
          </div>
        </div>

        {actionError && <p className="portal-alert" role="alert">{actionError}</p>}
        {error && (
          <div className="portal-state" role="alert">
            <strong>Catalogue unavailable</strong>
            <p className="mb-3">{error}</p>
            <button className="portal-button portal-button-secondary" onClick={fetchResources} type="button">
              Try again
            </button>
          </div>
        )}

        {loading && !error && <p className="portal-state" role="status">Loading resources…</p>}
        {!loading && !error && sortedResources.length === 0 && (
          <p className="portal-state">No resources match those filters. Try broadening your selection.</p>
        )}

        <div className="portal-resource-grid">
          {sortedResources.map((resource) => {
            const langs = resource.availableLanguages?.length
              ? resource.availableLanguages
              : (resource.variants || []).map((v) => v.languageCode);
            const primaryVariant = resource.variants?.[0];

            return (
              <article
                className="portal-resource-card"
                key={resource.id}
                onClick={() => navigate(`/resources/${resource.id}`)}
                style={{ cursor: 'pointer' }}
              >
                <div className="d-flex justify-content-between align-items-center gap-2 mb-2">
                  <span className="portal-badge">{resource.level}</span>
                  {resource.accessibilityVerified && (
                    <span className="portal-badge portal-badge-accent">✓ Accessibility verified</span>
                  )}
                </div>

                <Link className="portal-card-link" to={`/resources/${resource.id}`} onClick={(e) => e.stopPropagation()}>
                  <h3>{resource.title}</h3>
                </Link>

                <p className="portal-meta mb-2">
                  {resource.topic} · {resource.durationMinutes || 0} min
                </p>

                <p className="portal-description">
                  {resource.description || 'Multi-language learning resource shared with the OpenPath community.'}
                </p>

                <div className="portal-badge-row mb-3">
                  {langs.length > 0 && (
                    <span className="portal-badge portal-badge-accent">
                      Available in: {langs.join(', ')}
                    </span>
                  )}
                  {resource.lowBandwidth && (
                    <span className="portal-badge portal-badge-accent">
                      Low bandwidth available
                    </span>
                  )}
                  {primaryVariant?.format && (
                    <span className="portal-badge">{primaryVariant.format}</span>
                  )}
                </div>

                <div className="portal-card-actions">
                  <Link
                    className="portal-button portal-button-secondary"
                    to={`/resources/${resource.id}`}
                    onClick={(e) => e.stopPropagation()}
                  >
                    View variants ({langs.length || resource.variants?.length || 0})
                  </Link>
                  {isAuthenticated && (
                    <button
                      type="button"
                      className="portal-button portal-button-secondary"
                      onClick={(e) => toggleBookmark(e, resource)}
                    >
                      {resource.bookmarkedByCurrentUser ? 'Saved ★' : 'Save ☆'}
                    </button>
                  )}
                </div>
              </article>
            );
          })}
        </div>

        {!error && (
          <nav className="portal-pagination" aria-label="Pagination">
            <button
              type="button"
              className="portal-button portal-button-secondary"
              disabled={page === 0}
              onClick={() => setPage((current) => Math.max(0, current - 1))}
            >
              Previous Page
            </button>
            <span>
              Page {page + 1} of {totalPages} ({totalElements} total)
            </span>
            <button
              type="button"
              className="portal-button portal-button-primary"
              disabled={page + 1 >= totalPages}
              onClick={() => setPage((current) => current + 1)}
            >
              Next Page
            </button>
          </nav>
        )}

        <footer className="mt-4 pt-3 border-top">
          <p className="portal-meta mb-3">
            External links are provided for discovery; OpenPath does not claim ownership of linked material.
          </p>
          <LearningResources />
        </footer>

        <p className="mt-3">
          <Link className="text-link" to="/paths">Explore structured learning paths →</Link>
        </p>
      </div>
    </PortalLayout>
  );
}
