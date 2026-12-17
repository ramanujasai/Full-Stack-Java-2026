import React, { useEffect, useState } from 'react';
import { useNavigate } from 'react-router-dom';

function Icon({ name }) {
  const paths = {
    home:<><path d="M3 11l9-7 9 7"/><path d="M5 10v10h14V10"/><path d="M9 20v-6h6v6"/></>,
    book:<><path d="M4 19.5A2.5 2.5 0 0 1 6.5 17H20V4H6.5A2.5 2.5 0 0 0 4 6.5z"/><path d="M4 6.5v13A2.5 2.5 0 0 0 6.5 22H20v-5"/></>,
    folder:<><path d="M3 6h7l2 2h9v10H3z"/><path d="M3 10h18"/></>,
    calendar:<><rect x="3" y="5" width="18" height="16" rx="2"/><path d="M16 3v4M8 3v4M3 10h18"/></>,
    chart:<><path d="M4 20V10M10 20V4M16 20v-7M22 20H2"/></>,
    users:<><circle cx="9" cy="8" r="3"/><path d="M3 20a6 6 0 0 1 12 0M16 5a3 3 0 0 1 0 6M17 15a5 5 0 0 1 4 5"/></>,
    settings:<><circle cx="12" cy="12" r="3"/><path d="M19.4 15a1.7 1.7 0 0 0 .3 1.9l.1.1-1.8 1.8-.1-.1a1.7 1.7 0 0 0-1.9-.3 1.7 1.7 0 0 0-1 1.6v.2H9.8V20a1.7 1.7 0 0 0-1-1.6 1.7 1.7 0 0 0-1.9.3l-.1.1L5 17l.1-.1a1.7 1.7 0 0 0 .3-1.9 1.7 1.7 0 0 0-1.6-1H3.6v-2.5h.2a1.7 1.7 0 0 0 1.6-1A1.7 1.7 0 0 0 5 8.6L5 8.5 6.8 6.7l.1.1a1.7 1.7 0 0 0 1.9.3 1.7 1.7 0 0 0 1-1.6v-.2h2.5v.2a1.7 1.7 0 0 0 1 1.6 1.7 1.7 0 0 0 1.9-.3l.1-.1L17 8.5l-.1.1a1.7 1.7 0 0 0-.3 1.9 1.7 1.7 0 0 0 1.6 1h.2V14h-.2a1.7 1.7 0 0 0-1.6 1z"/></>,
    search:<><circle cx="11" cy="11" r="7"/><path d="m20 20-4-4"/></>,
    bell:<><path d="M18 8a6 6 0 0 0-12 0c0 7-3 7-3 9h18c0-2-3-2-3-9"/><path d="M10 21h4"/></>,
    menu:<><path d="M4 6h16M4 12h16M4 18h16"/></>,
    clock:<><circle cx="12" cy="12" r="9"/><path d="M12 7v5l3 2"/></>,
    flame:<><path d="M12 22c4 0 7-3 7-7 0-3-2-5-4-7 0 3-2 4-3 4 1-4-1-7-4-9 1 5-3 7-3 12 0 4 3 7 7 7z"/></>,
    logout:<><path d="M10 17l5-5-5-5M15 12H3"/><path d="M14 3h6v18h-6"/></>
  };
  return <svg className="icon" viewBox="0 0 24 24">{paths[name]}</svg>;
}

