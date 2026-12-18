import React from 'react';

const collections = [
  {
    title: 'Books',
    icon: '📚',
    links: [
      ['Spring in Action', 'https://www.manning.com/books/spring-in-action-sixth-edition'],
      ['Learning React', 'https://www.oreilly.com/library/view/learning-react-2nd/9781492051718/'],
    ],
  },
  {
    title: 'YouTube channels',
    icon: '📺',
    links: [
      ['Telusko', 'https://www.youtube.com/@Telusko'],
      ['Traversy Media', 'https://www.youtube.com/@TraversyMedia'],
    ],
  },
  {
    title: 'Online courses',
    icon: '🎓',
    links: [
      ['Spring Boot courses', 'https://www.udemy.com/topic/spring-boot/'],
      ['React courses', 'https://www.coursera.org/learn/front-end-react'],
    ],
  },
  {
    title: 'Documentation',
    icon: '📖',
    links: [
      ['Spring Boot docs', 'https://docs.spring.io/spring-boot/index.html'],
      ['React docs', 'https://react.dev/learn'],
    ],
  },
  {
    title: 'Blogs & articles',
    icon: '✍️',
    links: [
      ['Baeldung: Spring tutorials', 'https://www.baeldung.com/spring-tutorial'],
      ['freeCodeCamp: React articles', 'https://www.freecodecamp.org/news/tag/react/'],
    ],
  },
];

export default function LearningResources({ compact = false }) {
  return (
    <section className={`learning-sources ${compact ? 'learning-sources-compact' : ''}`} aria-labelledby="learning-sources-title">
      <div className="portal-section-heading">
        <div>
          <span className="portal-eyebrow">KEEP EXPLORING</span>
          <h2 id="learning-sources-title">Learning sources</h2>
        </div>
      </div>
      <div className="learning-source-grid">
        {collections.map((collection) => (
          <article className="learning-source-card" key={collection.title}>
            <h3><span aria-hidden="true">{collection.icon}</span>{collection.title}</h3>
            <ul>
              {collection.links.map(([label, url]) => (
                <li key={label}>
                  <a href={url} target="_blank" rel="noreferrer">{label}<span aria-hidden="true">↗</span></a>
                </li>
              ))}
            </ul>
          </article>
        ))}
      </div>
    </section>
  );
}
