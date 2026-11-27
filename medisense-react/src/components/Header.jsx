import { useState } from 'react';
import { Link, useLocation } from 'react-router-dom';
import { useAppState } from '../context/AppContext';

const navLinks = [
  { path: '/', label: 'Home', id: 'nav-home' },
  { path: '/assessment', label: 'Assessment', id: 'nav-assessment' },
  { path: '/hospitals', label: 'Hospitals', id: 'nav-hospitals' },
  { path: '/about', label: 'About', id: 'nav-about' },
];

function getActiveId(pathname) {
  if (pathname === '/') return 'nav-home';
  if (pathname.startsWith('/assessment') || pathname.startsWith('/loading') || pathname.startsWith('/results'))
    return 'nav-assessment';
  if (pathname.startsWith('/hospitals')) return 'nav-hospitals';
  if (pathname.startsWith('/about')) return 'nav-about';
  return 'nav-home';
}

export default function Header() {
  const location = useLocation();
  const activeId = getActiveId(location.pathname);
  const { state } = useAppState();
  const [showProfileMenu, setShowProfileMenu] = useState(false);

  return (
    <header className="header">
      <div className="header__inner">
        {/* Brand */}
        <Link to="/" className="brand">
          <div className="brand__icon">
            <svg fill="none" viewBox="0 0 24 24" stroke="currentColor" strokeWidth="2.2">
              <path strokeLinecap="round" strokeLinejoin="round" d="M12 4.5v15m7.5-7.5h-15" />
            </svg>
          </div>
          <div className="brand__text">
            <span className="brand__name">MediSense</span>
            <span className="brand__dot"></span>
          </div>
        </Link>

        {/* Desktop Nav */}
        <nav className="nav">
          {navLinks.map((link) => (
            <Link
              key={link.id}
              to={link.path}
              id={link.id}
              className={`nav__link ${activeId === link.id ? 'nav__link--active' : ''}`}
            >
              {link.label}
            </Link>
          ))}
        </nav>

        {/* Actions */}
        <div className="header__actions" style={{ position: 'relative' }}>
          <Link to="/assessment" className="btn-assessment-header">
            Start Assessment
          </Link>
          <button
            type="button"
            id="profile-session-btn"
            className="profile-icon"
            title="Session & Account Information"
            onClick={() => setShowProfileMenu((prev) => !prev)}
            style={{ background: 'none', border: 'none', cursor: 'pointer', padding: 0 }}
          >
            <svg fill="none" viewBox="0 0 24 24" stroke="currentColor" strokeWidth="1.8">
              <path
                strokeLinecap="round"
                strokeLinejoin="round"
                d="M15.75 6a3.75 3.75 0 11-7.5 0 3.75 3.75 0 017.5 0zM4.501 20.118a7.5 7.5 0 0114.998 0A17.933 17.933 0 0112 21.75c-2.676 0-5.216-.584-7.499-1.632z"
              />
            </svg>
          </button>

          {/* Profile / Session Dropdown */}
          {showProfileMenu && (
            <div
              style={{
                position: 'absolute',
                top: 'calc(100% + 8px)',
                right: 0,
                width: '260px',
                background: '#FFFFFF',
                borderRadius: '8px',
                boxShadow: '0 10px 15px -3px rgba(0, 0, 0, 0.1), 0 4px 6px -2px rgba(0, 0, 0, 0.05)',
                border: '1px solid #E2E8F0',
                padding: '16px',
                zIndex: 100,
                color: '#1A202C',
                fontSize: '13px',
              }}
            >
              <div style={{ display: 'flex', alignItems: 'center', gap: '8px', marginBottom: '8px' }}>
                <span className="status-dot__circle status-dot__circle--primary"></span>
                <strong>Clinical Session: Active</strong>
              </div>
              <p style={{ margin: '0 0 10px 0', color: '#718096', fontSize: '12px' }}>
                Spring Boot REST &amp; MySQL Connected
              </p>
              {state.assessmentResult ? (
                <div style={{ background: '#F7FAFC', padding: '8px', borderRadius: '6px', marginBottom: '8px' }}>
                  <div style={{ fontSize: '11px', color: '#718096' }}>Recent Assessment:</div>
                  <strong style={{ fontSize: '12px', color: 'var(--color-primary)' }}>
                    {state.assessmentResult.referenceId}
                  </strong>
                  <div style={{ marginTop: '6px' }}>
                    <Link
                      to="/results"
                      style={{ color: 'var(--color-primary)', textDecoration: 'underline', fontSize: '12px' }}
                      onClick={() => setShowProfileMenu(false)}
                    >
                      View Results →
                    </Link>
                  </div>
                </div>
              ) : (
                <p style={{ margin: '0 0 8px 0', color: '#718096', fontSize: '12px' }}>
                  No active assessment completed in this session.
                </p>
              )}
              <button
                type="button"
                onClick={() => setShowProfileMenu(false)}
                style={{
                  width: '100%',
                  padding: '6px',
                  background: '#EDF2F7',
                  border: 'none',
                  borderRadius: '4px',
                  cursor: 'pointer',
                  fontSize: '12px',
                }}
              >
                Close
              </button>
            </div>
          )}
        </div>
      </div>
    </header>
  );
}
