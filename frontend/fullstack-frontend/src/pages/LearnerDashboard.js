import React, { useEffect, useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import api, { getErrorMessage } from '../services/api';
import LearningResources from '../components/LearningResources';
import PortalLayout from '../components/PortalLayout';

export default function LearnerDashboard() {
  const navigate = useNavigate();
  const [user, setUser] = useState(null);
  const [quickFilters, setQuickFilters] = useState({ q: '', language: '', level: '', topic: '' });
  const [enrollments, setEnrollments] = useState([]);
  const [bookmarks, setBookmarks] = useState([]);
  const [recommendations, setRecommendations] = useState([]);
  const [notifications, setNotifications] = useState([]);
  const [expandedEnrollment, setExpandedEnrollment] = useState(null);
  const [errors, setErrors] = useState({});
  const [loading, setLoading] = useState(true);
  const [updatingEnrollment, setUpdatingEnrollment] = useState(null);
  const [progressError, setProgressError] = useState('');

  useEffect(() => {
    try {
      setUser(JSON.parse(localStorage.getItem('user') || 'null'));
    } catch {
      setUser(null);
    }
    let active = true;
    Promise.allSettled([
      api.get('/enrollments/me'),
      api.get('/bookmarks/me'),
      api.get('/recommendations/me'),
      api.get('/notifications'),
    ])
      .then((results) => {
        if (!active) return;
        const nextErrors = {};
        if (results[0].status === 'fulfilled') setEnrollments(Array.isArray(results[0].value.data) ? results[0].value.data : []);
        else nextErrors.enrollments = getErrorMessage(results[0].reason, 'Could not load your enrollments.');
        if (results[1].status === 'fulfilled') setBookmarks(Array.isArray(results[1].value.data) ? results[1].value.data : []);
        else nextErrors.bookmarks = getErrorMessage(results[1].reason, 'Could not load your bookmarks.');
        if (results[2].status === 'fulfilled') setRecommendations(Array.isArray(results[2].value.data) ? results[2].value.data : []);
        else nextErrors.recommendations = getErrorMessage(results[2].reason, 'Could not load recommendations.');
        if (results[3].status === 'fulfilled') {
          const payload = results[3].value.data;
          setNotifications(Array.isArray(payload) ? payload : payload?.items || []);
        } else {
          nextErrors.notifications = getErrorMessage(results[3].reason, 'Could not load notifications.');
        }
        setErrors(nextErrors);
      })
      .finally(() => {
        if (active) setLoading(false);
      });
    return () => {
      active = false;
    };
  }, []);

  const completed = enrollments.filter((item) => item.status === 'COMPLETED').length;
  const activeEnrollments = enrollments.filter((item) => item.status !== 'COMPLETED');
  const unreadCount = notifications.filter((n) => !n.read).length;

  const updateStepStatus = async (enrollmentId, pathItemId, status) => {
    setUpdatingEnrollment(`${enrollmentId}-${pathItemId}`);
    setProgressError('');
    try {
      const { data } = await api.patch(`/enrollments/${enrollmentId}/progress/${pathItemId}`, { status });
      setEnrollments((current) => current.map((item) => (item.id === enrollmentId ? data : item)));
    } catch (requestError) {
      setProgressError(getErrorMessage(requestError, 'Could not update your learning progress.'));
    } finally {
      setUpdatingEnrollment(null);
    }
  };

  const completeNextStep = (enrollment) => {
    const nextItem = enrollment.items?.find((item) => item.status !== 'COMPLETED');
    if (nextItem) updateStepStatus(enrollment.id, nextItem.pathItemId, 'COMPLETED');
  };

  const markAllRead = async () => {
    try {
      await api.patch('/notifications/read-all');
      setNotifications((curr) => curr.map((n) => ({ ...n, read: true })));
    } catch {
      /* non-blocking */
    }
  };

  const submitQuickSearch = (event) => {
    event.preventDefault();
    const params = new URLSearchParams();
    Object.entries(quickFilters).forEach(([key, value]) => {
      if (value) params.set(key, value);
    });
    const query = params.toString();
    navigate(`/resources${query ? `?${query}` : ''}`);
  };

  return (
    <PortalLayout user={user} title={`Welcome back${user?.name ? `, ${user.name.split(' ')[0]}` : ''}`}>
      <div className="portal-content">
        <div className="portal-welcome">
          <div>
            <span className="portal-eyebrow">YOUR LEARNING SPACE</span>
            <p>Pick up a path, revisit saved resources, or discover multi-language materials.</p>
          </div>
          <Link className="portal-button portal-button-primary" to="/resources">Browse resources</Link>
        </div>

        <div className="portal-stat-grid">
          <div className="portal-stat"><span>Enrolled paths</span><b>{loading ? '—' : enrollments.length}</b></div>
          <div className="portal-stat"><span>In progress</span><b>{loading ? '—' : activeEnrollments.length}</b></div>
          <div className="portal-stat"><span>Completed paths</span><b>{loading ? '—' : completed}</b></div>
          <div className="portal-stat"><span>Saved resources</span><b>{loading ? '—' : bookmarks.length}</b></div>
        </div>

        <form className="portal-dashboard-search" onSubmit={submitQuickSearch}>
          <div className="portal-filter-grid">
            <div className="portal-field">
              <label htmlFor="dash-q">Find a resource</label>
              <input
                id="dash-q"
                value={quickFilters.q}
                onChange={(e) => setQuickFilters({ ...quickFilters, q: e.target.value })}
                placeholder="Title, topic or description"
              />
            </div>
            <div className="portal-field">
              <label htmlFor="dash-lang">Language</label>
              <select
                id="dash-lang"
                value={quickFilters.language}
                onChange={(e) => setQuickFilters({ ...quickFilters, language: e.target.value })}
              >
                <option value="">Any language</option>
                <option value="en">English</option>
                <option value="te">Telugu</option>
                <option value="hi">Hindi</option>
                <option value="ta">Tamil</option>
              </select>
            </div>
            <div className="portal-field">
              <label htmlFor="dash-level">Level</label>
              <select
                id="dash-level"
                value={quickFilters.level}
                onChange={(e) => setQuickFilters({ ...quickFilters, level: e.target.value })}
              >
                <option value="">Any level</option>
                <option value="BEGINNER">Beginner</option>
                <option value="INTERMEDIATE">Intermediate</option>
                <option value="ADVANCED">Advanced</option>
              </select>
            </div>
          </div>
          <div className="mt-3">
            <button className="portal-button portal-button-primary" type="submit">Search catalogue</button>
          </div>
        </form>

        <div className="portal-dashboard-columns">
          <div className="portal-dashboard-main">
            <section className="portal-section">
              <div className="portal-section-heading">
                <div><span className="portal-eyebrow">YOUR JOURNEYS</span><h2>Learning progress</h2></div>
                <Link className="text-link" to="/paths">Find a path →</Link>
              </div>
              {errors.enrollments && <p className="portal-alert" role="alert">{errors.enrollments}</p>}
              {progressError && <p className="portal-alert" role="alert">{progressError}</p>}
              {!loading && !errors.enrollments && enrollments.length === 0 && (
                <div className="portal-empty">
                  <h3>Your next step starts here</h3>
                  <p>Enroll in a learning path to record progress as you complete resources.</p>
                  <Link className="portal-button portal-button-secondary" to="/paths">Explore paths</Link>
                </div>
              )}
              <div>
                {enrollments.map((entry) => {
                  const isExpanded = expandedEnrollment === entry.id;
                  const nextItem = entry.items?.find((item) => item.status !== 'COMPLETED');
                  return (
                    <article className="portal-enrollment-card" key={entry.id}>
                      <div className="portal-enrollment">
                        <div className="portal-enrollment-icon">{entry.pathTitle?.charAt(0) || 'P'}</div>
                        <div className="portal-enrollment-body">
                          <p className="portal-meta">{entry.pathTopic || 'Learning path'} · {entry.pathLevel || ''}</p>
                          <h3>{entry.pathTitle || 'Learning path'}</h3>
                          <div className="portal-progress">
                            <span style={{ width: `${Math.min(100, entry.completionPercent || 0)}%` }} />
                          </div>
                          <small className="portal-meta">{entry.completedItems || 0} of {entry.totalItems || 0} steps complete</small>
                        </div>
                        <div className="d-flex flex-column align-items-end gap-1">
                          <strong>{entry.completionPercent || 0}%</strong>
                          {entry.status !== 'COMPLETED' && nextItem && (
                            <button
                              className="portal-inline-action"
                              type="button"
                              disabled={updatingEnrollment === `${entry.id}-${nextItem.pathItemId}`}
                              onClick={() => completeNextStep(entry)}
                            >
                              {updatingEnrollment === `${entry.id}-${nextItem.pathItemId}` ? 'Saving…' : 'Complete next step'}
                            </button>
                          )}
                          <button
                            className="portal-inline-action"
                            type="button"
                            onClick={() => setExpandedEnrollment(isExpanded ? null : entry.id)}
                          >
                            {isExpanded ? 'Hide steps' : 'View steps'}
                          </button>
                        </div>
                      </div>
                      {isExpanded && entry.items?.length > 0 && (
                        <ol className="portal-step-list">
                          {entry.items.map((item) => {
                            const done = item.status === 'COMPLETED';
                            const prereqDone = !item.prerequisiteSequenceNo || entry.items.some(
                              (p) => p.sequenceNo === item.prerequisiteSequenceNo && p.status === 'COMPLETED'
                            );
                            const busy = updatingEnrollment === `${entry.id}-${item.pathItemId}`;
                            return (
                              <li key={item.pathItemId}>
                                <div>
                                  <strong>{item.sequenceNo}. {item.resourceTitle}</strong>
                                  <div className="portal-meta">
                                    {item.resourceFormat} · {item.durationMinutes || 0} min
                                    {item.prerequisiteSequenceNo && !prereqDone ? ` · Requires step ${item.prerequisiteSequenceNo}` : ''}
                                  </div>
                                </div>
                                <div className="d-flex align-items-center gap-2">
                                  <Link className="portal-inline-action" to={`/resources/${item.resourceId}`}>
                                    Variants
                                  </Link>
                                  <button
                                    type="button"
                                    className="portal-button portal-button-secondary"
                                    disabled={busy || (!done && !prereqDone)}
                                    onClick={() => updateStepStatus(entry.id, item.pathItemId, done ? 'NOT_STARTED' : 'COMPLETED')}
                                  >
                                    {busy ? 'Saving…' : done ? 'Completed ✓' : prereqDone ? 'Mark complete' : 'Locked'}
                                  </button>
                                </div>
                              </li>
                            );
                          })}
                        </ol>
                      )}
                    </article>
                  );
                })}
              </div>
            </section>

            <section className="portal-section">
              <div className="portal-section-heading">
                <div><span className="portal-eyebrow">PICKED FOR YOU</span><h2>Recommended resources</h2></div>
              </div>
              {errors.recommendations && <p className="portal-alert" role="alert">{errors.recommendations}</p>}
              <div>
                {recommendations.slice(0, 4).map((item) => (
                  <Link className="portal-recommendation" to={`/resources/${item.id}`} key={item.id}>
                    <span className="portal-badge portal-badge-accent">
                      {(item.availableLanguages || []).join(', ').toUpperCase() || 'MULTI'}
                    </span>
                    <div className="flex-grow-1">
                      <strong>{item.title}</strong>
                      <div className="portal-meta">{item.topic} · {item.durationMinutes || 0} min</div>
                    </div>
                    <span>View →</span>
                  </Link>
                ))}
              </div>
            </section>

            <section className="portal-section" id="bookmarks">
              <div className="portal-section-heading">
                <div><span className="portal-eyebrow">YOUR LIBRARY</span><h2>Bookmarked resources</h2></div>
                <Link className="text-link" to="/resources">Discover more →</Link>
              </div>
              {errors.bookmarks && <p className="portal-alert" role="alert">{errors.bookmarks}</p>}
              {!loading && !errors.bookmarks && bookmarks.length === 0 && (
                <p className="portal-empty-inline">Your saved resources will appear here.</p>
              )}
              <div>
                {bookmarks.slice(0, 5).map((bookmark) => {
                  const resource = bookmark.resource || bookmark;
                  return (
                    <Link className="portal-recommendation" to={`/resources/${resource.id}`} key={bookmark.id || resource.id}>
                      <span className="portal-badge">★</span>
                      <div className="flex-grow-1">
                        <strong>{resource.title || 'Saved resource'}</strong>
                        <div className="portal-meta">
                          {resource.topic || 'Learning resource'} · {(resource.availableLanguages || []).join(', ').toUpperCase()}
                        </div>
                      </div>
                      <span>View →</span>
                    </Link>
                  );
                })}
              </div>
            </section>
          </div>

          <aside className="portal-dashboard-aside">
            <section className="portal-section">
              <div className="portal-section-heading">
                <div>
                  <span className="portal-eyebrow">UPDATES</span>
                  <h2>Notifications {unreadCount > 0 ? `(${unreadCount})` : ''}</h2>
                </div>
                {unreadCount > 0 && (
                  <button type="button" className="portal-inline-action" onClick={markAllRead}>Mark read</button>
                )}
              </div>
              {errors.notifications && <p className="portal-alert" role="alert">{errors.notifications}</p>}
              {!loading && !errors.notifications && notifications.length === 0 && (
                <p className="portal-empty-inline">You’re all caught up.</p>
              )}
              {notifications.slice(0, 5).map((notice, index) => (
                <article className="portal-submission" key={notice.id || index} style={{ opacity: notice.read ? 0.65 : 1 }}>
                  <strong>{notice.title || 'OpenPath update'}</strong>
                  <p>{notice.message || notice.body || 'There is a new update for your learning space.'}</p>
                </article>
              ))}
            </section>
            <LearningResources compact />
          </aside>
        </div>
      </div>
    </PortalLayout>
  );
}