export default function Home() {
  const [user, setUser] = useState(null);
  const [token, setToken] = useState('');
  const navigate = useNavigate();

  useEffect(() => {
    const storedUser = JSON.parse(localStorage.getItem('user'));
    const storedToken = localStorage.getItem('token');
    
    if (!storedToken) {
      navigate('/login');
    } else {
      setUser(storedUser);
      setToken(storedToken);
    }
  }, [navigate]);

  const handleLogout = () => {
    localStorage.removeItem('token');
    localStorage.removeItem('user');
    navigate('/login');
  };

  if (!user) return <p>Loading...</p>;

  const firstName = user.name ? user.name.split(' ')[0] : 'Learner';
  const initials = user.name ? user.name.split(' ').map(part => part[0]).join('').slice(0,2).toUpperCase() : 'L';

  return (
    <main className="dashboard-shell">
      <aside className="sidebar">
        <a className="brand" href="/home"><span className="brand-mark">&lt;/&gt;</span> CodeCraft</a>
        <nav className="nav-list">
          <a className="nav-item active" href="/home"><Icon name="home"/>Overview</a>
          <a className="nav-item" href="#courses"><Icon name="book"/>My courses</a>
          <a className="nav-item" href="#projects"><Icon name="folder"/>Projects</a>
          <a className="nav-item" href="#schedule"><Icon name="calendar"/>Schedule</a>
        </nav>
        <span className="nav-section">Insights</span>
        <nav className="nav-list">
          <a className="nav-item" href="#progress"><Icon name="chart"/>Progress</a>
          <a className="nav-item" href="#community"><Icon name="users"/>Community</a>
        </nav>
        <div className="sidebar-bottom">
          <button className="nav-item" onClick={() => navigator.clipboard.writeText(token)}><Icon name="folder"/>Copy token</button>
          <button className="nav-item" onClick={handleLogout}><Icon name="logout"/>Log out</button>
        </div>
      </aside>

      <section className="dashboard-main">
        <header className="topbar">
          <button className="icon-button mobile-menu" aria-label="Open menu"><Icon name="menu"/></button>
          <label className="search"><Icon name="search"/><input aria-label="Search" placeholder="Search courses and projects"/></label>
          <div className="topbar-actions">
            <button className="icon-button" aria-label="Notifications"><Icon name="bell"/></button>
            <div className="profile-chip"><div className="profile-avatar">{initials}</div><div><strong>{user.name || 'Learner'}</strong><small>{user.role || 'LEARNER'}</small></div></div>
          </div>
        </header>

        <div className="dashboard-content">
          <div className="welcome-row">
            <div><h1>Good morning, {firstName}</h1><p>Ready to make progress today?</p></div>
            <span className="date-pill">Tuesday, Dec 17</span>
          </div>

          <div className="hero-grid">
            <article className="continue-card">
              <div className="continue-copy">
                <span className="course-label">Continue learning</span>
                <h2>Spring Boot Microservices</h2>
                <p>Lesson 8 of 12 · Building resilient APIs</p>
                <div className="continue-action"><button>Continue course</button><span>68% complete</span></div>
              </div>
              <div className="course-art" aria-hidden="true"><div className="code-window"><div className="code-toolbar"><i/><i/><i/></div><div className="code-lines"><span/><span/><span/><span/></div></div></div>
            </article>

            <aside className="stats-card">
              <h3>Weekly overview</h3>
              <div className="stat-row"><div className="stat-icon"><Icon name="flame"/></div><div><strong>5 days</strong><small>Learning streak</small></div></div>
              <div className="stat-row"><div><span className="progress-ring"/></div><div><strong>76%</strong><small>Weekly goal</small></div></div>
            </aside>
          </div>

          <div className="section-heading" id="courses"><h2>My courses</h2><a href="#all-courses">View all courses →</a></div>
          <section className="course-grid">
            <article className="course-card">
              <div className="course-cover java"><span>Intermediate</span><div className="cover-symbol">Java</div></div>
              <div className="course-body"><h3>Java Core Fundamentals</h3><div className="course-meta"><span>18 lessons</span><span>72%</span></div><div className="mini-progress"><i style={{width:'72%'}}/></div></div>
            </article>
            <article className="course-card">
              <div className="course-cover spring"><span>Advanced</span><div className="cover-symbol">SB</div></div>
              <div className="course-body"><h3>Spring Boot APIs</h3><div className="course-meta"><span>24 lessons</span><span>68%</span></div><div className="mini-progress"><i style={{width:'68%'}}/></div></div>
            </article>
            <article className="course-card">
              <div className="course-cover react"><span>Beginner</span><div className="cover-symbol">R</div></div>
              <div className="course-body"><h3>React Interface Design</h3><div className="course-meta"><span>16 lessons</span><span>34%</span></div><div className="mini-progress"><i style={{width:'34%'}}/></div></div>
            </article>
          </section>
        </div>
      </section>
    </main>
  );
}