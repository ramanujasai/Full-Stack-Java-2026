import React, { useState } from 'react';

const collections = [
  {
    id: 'books',
    title: 'Recommended Books',
    icon: '📚',
    links: [
      { label: 'Spring in Action (6th Ed.)', meta: 'Craig Walls · Spring Boot', url: 'https://www.manning.com/books/spring-in-action-sixth-edition' },
      { label: 'Learning React (2nd Ed.)', meta: 'Kirupa Chinnathambi · React', url: 'https://www.learningreact.com/' },
      { label: 'Full Stack Development with Spring Boot 3 and React', meta: 'Juha Helin · Full-Stack', url: 'https://www.packtpub.com/' },
      { label: 'Effective Java (3rd Ed.)', meta: 'Joshua Bloch · Java Best Practices', url: 'https://www.oreilly.com/library/view/effective-java-3rd/9780134685991/' },
      { label: 'RESTful Web Services', meta: 'Richardson & Amundsen · API Design', url: 'https://www.oreilly.com/library/view/restful-web-services/9780596529260/' },
      { label: 'JavaScript (The Good Parts)', meta: 'Douglas Crockford · JS Fundamentals', url: 'https://www.oreilly.com/library/view/javascript-the-good-parts/9780596517748/' },
    ],
  },
  {
    id: 'youtube',
    title: 'YouTube Channels',
    icon: '📺',
    links: [
      { label: 'Telusko', meta: 'Java, Spring Boot & Microservices', url: 'https://www.youtube.com/@Telusko' },
      { label: 'Traversy Media', meta: 'React & Full-Stack Web Dev', url: 'https://www.youtube.com/@TraversyMedia' },
      { label: 'Code With Harry', meta: 'Web Development & React (Hindi)', url: 'https://www.youtube.com/@CodeWithHarry' },
      { label: 'freeCodeCamp.org', meta: 'Complete Long-Form Courses', url: 'https://www.youtube.com/@freecodecamp' },
      { label: 'Web Dev Simplified', meta: 'React & Modern JavaScript', url: 'https://www.youtube.com/@WebDevSimplified' },
      { label: 'Academind', meta: 'Full-Stack, React & Node.js', url: 'https://www.youtube.com/@academind' },
      { label: 'Amigoscode', meta: 'Java & Spring Boot Backend', url: 'https://www.youtube.com/@amigoscode' },
      { label: 'Fireship', meta: 'Fast-Paced Web Dev Refreshers', url: 'https://www.youtube.com/@Fireship' },
    ],
  },
  {
    id: 'courses',
    title: 'Online Platforms',
    icon: '🎓',
    links: [
      { label: 'Udemy — Spring Boot & React', meta: 'Self-paced video courses', url: 'https://www.udemy.com/' },
      { label: 'freeCodeCamp', meta: 'Free interactive curricula', url: 'https://www.freecodecamp.org/' },
      { label: 'Coursera — Full-Stack', meta: 'University-level programs', url: 'https://www.coursera.org/' },
      { label: 'LinkedIn Learning', meta: 'Professional dev paths', url: 'https://www.linkedin.com/learning/' },
      { label: 'Pluralsight', meta: 'Java, Spring & React assessments', url: 'https://www.pluralsight.com/' },
      { label: 'Educative', meta: 'Interactive browser coding', url: 'https://www.educative.io/' },
    ],
  },
  {
    id: 'docs',
    title: 'Official Documentation',
    icon: '📖',
    links: [
      { label: 'Spring Boot', meta: 'Guides & API reference', url: 'https://spring.io/projects/spring-boot' },
      { label: 'Spring Security', meta: 'JWT & authorization guides', url: 'https://spring.io/projects/spring-security' },
      { label: 'React', meta: 'Official React docs', url: 'https://react.dev/' },
      { label: 'React Router', meta: 'Client-side routing', url: 'https://reactrouter.com/' },
      { label: 'Axios', meta: 'HTTP client reference', url: 'https://axios-http.com/' },
      { label: 'JWT.io', meta: 'JWT debugger & specs', url: 'https://jwt.io/' },
      { label: 'MDN Web Docs', meta: 'HTML, CSS, JS & Accessibility', url: 'https://developer.mozilla.org/' },
      { label: 'Java Docs', meta: 'Oracle Java API reference', url: 'https://docs.oracle.com/en/java/' },
      { label: 'MySQL Docs', meta: 'SQL & schema reference', url: 'https://dev.mysql.com/doc/' },
      { label: 'Git Docs', meta: 'Version control workflows', url: 'https://git-scm.com/doc' },
    ],
  },
  {
    id: 'blogs',
    title: 'Blogs & Articles',
    icon: '✍️',
    links: [
      { label: 'Baeldung', meta: 'Spring Boot, JWT & JPA guides', url: 'https://www.baeldung.com/' },
      { label: 'Medium', meta: 'Community engineering stories', url: 'https://medium.com/' },
      { label: 'Dev.to', meta: 'Developer community articles', url: 'https://dev.to/' },
      { label: 'DZone', meta: 'Java & architecture best practices', url: 'https://dzone.com/' },
      { label: 'CSS-Tricks', meta: 'CSS & responsive UI guides', url: 'https://css-tricks.com/' },
      { label: 'Scotch.io', meta: 'Web development tutorials', url: 'https://scotch.io/' },
    ],
  },
  {
    id: 'practice',
    title: 'Practice & Coding',
    icon: '💻',
    links: [
      { label: 'LeetCode', meta: 'Coding & interview problems', url: 'https://leetcode.com/' },
      { label: 'HackerRank', meta: 'Java, SQL & algorithm challenges', url: 'https://hackerrank.com/' },
      { label: 'GitHub', meta: 'Open-source collaboration', url: 'https://github.com/' },
      { label: 'CodePen', meta: 'HTML/CSS/JS frontend playground', url: 'https://codepen.io/' },
    ],
  },
];

