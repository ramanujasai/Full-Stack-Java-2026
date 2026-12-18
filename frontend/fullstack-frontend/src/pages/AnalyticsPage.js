import React, { useEffect, useRef, useState } from 'react';
import Chart from 'chart.js/auto';
import api, { getErrorMessage } from '../services/api';
import { formatLanguageLabel } from '../constants/languages';
import PortalLayout from '../components/PortalLayout';

export default function AnalyticsPage() {
  const [user, setUser] = useState(null);
  const [report, setReport] = useState(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const langCanvasRef = useRef(null);
  const formatCanvasRef = useRef(null);

  useEffect(() => {
    try {
      setUser(JSON.parse(localStorage.getItem('user') || 'null'));
    } catch {
      setUser(null);
    }
  }, []);

  useEffect(() => {
    let active = true;
    setLoading(true);
    api.get('/reports/accessibility')
      .then(({ data }) => {
        if (active) setReport(data);
      })
      .catch((requestError) => {
        if (active) setError(getErrorMessage(requestError, 'Could not load analytics report.'));
      })
      .finally(() => {
        if (active) setLoading(false);
      });
    return () => {
      active = false;
    };
  }, []);

  useEffect(() => {
    if (!report) return undefined;

    let langChart;
    let formatChart;

    if (langCanvasRef.current) {
      const langEntries = Object.entries(report.languageCounts || {});
      langChart = new Chart(langCanvasRef.current, {
        type: 'bar',
        data: {
          labels: langEntries.map(([code]) => formatLanguageLabel(code)),
          datasets: [
            {
              label: 'Approved variants',
              data: langEntries.map(([, count]) => count),
              backgroundColor: '#0f766e',
              borderRadius: 6,
            },
          ],
        },
        options: {
          responsive: true,
          maintainAspectRatio: false,
          plugins: { legend: { display: false } },
          scales: { y: { beginAtZero: true, ticks: { precision: 0 } } },
        },
      });
    }

    if (formatCanvasRef.current) {
      const formatEntries = Object.entries(report.formatCounts || {});
      formatChart = new Chart(formatCanvasRef.current, {
        type: 'doughnut',
        data: {
          labels: formatEntries.map(([fmt]) => fmt),
          datasets: [
            {
              data: formatEntries.map(([, count]) => count),
              backgroundColor: ['#0f766e', '#0284c7', '#6366f1', '#d97706', '#059669', '#64748b'],
            },
          ],
        },
        options: {
          responsive: true,
          maintainAspectRatio: false,
        },
      });
    }

    return () => {
      if (langChart) langChart.destroy();
      if (formatChart) formatChart.destroy();
    };
  }, [report]);

  const exportCsv = () => {
    if (!report) return;
    const rows = [
      ['Metric', 'Value'],
      ['Total Resources', report.totalResources],
      ['Approved Resources', report.approvedResources],
      ['Pending Review Resources', report.pendingReviewResources],
      ['Rejected Resources', report.rejectedResources],
      ['Accessibility Verified Resources', report.accessibilityVerifiedResources],
      ['Approved Variants', report.totalVariants],
      ['Low Bandwidth Resources (<=10MB)', report.lowBandwidthResources],
      ['Low Bandwidth Variants (<=10MB)', report.lowBandwidthVariants],
      ['Published Paths', report.publishedPaths],
      ['Total Enrollments', report.totalEnrollments],
      ['Completed Enrollments', report.completedEnrollments],
      ...Object.entries(report.languageCounts || {}).map(([lang, count]) => [`Language: ${lang}`, count]),
      ...Object.entries(report.formatCounts || {}).map(([fmt, count]) => [`Format: ${fmt}`, count]),
    ];
    const csv = rows.map((r) => r.map((c) => `"${String(c).replaceAll('"', '""')}"`).join(',')).join('\n');
    const blob = new Blob([csv], { type: 'text/csv;charset=utf-8;' });
    const url = URL.createObjectURL(blob);
    const link = document.createElement('a');
    link.href = url;
    link.download = 'openpath-accessibility-analytics.csv';
    link.click();
    URL.revokeObjectURL(url);
  };

  return (
    <PortalLayout user={user} title="Learning access analytics">
      <div className="portal-content">
        <div className="portal-welcome">
          <p className="portal-intro mb-0">
            Platform coverage across approved language variants, low-bandwidth availability, accessibility verification, and path completions.
          </p>
          {report && (
            <button type="button" className="portal-button portal-button-secondary" onClick={exportCsv}>
              Export CSV report
            </button>
          )}
        </div>

        {loading && <p className="portal-state" role="status">Loading analytics…</p>}
        {error && <p className="portal-alert" role="alert">{error}</p>}

        {!loading && report && (
          <>
            <div className="portal-stat-grid">
              <div className="portal-stat">
                <span>Approved resources</span>
                <b>{report.approvedResources}</b>
              </div>
              <div className="portal-stat">
                <span>Approved variants</span>
                <b>{report.totalVariants}</b>
              </div>
              <div className="portal-stat">
                <span>Low-bandwidth resources</span>
                <b>{report.lowBandwidthResources}</b>
              </div>
              <div className="portal-stat">
                <span>Completed enrollments</span>
                <b>{report.completedEnrollments} / {report.totalEnrollments}</b>
              </div>
            </div>

            <div className="portal-chart-grid">
              <section className="portal-panel" aria-labelledby="chart-lang-title">
                <div className="portal-section-heading">
                  <div>
                    <span className="portal-eyebrow">LANGUAGE COVERAGE</span>
                    <h2 id="chart-lang-title">Variants by language</h2>
                  </div>
                </div>
                <div className="portal-chart-box">
                  <canvas ref={langCanvasRef} aria-label="Bar chart of approved resource variants by language" />
                </div>
              </section>

              <section className="portal-panel" aria-labelledby="chart-format-title">
                <div className="portal-section-heading">
                  <div>
                    <span className="portal-eyebrow">FORMAT DISTRIBUTION</span>
                    <h2 id="chart-format-title">Variants by format</h2>
                  </div>
                </div>
                <div className="portal-chart-box">
                  <canvas ref={formatCanvasRef} aria-label="Doughnut chart of approved resource variants by format" />
                </div>
              </section>
            </div>

            <section className="portal-panel mt-4">
              <span className="portal-eyebrow">SDG MEASUREMENT NOTE</span>
              <p className="portal-meta mt-2">
                Counts reflect recorded platform entities ({report.accessibilityVerifiedResources} accessibility-verified resources, {report.lowBandwidthVariants} low-bandwidth variants ≤ 10 MB, {report.publishedPaths} published paths) without claiming external societal outcomes.
              </p>
            </section>
          </>
        )}
      </div>
    </PortalLayout>
  );
}
