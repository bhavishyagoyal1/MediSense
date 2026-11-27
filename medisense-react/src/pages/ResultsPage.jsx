import { Link, useNavigate, useSearchParams } from 'react-router-dom';
import { useEffect, useState } from 'react';
import { useAppState } from '../context/AppContext';
import MediSenseAPI from '../services/api';

function getUrgencyBadgeClass(urgency) {
  if (!urgency) return 'badge badge--low';
  if (urgency.includes('EMERGENCY') || urgency.includes('HIGH')) return 'badge badge--red';
  if (urgency.includes('MODERATE')) return 'badge badge--amber';
  return 'badge badge--low';
}

function escapeHtml(str) {
  if (!str) return '';
  return String(str)
    .replace(/&/g, '&amp;')
    .replace(/</g, '&lt;')
    .replace(/>/g, '&gt;')
    .replace(/"/g, '&quot;')
    .replace(/'/g, '&#039;');
}

export default function ResultsPage() {
  const { state, setAssessmentResult } = useAppState();
  const navigate = useNavigate();
  const [searchParams] = useSearchParams();
  const [isLoading, setIsLoading] = useState(false);
  const [fetchError, setFetchError] = useState(null);

  const queryRef = searchParams.get('ref');

  useEffect(() => {
    // If state already has assessment result, nothing to fetch
    if (state.assessmentResult) return;

    // Check if query param ?ref=... is provided, or check sessionStorage
    const refToFetch = queryRef || sessionStorage.getItem('medisense_last_reference_id');

    if (refToFetch) {
      setIsLoading(true);
      setFetchError(null);
      MediSenseAPI.getAssessmentByReference(refToFetch)
        .then((res) => {
          if (res && res.data) {
            setAssessmentResult(res.data);
          } else {
            navigate('/assessment');
          }
        })
        .catch((err) => {
          setFetchError(err.message || 'Could not retrieve requested assessment.');
        })
        .finally(() => {
          setIsLoading(false);
        });
    } else {
      // No assessment in memory or session, redirect to assessment
      navigate('/assessment');
    }
  }, [state.assessmentResult, queryRef, navigate, setAssessmentResult]);

  if (isLoading) {
    return (
      <div className="app-fade-in" style={{ textAlign: 'center', padding: '4rem 1rem' }}>
        <div className="loading__icon loading-pulse" style={{ margin: '0 auto 1.5rem' }}>
          <svg fill="none" viewBox="0 0 24 24" stroke="currentColor" strokeWidth="2">
            <path strokeLinecap="round" strokeLinejoin="round" d="M12 4.5v15m7.5-7.5h-15" />
          </svg>
        </div>
        <h2>Loading persistent assessment...</h2>
      </div>
    );
  }

  if (fetchError) {
    return (
      <div className="app-fade-in" style={{ textAlign: 'center', padding: '4rem 1rem' }}>
        <h2 style={{ color: '#B03A2E' }}>Unable to Load Assessment</h2>
        <p style={{ margin: '1rem 0' }}>{fetchError}</p>
        <Link to="/assessment" className="btn-primary">Start New Assessment</Link>
      </div>
    );
  }

  if (!state.assessmentResult) return null;

  const res = state.assessmentResult;
  const triage = res.triage || {};
  const isEmergency = triage.emergency || res.assessmentStatus === 'EMERGENCY_OVERRIDE';
  const urgencyLabel = triage.levelLabel || triage.level || 'REVIEW_REQUIRED';
  const urgencyTitle = triage.title || 'Clinical Review';
  const urgencyDescription = triage.explanation || 'Please review your symptoms with a healthcare professional.';

  const symptomsList = res.symptoms && res.symptoms.length > 0
    ? res.symptoms
    : state.selectedSymptoms || [];

  const symptomSummary = res.symptomSummary || (symptomsList.length > 0 ? symptomsList.join(', ') : 'Reported symptoms');
  const onset = res.onsetDuration || state.onsetDuration || '1–3 days';

  const evaluatedDate = res.createdAt
    ? new Date(res.createdAt).toLocaleDateString(undefined, {
        year: 'numeric',
        month: 'short',
        day: 'numeric',
        hour: '2-digit',
        minute: '2-digit',
      })
    : 'Just now';

  // Extract patient context
  const patientContext = res.patientContext || {};
  const patientDisplayName = patientContext.isAnonymous
    ? 'Anonymous Patient'
    : patientContext.displayName || res.patientName || 'Patient';

  // Extract structured guidance items
  const guidanceItems = res.guidance && res.guidance.length > 0
    ? res.guidance
    : (res.whatYouCanDo || []).map(text => ({
        recommendation: text,
        purpose: 'Support bodily recuperation.',
        supportingSources: res.sources || [],
        warningOrLimitation: 'Seek clinical evaluation if symptoms worsen.',
        verificationStatus: 'CURATED_LOCAL',
      }));

  const redFlags = res.redFlags && res.redFlags.length > 0
    ? res.redFlags
    : (res.whenToSeekCare || []);

  const sources = res.sources || [];
  const possibleConditions = res.possibleConditions || [];
  const isAiActive = res.assessmentStatus === 'COMPLETED' && res.modelName && res.modelName !== 'Local Triage Engine';

  // Printable Summary Report (XSS Safe)
  const handleDownload = () => {
    const printWindow = window.open('', '_blank');
    if (!printWindow) {
      alert('Pop-up blocked. Please allow pop-ups to view the printable summary.');
      return;
    }

    const safeRef = escapeHtml(res.referenceId);
    const safeDate = escapeHtml(evaluatedDate);
    const safeModel = escapeHtml(res.modelName || 'Medical Knowledge Base');
    const safeStatus = escapeHtml(res.assessmentStatus || 'COMPLETED');
    const safeUrgency = escapeHtml(urgencyLabel);
    const safeSymptoms = escapeHtml(symptomsList.join(', '));
    const safeOnset = escapeHtml(onset);
    const safeSeverity = escapeHtml(res.severity || 'Moderate');
    const safeNarrative = escapeHtml(res.reportedText);
    const safePatientName = escapeHtml(patientDisplayName);
    const safeAge = escapeHtml(patientContext.age ? `${patientContext.age} ${patientContext.ageUnit || 'YEARS'}` : 'Not specified');
    const safeSex = escapeHtml(patientContext.biologicalSex || 'Not specified');
    const safeConditions = escapeHtml(patientContext.medicalConditions || 'None reported');
    const safeMeds = escapeHtml(patientContext.currentMedications || 'None');
    const safeAllergies = escapeHtml(patientContext.allergies || 'None known');

    const htmlContent = `<!DOCTYPE html>
<html>
<head>
  <meta charset="utf-8" />
  <title>MediSense Clinical Assessment - ${safeRef}</title>
  <style>
    body { font-family: -apple-system, BlinkMacSystemFont, 'Segoe UI', Roboto, Helvetica, Arial, sans-serif; line-height: 1.6; color: #1a202c; padding: 40px; max-width: 800px; margin: auto; }
    .header { border-bottom: 2px solid #2d3748; padding-bottom: 20px; margin-bottom: 24px; display: flex; justify-content: space-between; align-items: flex-start; }
    .title { font-size: 24px; font-weight: 700; color: #234e52; margin: 0; }
    .meta { font-size: 13px; color: #718096; margin-top: 4px; }
    .badge { display: inline-block; padding: 4px 12px; border-radius: 9999px; font-weight: 700; font-size: 12px; text-transform: uppercase; }
    .badge-red { background: #fed7d7; color: #9b2c2c; }
    .badge-amber { background: #feebc8; color: #7b341e; }
    .badge-green { background: #c6f6d5; color: #22543d; }
    .section { margin-bottom: 24px; }
    .section-title { font-size: 16px; font-weight: 700; border-bottom: 1px solid #e2e8f0; padding-bottom: 6px; margin-bottom: 12px; color: #2d3748; }
    ul { margin: 0; padding-left: 20px; }
    li { margin-bottom: 8px; }
    .disclaimer { font-size: 11px; color: #718096; border-top: 1px solid #e2e8f0; padding-top: 16px; margin-top: 40px; }
    .table-box { width: 100%; border-collapse: collapse; margin-bottom: 12px; font-size: 13px; }
    .table-box td { padding: 6px 10px; border: 1px solid #e2e8f0; }
    .table-box td.label { font-weight: 700; width: 180px; background: #f7fafc; color: #4a5568; }
    @media print {
      body { padding: 0; }
      .no-print { display: none; }
    }
  </style>
</head>
<body>
  <div class="header">
    <div>
      <h1 class="title">MediSense Clinical Intake Summary</h1>
      <div class="meta">Reference ID: <strong>${safeRef}</strong> · Evaluated: ${safeDate}</div>
      <div class="meta">AI Engine: <strong>MediSense AI</strong> · Status: <strong>${safeStatus}</strong></div>
    </div>
    <div>
      <span class="badge ${urgencyLabel.includes('HIGH') || urgencyLabel.includes('EMERGENCY') ? 'badge-red' : urgencyLabel.includes('MODERATE') ? 'badge-amber' : 'badge-green'}">
        Triage: ${safeUrgency}
      </span>
    </div>
  </div>

  <div class="section">
    <div class="section-title">Patient Profile &amp; Demographics</div>
    <table class="table-box">
      <tr><td class="label">Patient Name</td><td>${safePatientName}</td></tr>
      <tr><td class="label">Age &amp; Sex</td><td>${safeAge}, ${safeSex}</td></tr>
      <tr><td class="label">Medical Conditions</td><td>${safeConditions}</td></tr>
      <tr><td class="label">Medications</td><td>${safeMeds}</td></tr>
      <tr><td class="label">Allergies</td><td>${safeAllergies}</td></tr>
    </table>
  </div>

  <div class="section">
    <div class="section-title">Reported Symptoms &amp; Clinical Context</div>
    <p><strong>Reported Symptoms:</strong> ${safeSymptoms}</p>
    <p><strong>Onset &amp; Duration:</strong> ${safeOnset} · <strong>Severity:</strong> ${safeSeverity}</p>
    ${safeNarrative ? `<p><strong>Narrative:</strong> <em>"${safeNarrative}"</em></p>` : ''}
  </div>

  <div class="section">
    <div class="section-title">Triage Assessment</div>
    <p><strong>${escapeHtml(urgencyTitle)}</strong></p>
    <p>${escapeHtml(urgencyDescription)}</p>
  </div>

  ${possibleConditions.length > 0 ? `
  <div class="section">
    <div class="section-title">Possible Clinical Correlations (Not Confirmed Diagnoses)</div>
    <ul>
      ${possibleConditions.map(c => `
        <li>
          <strong>${escapeHtml(c.name)}</strong> [${escapeHtml(c.probabilityCategory || 'POSSIBLE')}]
          <br/><span style="font-size: 13px; color: #4a5568;">${escapeHtml(c.rationale || '')}</span>
        </li>
      `).join('')}
    </ul>
  </div>
  ` : ''}

  <div class="section">
    <div class="section-title">Source-Grounded Care Guidance</div>
    <ul>
      ${guidanceItems.map(g => `
        <li>
          <strong>${escapeHtml(g.recommendation)}</strong>
          ${g.purpose ? `<br/><span style="font-size: 12px; color: #4a5568;"><em>Purpose:</em> ${escapeHtml(g.purpose)}</span>` : ''}
          ${g.supportingSources && g.supportingSources.length > 0 ? `<br/><span style="font-size: 11px; color: #2b6cb0;">Sources: ${escapeHtml(g.supportingSources.map(s => s.title).join(', '))}</span>` : ''}
        </li>
      `).join('')}
    </ul>
  </div>

  <div class="section">
    <div class="section-title">Clinical Escalation &amp; Emergency Red Flags</div>
    <ul>
      ${redFlags.map(item => `<li>${escapeHtml(item)}</li>`).join('')}
    </ul>
  </div>

  ${sources.length > 0 ? `
  <div class="section">
    <div class="section-title">Medical Knowledge Provenance</div>
    <ul>
      ${sources.map(s => `<li><strong>${escapeHtml(s.title)}</strong> — ${escapeHtml(s.publisher || 'Medical Authority')} (${escapeHtml(s.url)})</li>`).join('')}
    </ul>
  </div>
  ` : ''}

  <div class="disclaimer">
    <strong>Medical Notice:</strong> This summary is an educational guidance document prepared by MediSense and does not constitute a formal medical diagnosis, clinical examination, or prescription. Always consult a qualified physician for clinical care. In an emergency, dial 112 or 911 immediately.
  </div>

  <div class="no-print" style="margin-top: 24px; text-align: center;">
    <button onclick="window.print()" style="padding: 10px 24px; background: #234e52; color: #fff; border: none; border-radius: 6px; cursor: pointer; font-size: 14px; font-weight: 600;">
      Print / Save as PDF
    </button>
  </div>
</body>
</html>`;

    printWindow.document.open();
    printWindow.document.write(htmlContent);
    printWindow.document.close();
  };

  return (
    <div className="app-fade-in">
      {/* Educational Notice Banner */}
      <div style={{
        background: '#FFFBEB',
        border: '1px solid #FDE68A',
        borderRadius: '8px',
        padding: '0.625rem 1rem',
        marginBottom: '1rem',
        display: 'flex',
        alignItems: 'center',
        gap: '0.5rem',
        fontSize: '0.8125rem',
        color: '#92400E',
      }}>
        <svg fill="none" viewBox="0 0 24 24" stroke="currentColor" strokeWidth="2" style={{ width: '1.125rem', height: '1.125rem', flexShrink: 0 }}>
          <path strokeLinecap="round" strokeLinejoin="round" d="M11.25 11.25l.041-.02a.75.75 0 011.063.852l-.708 2.836a.75.75 0 001.063.853l.041-.021M21 12a9 9 0 11-18 0 9 9 0 0118 0zm-9-3.75h.008v.008H12V8.25z" />
        </svg>
        <span>
          <strong>Educational Health Guidance:</strong> MediSense is not a certified diagnostic device. Information provided is for triage support and must be evaluated by a healthcare professional.
        </span>
      </div>

      {/* Header Breadcrumb */}
      <div className="results-header">
        <div className="results-header__bar">
          <div className="results-header__left">
            <Link to="/assessment" className="results-header__back" id="back-to-assessment-link">
              <svg fill="none" viewBox="0 0 24 24" stroke="currentColor" strokeWidth="2.2">
                <path strokeLinecap="round" strokeLinejoin="round" d="M10.5 19.5L3 12m0 0l7.5-7.5M3 12h18" />
              </svg>
              Back to Assessment
            </Link>
            <span className="results-header__separator">|</span>
            <span className="assessment-header__badge">Reference: {res.referenceId}</span>
            <span>Evaluated {evaluatedDate}</span>
          </div>
          <div className="results-header__right">
            Status: <span style={{ fontFamily: 'monospace', color: 'var(--color-primary)' }}>MySQL Persisted</span>
          </div>
        </div>
      </div>

      <div className="results-content">
        {/* Emergency Alert Banner if Emergency */}
        {isEmergency && (
          <div style={{
            background: '#FFF5F5',
            border: '2px solid #E53E3E',
            borderRadius: '12px',
            padding: '1.25rem 1.5rem',
            marginBottom: '2rem',
            display: 'flex',
            alignItems: 'flex-start',
            gap: '1rem',
          }} role="alert">
            <div style={{
              background: '#E53E3E',
              color: '#fff',
              borderRadius: '50%',
              width: '2.5rem',
              height: '2.5rem',
              display: 'flex',
              alignItems: 'center',
              justifyContent: 'center',
              flexShrink: 0,
            }}>
              <svg fill="none" viewBox="0 0 24 24" stroke="currentColor" strokeWidth="2.5" style={{ width: '1.5rem', height: '1.5rem' }}>
                <path strokeLinecap="round" strokeLinejoin="round" d="M12 9v3.75m0-10.036A11.959 11.959 0 013.598 6 11.99 11.99 0 003 9.75c0 5.592 3.824 10.29 9 11.622 5.176-1.332 9-6.03 9-11.622 0-1.31-.21-2.57-.598-3.75h-.152c-3.196 0-6.1-1.25-8.25-3.286zm0 13.036h.008v.008H12v-.008z" />
              </svg>
            </div>
            <div>
              <h2 style={{ color: '#9B2C2C', fontSize: '1.25rem', fontWeight: 700, margin: '0 0 0.25rem' }}>
                Immediate Emergency Medical Attention Required
              </h2>
              <p style={{ color: '#742A2A', margin: '0 0 0.5rem', lineHeight: 1.5 }}>
                Your reported symptoms include critical physiological warning signs ({symptomsList.join(', ')}).
                Please call emergency services (112 or 911) or proceed to the nearest emergency department right away.
              </p>
              <div style={{ display: 'flex', gap: '0.75rem', alignItems: 'center' }}>
                <span className="badge badge--red" style={{ fontSize: '0.85rem' }}>EMERGENCY OVERRIDE ACTIVE</span>
                <span style={{ fontSize: '0.85rem', color: '#742A2A', fontWeight: 600 }}>Do not wait or drive yourself.</span>
              </div>
            </div>
          </div>
        )}

        {/* Patient Profile Snapshot Card */}
        <div style={{
          background: '#FAF8F5',
          border: '1px solid var(--color-border-input)',
          borderRadius: '12px',
          padding: '1.25rem 1.5rem',
          marginBottom: '1.75rem',
        }}>
          <div style={{ display: 'flex', alignItems: 'center', justifyContent: 'space-between', marginBottom: '0.75rem' }}>
            <span style={{ fontSize: '0.75rem', fontWeight: 700, textTransform: 'uppercase', letterSpacing: '0.08em', color: 'var(--color-primary)' }}>
              Patient Intake Snapshot
            </span>
            <span style={{ fontSize: '0.75rem', color: 'var(--color-text-dim)' }}>
              Reference ID: {res.referenceId}
            </span>
          </div>

          <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(200px, 1fr))', gap: '1rem' }}>
            <div>
              <div style={{ fontSize: '0.75rem', color: 'var(--color-text-dim)', fontWeight: 600 }}>Patient</div>
              <div style={{ fontWeight: 700, color: 'var(--color-text)', fontSize: '1rem' }}>
                {patientDisplayName}
              </div>
            </div>

            <div>
              <div style={{ fontSize: '0.75rem', color: 'var(--color-text-dim)', fontWeight: 600 }}>Age &amp; Sex</div>
              <div style={{ fontWeight: 600, color: 'var(--color-text)' }}>
                {patientContext.age ? `${patientContext.age} ${patientContext.ageUnit || 'Years'}` : 'Unspecified'}, {patientContext.biologicalSex || 'Unspecified'}
                {patientContext.biologicalSex === 'Female' && patientContext.pregnancyStatus && patientContext.pregnancyStatus !== 'NOT_PREGNANT' && ` (${patientContext.pregnancyStatus.replace(/_/g, ' ')})`}
              </div>
            </div>

            <div>
              <div style={{ fontSize: '0.75rem', color: 'var(--color-text-dim)', fontWeight: 600 }}>Medical Background</div>
              <div style={{ fontSize: '0.875rem', color: 'var(--color-text)' }}>
                {patientContext.medicalConditions || 'No conditions reported'}
              </div>
            </div>

            <div>
              <div style={{ fontSize: '0.75rem', color: 'var(--color-text-dim)', fontWeight: 600 }}>Meds &amp; Allergies</div>
              <div style={{ fontSize: '0.875rem', color: 'var(--color-text)' }}>
                Meds: {patientContext.currentMedications || 'None'} · Allergies: {patientContext.allergies || 'None reported'}
              </div>
            </div>

            {(patientContext.temperatureCelsius || patientContext.heartRateBpm || patientContext.bloodPressure) && (
              <div>
                <div style={{ fontSize: '0.75rem', color: 'var(--color-text-dim)', fontWeight: 600 }}>Vital Signs</div>
                <div style={{ fontSize: '0.875rem', color: 'var(--color-text)' }}>
                  {patientContext.temperatureCelsius ? `${patientContext.temperatureCelsius}°C ` : ''}
                  {patientContext.heartRateBpm ? `· ${patientContext.heartRateBpm} bpm ` : ''}
                  {patientContext.bloodPressure ? `· ${patientContext.bloodPressure}` : ''}
                </div>
              </div>
            )}
          </div>
        </div>

        {/* Assessment Overview Title */}
        <div>
          <h1 className="results__title">Clinical Evaluation &amp; Evidence Grounding</h1>
          <p className="results__subtitle">
            {symptomSummary} · Intake duration: {onset}. Evaluated using grounded medical knowledge and physiological safety triage.
          </p>
        </div>

        {/* Result Cards */}
        <div className="results-cards">
          {/* Left: AI Assessment / Medical Correlation */}
          <div className="result-card">
            <div>
              <div className="result-card__header">
                <span className="result-card__label">Clinical Evaluation Engine</span>
                <span className={isAiActive ? "badge badge--green" : "badge badge--amber"}>
                  {isAiActive ? "AI-Powered" : "Knowledge Base Active"}
                </span>
              </div>

              {isAiActive && possibleConditions.length > 0 ? (
                <div>
                  <div style={{ marginBottom: '1rem' }}>
                    <h2 className="result-card__condition" style={{ fontSize: '1.35rem' }}>
                      {possibleConditions[0].name}
                    </h2>
                    <p className="result-card__desc" style={{ marginTop: '0.25rem' }}>
                      {possibleConditions[0].rationale || 'Pattern correlation based on authoritative clinical sources.'}
                    </p>
                  </div>

                  <div style={{ background: '#F0FFF4', border: '1px solid #C6F6D5', borderRadius: '8px', padding: '0.75rem 1rem', marginBottom: '1rem' }}>
                    <div style={{ display: 'flex', alignItems: 'center', gap: '0.5rem', color: '#22543D', fontWeight: 600, fontSize: '0.85rem' }}>
                      <svg fill="none" viewBox="0 0 24 24" stroke="currentColor" strokeWidth="2.5" style={{ width: '1rem', height: '1rem' }}>
                        <path strokeLinecap="round" strokeLinejoin="round" d="M9 12.75L11.25 15 15 9.75M21 12a9 9 0 11-18 0 9 9 0 0118 0z" />
                      </svg>
                      <span>Possibility Category: {possibleConditions[0].probabilityCategory || 'POSSIBLE'}</span>
                    </div>
                    <p style={{ margin: '0.35rem 0 0', fontSize: '0.8rem', color: '#2F855A' }}>
                      This represents a pattern correlation with clinical symptoms—<strong>never a confirmed diagnosis</strong>.
                    </p>
                  </div>

                  {possibleConditions.length > 1 && (
                    <div style={{ fontSize: '0.85rem', color: '#4A5568', marginTop: '0.5rem' }}>
                      <strong>Other possibilities considered:</strong> {possibleConditions.slice(1).map(c => c.name).join(', ')}
                    </div>
                  )}
                </div>
              ) : (
                <div style={{ marginTop: '0.5rem' }}>
                  <h2 className="result-card__condition" style={{ fontSize: '1.25rem', color: '#2D3748' }}>
                    {isEmergency ? 'Critical Emergency Guidance Active' : 'Curated Medical Knowledge Active'}
                  </h2>
                  <p className="result-card__desc" style={{ marginTop: '0.5rem', lineHeight: '1.5' }}>
                    {res.limitations || 'Guidance is source-grounded in verified public health materials from MedlinePlus, NHS, and WHO.'}
                  </p>
                  <div className="urgency-engine" style={{ marginTop: '1rem', background: '#F7FAFC' }}>
                    <div className="urgency-engine__header">
                      <svg fill="none" viewBox="0 0 24 24" stroke="currentColor" strokeWidth="2">
                        <path strokeLinecap="round" strokeLinejoin="round" d="M9 12.75L11.25 15 15 9.75M21 12a9 9 0 11-18 0 9 9 0 0118 0z" />
                      </svg>
                      <span>{isAiActive ? 'Grounded in Clinical Sources' : 'Independent Physiological Safety Engine'}</span>
                    </div>
                    <p>
                      MediSense does not fabricate synthetic confidence percentages. All recommendations correspond directly to traceable public health evidence.
                    </p>
                  </div>
                </div>
              )}
            </div>

            <div className="result-images">
              <div className="result-image-wrapper">
                <img src="/hydration.jpg" alt="Restorative hydration" />
                <span>Restorative hydration</span>
              </div>
              <div className="result-image-wrapper">
                <img src="/recovery.jpg" alt="Quiet recovery spaces" />
                <span>Quiet recovery</span>
              </div>
            </div>
          </div>

          {/* Right: Clinical Triage Urgency */}
          <div className="result-card">
            <div>
              <div className="result-card__header">
                <span className="result-card__label">Clinical Triage Urgency</span>
                <span className={getUrgencyBadgeClass(urgencyLabel)}>{urgencyLabel}</span>
              </div>

              <div>
                <h3 className="urgency__title">{urgencyTitle}</h3>
                <p className="urgency__desc">{urgencyDescription}</p>
              </div>

              <div className="urgency-engine">
                <div className="urgency-engine__header">
                  <svg fill="none" viewBox="0 0 24 24" stroke="currentColor" strokeWidth="2">
                    <path strokeLinecap="round" strokeLinejoin="round" d="M9 12.75L11.25 15 15 9.75M21 12a9 9 0 11-18 0 9 9 0 0118 0z" />
                  </svg>
                  <span>Independent Physiological Safety Engine</span>
                </div>
                <p>
                  Triage urgency is calculated from recognized physiological warning signs and reported severity—completely decoupled from generative model output.
                </p>
              </div>
            </div>

            <div className="find-care-cta">
              <div className="find-care-cta__text">
                <span>Need medical care?</span>
                Find accredited healthcare facilities and emergency centers nearby.
              </div>
              <Link to="/hospitals" className="find-care-cta__btn" id="find-nearby-care-cta">
                Find nearby care →
              </Link>
            </div>
          </div>
        </div>

        {/* Supportive Care Guidance Section */}
        <section>
          <div>
            <span className="supportive-steps__label">Source-Grounded Guidance</span>
            <h3 className="supportive-steps__title">Care Recommendations &amp; Escalation Triggers</h3>
            <p className="supportive-steps__desc">
              Clinical actions grounded in authoritative medical reference materials (MedlinePlus, NHS, WHO).
            </p>
          </div>

          <div className="supportive-steps__grid">
            {/* What you can do (Structured with sources, verification status & purpose) */}
            <div className="guidance-card">
              <div className="guidance-card__header">
                <div className="guidance-card__icon guidance-card__icon--green">
                  <svg fill="none" viewBox="0 0 24 24" stroke="currentColor" strokeWidth="2">
                    <path strokeLinecap="round" strokeLinejoin="round" d="M12 6v12m-3-2.818l.879.659c1.171.879 3.07.879 4.242 0 1.172-.879 1.172-2.303 0-3.182C13.536 12.219 12.768 12 12 12c-.725 0-1.45-.22-2.003-.659-1.106-.879-1.106-2.303 0-3.182s2.9-.879 4.006 0l.415.33M21 12a9 9 0 11-18 0 9 9 0 0118 0z" />
                  </svg>
                </div>
                <div>
                  <h4 className="guidance-card__title">Recommended Supportive Actions</h4>
                  <span className="guidance-card__subtitle">Grounded in clinical self-care guidelines</span>
                </div>
              </div>

              <div style={{ display: 'flex', flexDirection: 'column', gap: '1rem', marginTop: '1rem' }}>
                {guidanceItems.map((item, i) => {
                  const vStatus = item.verificationStatus || 'CURATED_LOCAL';
                  const isLive = vStatus === 'LIVE_EXTERNAL' || vStatus === 'CORROBORATED';
                  const isCurated = vStatus === 'LOCAL_CURATED' || vStatus === 'CURATED_LOCAL';

                  return (
                    <div key={i} style={{
                      padding: '0.875rem 1rem',
                      background: '#F9FAFB',
                      border: '1px solid #E5E7EB',
                      borderRadius: '8px',
                    }}>
                      <div style={{ display: 'flex', alignItems: 'flex-start', gap: '0.625rem' }}>
                        <span style={{ color: 'var(--color-primary, #1e7e34)', fontWeight: 700, fontSize: '1rem' }}>✓</span>
                        <div style={{ flex: 1 }}>
                          <div style={{ display: 'flex', alignItems: 'center', justifyContent: 'space-between', flexWrap: 'wrap', gap: '0.5rem' }}>
                            <span style={{ fontWeight: 600, color: '#1F2937', fontSize: '0.95rem' }}>
                              {item.recommendation}
                            </span>
                            <span className={`evidence-badge ${isLive ? 'evidence-badge--live' : isCurated ? 'evidence-badge--curated' : 'evidence-badge--unverified'}`}>
                              {isLive ? '✓ MedlinePlus Live' : isCurated ? 'Curated Reference' : 'AI Corroboration Pending'}
                            </span>
                          </div>

                          {item.purpose && (
                            <div style={{ fontSize: '0.825rem', color: '#4B5563', marginTop: '0.25rem' }}>
                              <em>Purpose:</em> {item.purpose}
                            </div>
                          )}

                          {item.warningOrLimitation && (
                            <div style={{ fontSize: '0.8rem', color: '#92400E', background: '#FEF3C7', padding: '0.2rem 0.5rem', borderRadius: '4px', marginTop: '0.4rem', display: 'inline-block' }}>
                              ⚠ {item.warningOrLimitation}
                            </div>
                          )}

                          {item.supportingSources && item.supportingSources.length > 0 && (
                            <div style={{ marginTop: '0.4rem', display: 'flex', flexWrap: 'wrap', gap: '0.5rem' }}>
                              {item.supportingSources.map((s, si) => (
                                <a
                                  key={si}
                                  href={s.url}
                                  target="_blank"
                                  rel="noopener noreferrer"
                                  style={{
                                    fontSize: '0.75rem',
                                    color: '#1D4ED8',
                                    textDecoration: 'none',
                                    display: 'inline-flex',
                                    alignItems: 'center',
                                    gap: '0.25rem',
                                    background: '#EFF6FF',
                                    padding: '0.15rem 0.5rem',
                                    borderRadius: '4px',
                                    border: '1px solid #BFDBFE'
                                  }}
                                >
                                  <span>{s.title || s.publisher}</span>
                                  <svg fill="none" viewBox="0 0 24 24" stroke="currentColor" strokeWidth="2" style={{ width: '0.75rem', height: '0.75rem' }}>
                                    <path strokeLinecap="round" strokeLinejoin="round" d="M13.5 6H5.25A2.25 2.25 0 003 8.25v10.5A2.25 2.25 0 005.25 21h10.5A2.25 2.25 0 0018 18.75V10.5m-10.5 6L21 3m0 0h-5.25M21 3v5.25" />
                                  </svg>
                                </a>
                              ))}
                            </div>
                          )}
                        </div>
                      </div>
                    </div>
                  );
                })}
              </div>
            </div>

            {/* When to seek care (Emergency Red Flags) */}
            <div className="guidance-card">
              <div className="guidance-card__header">
                <div className="guidance-card__icon guidance-card__icon--red">
                  <svg fill="none" viewBox="0 0 24 24" stroke="currentColor" strokeWidth="2">
                    <path strokeLinecap="round" strokeLinejoin="round" d="M12 9v3.75m0-10.036A11.959 11.959 0 013.598 6 11.99 11.99 0 003 9.75c0 5.592 3.824 10.29 9 11.622 5.176-1.332 9-6.03 9-11.622 0-1.31-.21-2.57-.598-3.75h-.152c-3.196 0-6.1-1.25-8.25-3.286zm0 13.036h.008v.008H12v-.008z" />
                  </svg>
                </div>
                <div>
                  <h4 className="guidance-card__title">Clinical Escalation Triggers</h4>
                  <span className="guidance-card__subtitle">Recognized red flags requiring medical care</span>
                </div>
              </div>

              <ul className="guidance-list" style={{ marginTop: '1rem' }}>
                {redFlags.map((item, i) => (
                  <li key={i} className="guidance-list__item guidance-list__item--red">
                    <svg fill="none" viewBox="0 0 24 24" stroke="currentColor" strokeWidth="2.2">
                      <path strokeLinecap="round" strokeLinejoin="round" d="M13.5 4.5L21 12m0 0l-7.5 7.5M21 12H3" />
                    </svg>
                    <span>{item}</span>
                  </li>
                ))}
              </ul>
            </div>
          </div>
        </section>

        {/* Medical Knowledge Provenance & Evidence Sources Section */}
        {sources.length > 0 && (
          <section style={{
            marginTop: '2.5rem',
            background: '#F8FAFC',
            border: '1px solid #E2E8F0',
            borderRadius: '12px',
            padding: '1.5rem',
          }}>
            <div style={{ display: 'flex', alignItems: 'center', gap: '0.625rem', marginBottom: '0.75rem' }}>
              <div style={{
                background: 'var(--color-primary, #1e7e34)',
                color: '#fff',
                borderRadius: '6px',
                padding: '0.25rem 0.5rem',
                fontSize: '0.75rem',
                fontWeight: 700,
                letterSpacing: '0.05em',
                textTransform: 'uppercase',
              }}>
                Evidence Provenance
              </div>
              <h3 style={{ margin: 0, fontSize: '1.15rem', color: '#1E293B', fontWeight: 700 }}>
                Authoritative Medical Sources Cited
              </h3>
            </div>
            <p style={{ fontSize: '0.875rem', color: '#64748B', margin: '0 0 1rem' }}>
              Recommendations are grounded in peer-reviewed public health guidelines from recognized clinical authorities.
            </p>

            <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(280px, 1fr))', gap: '1rem' }}>
              {sources.map((s, idx) => {
                const isLiveSource = s.sourceType === 'LIVE_EXTERNAL';
                return (
                  <div key={idx} style={{
                    background: '#FFFFFF',
                    border: '1px solid #CBD5E1',
                    borderRadius: '8px',
                    padding: '1rem',
                    display: 'flex',
                    flexDirection: 'column',
                    justifyContent: 'space-between',
                  }}>
                    <div>
                      <div style={{ display: 'flex', alignItems: 'center', justifyContent: 'space-between', marginBottom: '0.25rem' }}>
                        <span style={{ fontSize: '0.75rem', color: '#0369A1', fontWeight: 600, textTransform: 'uppercase' }}>
                          {s.publisher || 'Verified Health Authority'}
                        </span>
                        <span className={`evidence-badge ${isLiveSource ? 'evidence-badge--live' : 'evidence-badge--curated'}`} style={{ fontSize: '0.6875rem' }}>
                          {isLiveSource ? 'Live MedlinePlus' : 'Curated Library'}
                        </span>
                      </div>
                      <div style={{ fontWeight: 700, color: '#0F172A', fontSize: '0.95rem', marginBottom: '0.4rem' }}>
                        {s.title}
                      </div>
                      {s.snippet && (
                        <p style={{ fontSize: '0.8125rem', color: '#475569', margin: '0 0 0.5rem', lineHeight: 1.4 }}>
                          {s.snippet.length > 160 ? `${s.snippet.substring(0, 160)}...` : s.snippet}
                        </p>
                      )}
                      {s.lastReviewedDate && (
                        <div style={{ fontSize: '0.75rem', color: '#64748B' }}>
                          Last clinical review: {s.lastReviewedDate}
                        </div>
                      )}
                    </div>
                    <div style={{ marginTop: '0.75rem' }}>
                      <a
                        href={s.url}
                        target="_blank"
                        rel="noopener noreferrer"
                        style={{
                          fontSize: '0.8rem',
                          color: 'var(--color-primary, #1e7e34)',
                          fontWeight: 600,
                          textDecoration: 'none',
                          display: 'inline-flex',
                          alignItems: 'center',
                          gap: '0.25rem',
                        }}
                      >
                        <span>Read official clinical guidance</span>
                        <svg fill="none" viewBox="0 0 24 24" stroke="currentColor" strokeWidth="2.2" style={{ width: '0.875rem', height: '0.875rem' }}>
                          <path strokeLinecap="round" strokeLinejoin="round" d="M13.5 6H5.25A2.25 2.25 0 003 8.25v10.5A2.25 2.25 0 005.25 21h10.5A2.25 2.25 0 0018 18.75V10.5m-10.5 6L21 3m0 0h-5.25M21 3v5.25" />
                        </svg>
                      </a>
                    </div>
                  </div>
                );
              })}
            </div>
          </section>
        )}

        {/* Bottom CTA Banner */}
        <section className="results-cta-banner">
          <div className="results-cta-banner__content">
            <span className="results-cta-banner__label">Recommended Next Step</span>
            <h3 className="results-cta-banner__title">Connect with a real healthcare provider</h3>
            <p className="results-cta-banner__desc">
              Locate verified clinics, primary care doctors, and hospitals near you using live Google Places discovery.
            </p>
          </div>

          <div className="results-cta-banner__actions">
            <button id="download-summary-btn" className="btn-secondary" onClick={handleDownload}>
              <svg fill="none" viewBox="0 0 24 24" stroke="currentColor" strokeWidth="2">
                <path strokeLinecap="round" strokeLinejoin="round" d="M3 16.5v2.25A2.25 2.25 0 005.25 21h13.5A2.25 2.25 0 0021 18.75V16.5M16.5 12L12 16.5m0 0L7.5 12m4.5 4.5V3" />
              </svg>
              Download summary (PDF)
            </button>
            <Link to="/hospitals" className="btn-primary btn-primary--sm">
              Find nearby care facilities
              <svg fill="none" viewBox="0 0 24 24" stroke="currentColor" strokeWidth="2.2">
                <path strokeLinecap="round" strokeLinejoin="round" d="M13.5 4.5L21 12m0 0l-7.5 7.5M21 12H3" />
              </svg>
            </Link>
          </div>
        </section>

        {/* Retake */}
        <div className="retake">
          <Link to="/assessment" className="retake__link">
            Need to report different, worsening, or newly developed symptoms? Retake assessment
          </Link>
        </div>
      </div>
    </div>
  );
}