export default function LearningResources({ compact = false }) {
  const [activeCategory, setActiveCategory] = useState('all');
  const [expandedCompact, setExpandedCompact] = useState(false);

  const visibleCollections = activeCategory === 'all'
    ? collections
    : collections.filter((c) => c.id === activeCategory);

  return (
    <section className={`learning-sources ${compact ? 'learning-sources-compact' : ''}`} aria-labelledby="learning-sources-title">
      <div className="portal-section-heading">
        <div>
          <span className="portal-eyebrow">KEEP EXPLORING</span>
          <h2 id="learning-sources-title">Learning sources</h2>
        </div>
        {compact && (
          <button
            type="button"
            className="portal-inline-action"
            onClick={() => setExpandedCompact((v) => !v)}
          >
            {expandedCompact ? 'Show fewer' : 'Show all'}
          </button>
        )}
      </div>

      {!compact && (
        <div className="learning-source-tabs" role="tablist" aria-label="Filter learning sources">
          <button
            type="button"
            role="tab"
            aria-selected={activeCategory === 'all'}
            className={activeCategory === 'all' ? 'is-active' : ''}
            onClick={() => setActiveCategory('all')}
          >
            All ({collections.reduce((sum, c) => sum + c.links.length, 0)})
          </button>
          {collections.map((c) => (
            <button
              key={c.id}
              type="button"
              role="tab"
              aria-selected={activeCategory === c.id}
              className={activeCategory === c.id ? 'is-active' : ''}
              onClick={() => setActiveCategory(c.id)}
            >
              {c.icon} {c.title}
            </button>
          ))}
        </div>
      )}

      <div className="learning-source-grid">
        {visibleCollections.map((collection) => {
          const items = compact && !expandedCompact ? collection.links.slice(0, 3) : collection.links;
          return (
            <article className="learning-source-card" key={collection.title}>
              <h3><span aria-hidden="true">{collection.icon}</span>{collection.title}</h3>
              <ul>
                {items.map((item) => (
                  <li key={item.label}>
                    <a href={item.url} target="_blank" rel="noreferrer" title={item.meta}>
                      <span>
                        <strong>{item.label}</strong>
                        {!compact && <small>{item.meta}</small>}
                      </span>
                      <span aria-hidden="true">↗</span>
                    </a>
                  </li>
                ))}
              </ul>
            </article>
          );
        })}
      </div>
    </section>
  );
}
