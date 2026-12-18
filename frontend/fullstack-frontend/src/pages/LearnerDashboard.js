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
  const [errors, setErrors] = useState({});
  const [loading, setLoading] = useState(true);
  const [updatingEnrollment, setUpdatingEnrollment] = useState(null);
  const [progressError, setProgressError] = useState('');

  useEffect(() => {
    try { setUser(JSON.parse(localStorage.getItem('user') || 'null')); } catch { setUser(null); }
    let active = true;
    Promise.allSettled([
      api.get('/enrollments/me'),
      api.get('/bookmarks/me'),
      api.get('/recommendations/me'),
      api.get('/notifications'),
    ]).then((results) => {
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
      } else nextErrors.notifications = getErrorMessage(results[3].reason, 'Could not load notifications.');
      setErrors(nextErrors);
    }).finally(() => { if (active) setLoading(false); });
    return () => { active = false; };
  }, []);

  const completed = enrollments.filter((item) => item.status === 'COMPLETED').length;
  const activeEnrollments = enrollments.filter((item) => item.status !== 'COMPLETED');

  const completeNextStep = async (enrollment) => {
    const nextItem = enrollment.items?.find((item) => item.status !== 'COMPLETED');
    if (!nextItem) return;
    setUpdatingEnrollment(enrollment.id);
    setProgressError('');
    try {
      const { data } = await api.patch(`/enrollments/${enrollment.id}/progress/${nextItem.pathItemId}`, { status: 'COMPLETED' });
      setEnrollments((current) => current.map((item) => item.id === enrollment.id ? data : item));
    } catch (requestError) {
      setProgressError(getErrorMessage(requestError, 'Could not update your learning progress.'));
    } finally { setUpdatingEnrollment(null); }
  };

  const submitQuickSearch = (event) => {
    event.preventDefault();
    const params = new URLSearchParams();
    Object.entries(quickFilters).forEach(([key, value]) => { if (value) params.set(key, value); });
    const query = params.toString();
    navigate(`/resources${query ? `?${query}` : ''}`);
  };

  return (
    <PortalLayout user={user} title={`Welcome back${user?.name ? `, ${user.name.split(' ')[0]}` : ''}`}>
      <div className="portal-content">
        <div className="portal-welcome"><div><span className="portal-eyebrow">YOUR LEARNING SPACE</span><p>Pick up a path, revisit something you saved, or discover a new resource.</p></div><Link className="portal-button portal-button-primary" to="/resources">Browse resources</Link></div>
        <div className="portal-stat-grid">
          <div className="portal-stat"><span>Enrolled paths</span><b>{loading ? '—' : enrollments.length}</b></div>
          <div className="portal-stat"><span>In progress</span><b>{loading ? '—' : activeEnrollments.length}</b></div>
          <div className="portal-stat"><span>Completed paths</span><b>{loading ? '—' : completed}</b></div>
          <div className="portal-stat"><span>Saved resources</span><b>{loading ? '—' : bookmarks.length}</b></div>
        </div>
        <form className="portal-dashboard-search" onSubmit={submitQuickSearch}>
          <label><span>Find a resource</span><input value={quickFilters.q} onChange={(e) => setQuickFilters({ ...quickFilters, q: e.target.value })} placeholder="Search title, topic or description" /></label>
          <label><span>Language</span><select value={quickFilters.language} onChange={(e) => setQuickFilters({ ...quickFilters, language: e.target.value })}><option value="">Any language</option><option value="en">English</option><option value="te">Telugu</option><option value="hi">Hindi</option><option value="ta">Tamil</option></select></label>
          <label><span>Level</span><select value={quickFilters.level} onChange={(e) => setQuickFilters({ ...quickFilters, level: e.target.value })}><option value="">Any level</option><option value="BEGINNER">Beginner</option><option value="INTERMEDIATE">Intermediate</option><option value="ADVANCED">Advanced</option></select></label>
          <label><span>Topic</span><input value={quickFilters.topic} onChange={(e) => setQuickFilters({ ...quickFilters, topic: e.target.value })} placeholder="Any topic" /></label>
          <button className="portal-button portal-button-primary" type="submit">Search</button>
        </form>
        <div className="portal-dashboard-columns">
          <div className="portal-dashboard-main">
            <section className="portal-section">
              <div className="portal-section-heading"><div><span className="portal-eyebrow">YOUR JOURNEYS</span><h2>Learning progress</h2></div><Link to="/paths">Find a path →</Link></div>
              {errors.enrollments && <p className="portal-alert" role="alert">{errors.enrollments}</p>}
              {progressError && <p className="portal-alert" role="alert">{progressError}</p>}
              {!loading && !errors.enrollments && enrollments.length === 0 && <div className="portal-empty"><h3>Your next step starts here</h3><p>Enroll in a learning path to record progress as you complete resources.</p><Link className="portal-button portal-button-secondary" to="/paths">Explore paths</Link></div>}
              <div className="portal-enrollment-list">{enrollments.map((entry) => (
                <article className="portal-enrollment" key={entry.id}>
                  <div className="portal-enrollment-icon">{entry.pathTitle?.charAt(0) || 'P'}</div>
                  <div className="portal-enrollment-body"><p className="portal-meta">{entry.pathTopic || 'Learning path'} · {entry.pathLevel || ''}</p><h3>{entry.pathTitle || 'Learning path'}</h3><div className="portal-progress"><span style={{ width: `${Math.min(100, entry.completionPercent || 0)}%` }} /></div><small>{entry.completedItems || 0} of {entry.totalItems || 0} steps complete</small></div>
                  <div className="portal-enrollment-actions"><b className="portal-percent">{entry.completionPercent || 0}%</b>{entry.status !== 'COMPLETED' && entry.items?.some((item) => item.status !== 'COMPLETED') && <button className="portal-inline-action" type="button" disabled={updatingEnrollment === entry.id} onClick={() => completeNextStep(entry)}>{updatingEnrollment === entry.id ? 'Saving…' : 'Complete next step'}</button>}</div>
                </article>
              ))}</div>
            </section>
            <section className="portal-section">
              <div className="portal-section-heading"><div><span className="portal-eyebrow">PICKED FOR YOU</span><h2>Recommended resources</h2></div></div>
              {errors.recommendations && <p className="portal-alert" role="alert">{errors.recommendations}</p>}
              <div className="portal-recommendation-list">{recommendations.slice(0, 4).map((item) => <a className="portal-recommendation" href={item.url} key={item.id} target="_blank" rel="noreferrer"><span>{item.format || 'RESOURCE'}</span><div><b>{item.title}</b><small>{item.topic} · {item.durationMinutes || 0} min</small></div><i>↗</i></a>)}</div>
            </section>
            <section className="portal-section" id="bookmarks">
              <div className="portal-section-heading"><div><span className="portal-eyebrow">YOUR LIBRARY</span><h2>Bookmarked resources</h2></div><Link to="/resources">Discover more →</Link></div>
              {errors.bookmarks && <p className="portal-alert" role="alert">{errors.bookmarks}</p>}
              {!loading && !errors.bookmarks && bookmarks.length === 0 && <p className="portal-empty-inline">Your saved resources will appear here.</p>}
              <div className="portal-bookmark-list">{bookmarks.slice(0, 5).map((bookmark) => {
                const resource = bookmark.resource || bookmark;
                return <a className="portal-recommendation" href={resource.url} key={bookmark.id || resource.id} target="_blank" rel="noreferrer"><span>★</span><div><b>{resource.title || 'Saved resource'}</b><small>{resource.topic || 'Learning resource'} · {resource.format || ''}</small></div><i>↗</i></a>;
              })}</div>
            </section>
          </div>
          <aside className="portal-dashboard-aside">
            <section className="portal-section portal-notification-panel">
              <div className="portal-section-heading"><div><span className="portal-eyebrow">UPDATES</span><h2>Notifications</h2></div></div>
              {errors.notifications && <p className="portal-alert" role="alert">{errors.notifications}</p>}
              {!loading && !errors.notifications && notifications.length === 0 && <p className="portal-empty-inline">You’re all caught up.</p>}
              {notifications.slice(0, 5).map((notice, index) => <article className="portal-notification" key={notice.id || index}><i /><div><b>{notice.title || 'OpenPath update'}</b><p>{notice.message || notice.body || 'There is a new update for your learning space.'}</p></div></article>)}
            </section>
            <LearningResources compact />
          </aside>
        </div>
      </div>
    </PortalLayout>
  );
}
