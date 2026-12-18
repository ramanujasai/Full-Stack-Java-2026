import React, { useCallback, useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import api, { getErrorMessage, getPageItems } from '../services/api';
import PortalLayout from '../components/PortalLayout';

const emptyFilters = { q: '', language: '', level: '', topic: '' };

export default function LearningPaths() {
  const [user, setUser] = useState(null);
  const [filters, setFilters] = useState(emptyFilters);
  const [applied, setApplied] = useState(emptyFilters);
  const [paths, setPaths] = useState([]);
  const [error, setError] = useState('');
  const [actionError, setActionError] = useState('');
  const [loading, setLoading] = useState(true);
  const [enrolling, setEnrolling] = useState(null);

  useEffect(() => {
    try {
      setUser(JSON.parse(localStorage.getItem('user') || 'null'));
    } catch {
      setUser(null);
    }
  }, []);

  const loadPaths = useCallback(async () => {
    setLoading(true);
    setError('');
    try {
      const { data } = await api.get('/learning-paths', {
        params: {
          q: applied.q || undefined,
          language: applied.language || undefined,
          level: applied.level || undefined,
          topic: applied.topic || undefined,
          size: 20,
        },
      });
      setPaths(getPageItems(data));
    } catch (requestError) {
      setError(getErrorMessage(requestError, 'Could not load learning paths.'));
    } finally {
      setLoading(false);
    }
  }, [applied]);

  useEffect(() => {
    loadPaths();
  }, [loadPaths]);

  const enroll = async (pathId) => {
    if (!user || !localStorage.getItem('token')) {
      window.location.assign('/login');
      return;
    }
    setEnrolling(pathId);
    setActionError('');
    try {
      await api.post(`/learning-paths/${pathId}/enroll`);
      setPaths((current) =>
        current.map((path) =>
          path.id === pathId
            ? { ...path, currentUserEnrollmentId: true, currentUserEnrollmentStatus: 'ENROLLED', completionPercent: 0 }
            : path
        )
      );
    } catch (requestError) {
      setActionError(getErrorMessage(requestError, 'Could not enroll in this learning path.'));
    } finally {
      setEnrolling(null);
    }
  };

  const submitFilters = (event) => {
    event.preventDefault();
    setApplied(filters);
  };

  return (
    <PortalLayout user={user} title="Learning paths">
      <div className="portal-content">
        <p className="portal-intro">
          Follow an ordered sequence of learning materials and record your progress along the way.
        </p>

        <form className="portal-filter-panel" onSubmit={submitFilters}>
          <div className="portal-filter-grid">
            <div className="portal-field">
              <label htmlFor="path-filter-q">Search paths</label>
              <input
                id="path-filter-q"
                value={filters.q}
                onChange={(e) => setFilters({ ...filters, q: e.target.value })}
                placeholder="Path title or topic"
              />
            </div>
            <div className="portal-field">
              <label htmlFor="path-filter-lang">Language</label>
              <select
                id="path-filter-lang"
                value={filters.language}
                onChange={(e) => setFilters({ ...filters, language: e.target.value })}
              >
                <option value="">All languages</option>
                <option value="en">English</option>
                <option value="te">Telugu</option>
                <option value="hi">Hindi</option>
                <option value="ta">Tamil</option>
              </select>
            </div>
            <div className="portal-field">
              <label htmlFor="path-filter-level">Level</label>
              <select
                id="path-filter-level"
                value={filters.level}
                onChange={(e) => setFilters({ ...filters, level: e.target.value })}
              >
                <option value="">All levels</option>
                <option value="BEGINNER">Beginner</option>
                <option value="INTERMEDIATE">Intermediate</option>
                <option value="ADVANCED">Advanced</option>
              </select>
            </div>
          </div>
          <div className="mt-3">
            <button className="portal-button portal-button-primary" type="submit">Find paths</button>
          </div>
        </form>

        {actionError && <p className="portal-alert" role="alert">{actionError}</p>}
        {error && (
          <div className="portal-state" role="alert">
            <strong>Learning paths unavailable</strong>
            <p className="mb-3">{error}</p>
            <button className="portal-button portal-button-secondary" onClick={loadPaths} type="button">Try again</button>
          </div>
        )}
        {loading && !error && <p className="portal-state">Loading learning paths…</p>}
        {!loading && !error && paths.length === 0 && (
          <p className="portal-state">No published paths match those filters yet.</p>
        )}

        <div className="portal-path-grid">
          {paths.map((path) => (
            <article className="portal-path-card" key={path.id}>
              <div className="d-flex justify-content-between align-items-center mb-2">
                <span className="portal-badge portal-badge-accent">{path.topic || 'LEARNING PATH'}</span>
                <span className="portal-badge">{path.totalItems || path.items?.length || 0} steps</span>
              </div>
              <p className="portal-meta">
                {path.language?.toUpperCase()} · {path.level} · {path.totalDurationMinutes || 0} min
              </p>
              <h2>{path.title}</h2>
              <p className="portal-description">{path.description || 'A structured learning path.'}</p>
              <p className="portal-meta mb-2">Created by {path.creatorName || 'OpenPath contributor'}</p>

              {path.currentUserEnrollmentId && path.currentUserEnrollmentId !== true ? (
                <div className="mb-3">
                  <div className="d-flex justify-content-between mb-1">
                    <span className="portal-meta">Progress</span>
                    <strong>{path.completionPercent || 0}%</strong>
                  </div>
                  <div className="portal-progress">
                    <span style={{ width: `${path.completionPercent || 0}%` }} />
                  </div>
                </div>
              ) : null}

              <details className="mb-3">
                <summary className="fw-semibold" style={{ cursor: 'pointer' }}>
                  View path resources ({path.items?.length || path.totalItems || 0})
                </summary>
                <ol className="mt-2 ps-3">
                  {(path.items || []).map((item) => (
                    <li key={item.id || item.sequenceNo} className="mb-2">
                      <strong>{item.sequenceNo}. {item.resourceTitle}</strong>{' '}
                      <span className="portal-meta">({item.resourceFormat} · {item.durationMinutes || 0} min)</span>
                      {item.prerequisiteSequenceNo && (
                        <div className="portal-meta">Requires step {item.prerequisiteSequenceNo}</div>
                      )}
                    </li>
                  ))}
                </ol>
              </details>

              <div className="portal-card-actions">
                <button
                  className={`portal-button ${path.currentUserEnrollmentId ? 'portal-button-secondary' : 'portal-button-primary'}`}
                  type="button"
                  disabled={Boolean(path.currentUserEnrollmentId) || enrolling === path.id}
                  onClick={() => enroll(path.id)}
                >
                  {path.currentUserEnrollmentId ? 'Enrolled' : enrolling === path.id ? 'Enrolling…' : 'Enroll in path'}
                </button>
                {path.currentUserEnrollmentId && (
                  <Link className="text-link" to="/dashboard">Continue in My Learning →</Link>
                )}
              </div>
            </article>
          ))}
        </div>
      </div>
    </PortalLayout>
  );
}
