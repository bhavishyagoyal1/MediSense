import { useState } from 'react';
import { Link } from 'react-router-dom';

const policyModals = {
  privacy: {
    title: 'Privacy & Data Protection Notice',
    content: (
      <>
        <p>MediSense is engineered to prioritize user privacy and health information safety:</p>
        <ul style={{ paddingLeft: '20px', marginTop: '10px' }}>
          <li>No sensitive patient health narratives are logged in plaintext application telemetry or audit events.</li>
          <li>Assessments are persisted in a secured MySQL database with unique server-generated reference identifiers.</li>
          <li>Patient IP addresses are hashed using SHA-256 for audit tracking and rate limiting.</li>
          <li>We never sell, rent, or trade symptom assessment data to third-party advertising brokers.</li>
        </ul>
      </>
    ),
  },
  terms: {
    title: 'Terms of Use & Clinical Disclaimer',
    content: (
      <>
        <p>By using the MediSense Health Assistant platform, you acknowledge and agree that:</p>
        <ul style={{ paddingLeft: '20px', marginTop: '10px' }}>
          <li>MediSense is an educational health guidance and triage platform, not a licensed medical diagnosis service.</li>
          <li>Information provided does not replace clinical consultation, laboratory evaluation, or physical examination.</li>
          <li>In an acute emergency (e.g. chest pain, breathing arrest, heavy bleeding), contact emergency services (112 or 911) immediately.</li>
        </ul>
      </>
    ),
  },
  advisory: {
    title: 'Clinical Advisory & Triage Engine Standards',
    content: (
      <>
        <p>The MediSense clinical urgency framework is built on independent physiological safety triage:</p>
        <ul style={{ paddingLeft: '20px', marginTop: '10px' }}>
          <li>Clinical safety rules evaluate recognized emergency red flags independently of statistical algorithms.</li>
          <li>Urgency grading (Low, Moderate, Prompt Care, Emergency) directs patients toward appropriate healthcare resources.</li>
          <li>Supportive recommendations emphasize rest, hydration, and medical consultation thresholds.</li>
        </ul>
      </>
    ),
  },
  developer: {
    title: 'Developer REST API Integration',
    content: (
      <>
        <p>Technical architecture of the MediSense platform:</p>
        <ul style={{ paddingLeft: '20px', marginTop: '10px' }}>
          <li><strong>Backend:</strong> Java 17, Spring Boot 3.3.4, Spring JDBC with JdbcTemplate.</li>
          <li><strong>Database:</strong> MySQL 8+ with automated Flyway database schema migrations.</li>
          <li><strong>Base Path:</strong> <code>/api/v1</code> (Assessments, Hospitals, Health).</li>
          <li><strong>External Providers:</strong> Google Places API for real-time healthcare facility discovery.</li>
        </ul>
      </>
    ),
  },
};

export default function Footer() {
  const [activeModal, setActiveModal] = useState(null);

  const closeModal = () => setActiveModal(null);

  return (
    <footer className="footer">
      <div className="footer__inner">
        <div className="footer__grid">
          {/* Brand & Purpose */}
          <div className="footer__brand-section">
            <div className="footer__brand">
              <div className="footer__brand-icon">
                <svg fill="none" viewBox="0 0 24 24" stroke="currentColor" strokeWidth="2.2">
                  <path strokeLinecap="round" strokeLinejoin="round" d="M12 4.5v15m7.5-7.5h-15" />
                </svg>
              </div>
              <span className="footer__brand-name">MediSense</span>
            </div>
            <p className="footer__description">
              MediSense is an educational health-information tool, not a medical diagnosis system. Always consult a qualified healthcare provider for clinical decisions. In an emergency, contact your local emergency response service directly.
            </p>
            <div className="footer__badge">
              <span className="footer__badge-dot"></span>
              Full-Stack: Spring Boot REST · MySQL · Google Places API
            </div>
          </div>

          {/* Navigation Links */}
          <div>
            <h4 className="footer__heading">Navigation</h4>
            <ul className="footer__links">
              <li><Link to="/" className="footer__link">Home</Link></li>
              <li><Link to="/assessment" className="footer__link">Assessment</Link></li>
              <li><Link to="/hospitals" className="footer__link">Hospitals</Link></li>
              <li><Link to="/about" className="footer__link">About MediSense</Link></li>
            </ul>
          </div>

          {/* Information Links */}
          <div>
            <h4 className="footer__heading">Information &amp; Policies</h4>
            <ul className="footer__links">
              <li>
                <button
                  type="button"
                  id="footer-btn-privacy"
                  className="footer__link"
                  onClick={() => setActiveModal('privacy')}
                >
                  Privacy Policy
                </button>
              </li>
              <li>
                <button
                  type="button"
                  id="footer-btn-terms"
                  className="footer__link"
                  onClick={() => setActiveModal('terms')}
                >
                  Terms of Use
                </button>
              </li>
              <li>
                <button
                  type="button"
                  id="footer-btn-advisory"
                  className="footer__link"
                  onClick={() => setActiveModal('advisory')}
                >
                  Clinical Advisory
                </button>
              </li>
              <li>
                <button
                  type="button"
                  id="footer-btn-developer"
                  className="footer__link"
                  onClick={() => setActiveModal('developer')}
                >
                  Developer API
                </button>
              </li>
            </ul>
          </div>
        </div>

        <div className="footer__bottom">
          <span>© 2026 MediSense Health Technologies. All rights reserved.</span>
          <span className="footer__bottom-tagline">Designed for calm, patient-first care.</span>
        </div>
      </div>

      {/* Modal Dialog */}
      {activeModal && policyModals[activeModal] && (
        <div
          role="dialog"
          aria-modal="true"
          style={{
            position: 'fixed',
            inset: 0,
            backgroundColor: 'rgba(0, 0, 0, 0.5)',
            display: 'flex',
            alignItems: 'center',
            justifyContent: 'center',
            zIndex: 1000,
            padding: '20px',
          }}
          onClick={closeModal}
        >
          <div
            style={{
              background: '#FFFFFF',
              borderRadius: '12px',
              padding: '28px',
              maxWidth: '560px',
              width: '100%',
              boxShadow: '0 20px 25px -5px rgba(0, 0, 0, 0.1), 0 10px 10px -5px rgba(0, 0, 0, 0.04)',
              color: '#1A202C',
            }}
            onClick={(e) => e.stopPropagation()}
          >
            <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: '16px' }}>
              <h3 style={{ margin: 0, fontSize: '1.25rem', color: '#234E52' }}>
                {policyModals[activeModal].title}
              </h3>
              <button
                type="button"
                onClick={closeModal}
                style={{
                  background: 'none',
                  border: 'none',
                  fontSize: '22px',
                  cursor: 'pointer',
                  color: '#718096',
                  padding: '4px',
                }}
                aria-label="Close dialog"
              >
                ✕
              </button>
            </div>
            <div style={{ fontSize: '14px', lineHeight: '1.6', color: '#4A5568' }}>
              {policyModals[activeModal].content}
            </div>
            <div style={{ marginTop: '24px', textAlign: 'right' }}>
              <button
                type="button"
                className="btn-primary btn-primary--sm"
                onClick={closeModal}
              >
                Close
              </button>
            </div>
          </div>
        </div>
      )}
    </footer>
  );
}
