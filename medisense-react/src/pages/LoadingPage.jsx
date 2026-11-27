import { useEffect, useState, useRef } from 'react';
import { useNavigate, Link } from 'react-router-dom';
import { useAppState } from '../context/AppContext';
import MediSenseAPI from '../services/api';

export default function LoadingPage() {
  const navigate = useNavigate();
  const { state, setAssessmentResult } = useAppState();
  const [error, setError] = useState(null);
  const [isSubmitting, setIsSubmitting] = useState(true);
  const hasSubmittedRef = useRef(false);

  const performSubmission = async () => {
    // Prevent double submission
    if (hasSubmittedRef.current) return;
    hasSubmittedRef.current = true;

    setIsSubmitting(true);
    setError(null);

    // If user arrived here with completely empty state, redirect back
    const hasText = state.reportedText && state.reportedText.trim().length > 0;
    const hasChips = state.selectedSymptoms && state.selectedSymptoms.length > 0;
    if (!hasText && !hasChips) {
      navigate('/assessment');
      return;
    }

    try {
      const response = await MediSenseAPI.submitSymptomAssessment(state);

      if (response && response.success && response.data) {
        setAssessmentResult(response.data);
        navigate('/results');
      } else {
        throw new Error(response?.error?.message || 'Server did not return a valid assessment result.');
      }
    } catch (err) {
      setIsSubmitting(false);
      hasSubmittedRef.current = false;
      setError(err.message || 'An unexpected error occurred while communicating with the MediSense backend.');
    }
  };

  useEffect(() => {
    performSubmission();
  }, []); // eslint-disable-line react-hooks/exhaustive-deps

  if (error) {
    return (
      <div className="app-fade-in">
        <div className="loading" style={{ maxWidth: '580px', margin: '3rem auto' }}>
          <div
            className="loading__icon"
            style={{ backgroundColor: '#FADBD8', color: '#B03A2E' }}
          >
            <svg fill="none" viewBox="0 0 24 24" stroke="currentColor" strokeWidth="2">
              <path strokeLinecap="round" strokeLinejoin="round" d="M12 9v3.75m9-.75a9 9 0 11-18 0 9 9 0 0118 0zm-9 3.75h.008v.008H12v-.008z" />
            </svg>
          </div>

          <div>
            <h2 className="loading__title" style={{ color: '#922B21' }}>Assessment Request Failed</h2>
            <p className="loading__subtitle" style={{ color: '#4A5568' }}>
              {error}
            </p>
          </div>

          <div style={{ display: 'flex', gap: '1rem', justifyContent: 'center', marginTop: '1.5rem' }}>
            <button
              id="retry-assessment-btn"
              className="btn-primary"
              onClick={() => {
                hasSubmittedRef.current = false;
                performSubmission();
              }}
            >
              Try Again
            </button>
            <Link to="/assessment" className="btn-secondary">
              Back to Assessment Form
            </Link>
          </div>
        </div>
      </div>
    );
  }

  return (
    <div className="app-fade-in">
      <div className="loading">
        <div className="loading__icon loading-pulse">
          <svg fill="none" viewBox="0 0 24 24" stroke="currentColor" strokeWidth="2">
            <path strokeLinecap="round" strokeLinejoin="round" d="M12 4.5v15m7.5-7.5h-15" />
          </svg>
        </div>

        <div>
          <h2 className="loading__title">Clinical Evaluation in Progress</h2>
          <p className="loading__subtitle">
            Analyzing your reported symptoms against verified medical guidelines and physiological red-flag safety criteria...
          </p>
        </div>

        <div className="loading__steps">
          <div className="loading__step">
            <span className="loading__step-dot"></span>
            <span>Parsing reported symptoms &amp; clinical context</span>
          </div>
          <div className="loading__step">
            <span className="loading__step-dot"></span>
            <span>Retrieving authoritative medical knowledge (MedlinePlus / Curated)</span>
          </div>
          <div className="loading__step">
            <span className="loading__step-dot"></span>
            <span>Evaluating physiological warning signs &amp; urgency level</span>
          </div>
          <div className="loading__step">
            <span className="loading__step-dot"></span>
            <span>Persisting clinical record to MySQL database</span>
          </div>
        </div>

        <div className="loading__disclaimer">
          <svg fill="none" viewBox="0 0 24 24" stroke="currentColor" strokeWidth="2">
            <path strokeLinecap="round" strokeLinejoin="round" d="M12 9v3.75m9-.75a9 9 0 11-18 0 9 9 0 0118 0zm-9 3.75h.008v.008H12v-.008z" />
          </svg>
          <span>If you are experiencing severe chest pain, shortness of breath, or uncontrollable bleeding, please call emergency services immediately.</span>
        </div>
      </div>
    </div>
  );
}
