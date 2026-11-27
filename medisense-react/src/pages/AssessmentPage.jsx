import { useState, useEffect, useRef } from 'react';
import { useNavigate } from 'react-router-dom';
import { useAppState } from '../context/AppContext';

export default function AssessmentPage() {
  const navigate = useNavigate();
  const {
    state,
    updateState,
    toggleSymptom,
    toggleCondition,
    setSeverity,
    setCurrentStep,
    clearValidationError,
  } = useAppState();

  const [isListening, setIsListening] = useState(false);
  const [speechError, setSpeechError] = useState(null);
  const recognitionRef = useRef(null);

  // Common chronic condition options for quick selection
  const commonConditions = [
    'Diabetes',
    'Hypertension',
    'Asthma / COPD',
    'Heart Disease',
    'Chronic Kidney Disease',
    'Liver Disease',
    'Prior Stroke / TIA',
    'Immunocompromised',
  ];

  // Speech recognition initialization
  useEffect(() => {
    const SpeechRecognition =
      window.SpeechRecognition || window.webkitSpeechRecognition;

    if (SpeechRecognition) {
      const recognition = new SpeechRecognition();
      recognition.continuous = false;
      recognition.interimResults = false;
      recognition.lang = 'en-US';

      recognition.onstart = () => {
        setIsListening(true);
        setSpeechError(null);
      };

      recognition.onresult = (event) => {
        const transcript = event.results[0][0].transcript;
        if (transcript) {
          updateState({
            reportedText: state.reportedText
              ? `${state.reportedText.trim()} ${transcript}`
              : transcript,
          });
          if (state.validationError) clearValidationError();
        }
      };

      recognition.onerror = (event) => {
        setIsListening(false);
        if (event.error === 'not-allowed') {
          setSpeechError('Microphone permission was denied. Please allow microphone access or type your symptoms.');
        } else if (event.error === 'no-speech') {
          setSpeechError('No speech was detected. Please try speaking again.');
        } else {
          setSpeechError(`Speech recognition error: ${event.error}`);
        }
      };

      recognition.onend = () => {
        setIsListening(false);
      };

      recognitionRef.current = recognition;
    }

    return () => {
      if (recognitionRef.current) {
        try {
          recognitionRef.current.abort();
        } catch {
          // ignore
        }
      }
    };
  }, [state.reportedText]); // eslint-disable-line react-hooks/exhaustive-deps

  const handleToggleVoiceInput = () => {
    if (!recognitionRef.current) {
      setSpeechError(
        'Speech recognition is not supported in this browser. Please type your symptoms directly.'
      );
      return;
    }

    if (isListening) {
      recognitionRef.current.stop();
      setIsListening(false);
    } else {
      setSpeechError(null);
      try {
        recognitionRef.current.start();
      } catch (e) {
        setSpeechError('Could not start speech recognition: ' + e.message);
      }
    }
  };

  const handleTextChange = (e) => {
    updateState({ reportedText: e.target.value });
    if (state.validationError) clearValidationError();
  };

  // Step 1 Validation & Transition
  const handleProceedToSymptoms = () => {
    if (state.age === '' || state.age === null || state.age === undefined) {
      updateState({
        validationError: 'Please provide the patient’s age to ensure accurate physiological triage.',
      });
      return;
    }

    const ageNum = parseInt(state.age, 10);
    if (isNaN(ageNum) || ageNum < 0 || ageNum > 130) {
      updateState({
        validationError: 'Please enter a valid age between 0 and 130.',
      });
      return;
    }

    clearValidationError();
    setCurrentStep(2);
  };

  // Step 2 Validation & Transition
  const handleProceedToReview = () => {
    const hasText = state.reportedText && state.reportedText.trim().length > 0;
    const hasChips = state.selectedSymptoms && state.selectedSymptoms.length > 0;

    if (!hasText && !hasChips) {
      updateState({
        validationError:
          'Please describe how you are feeling or select at least one symptom from the list to continue.',
      });
      return;
    }

    clearValidationError();
    setCurrentStep(3);
  };

  // Step 3 Submission
  const handleFinalSubmit = () => {
    clearValidationError();
    navigate('/loading');
  };

  const currentStep = state.currentStep || 1;

  return (
    <div className="app-fade-in">
      {/* Assessment Header */}
      <div className="assessment-header">
        <div className="assessment-header__bar">
          <div className="assessment-header__left">
            <span className="assessment-header__badge">Clinical Intake</span>
            <span>
              {currentStep === 1 && 'Step 1 of 3: Patient Profile & Background'}
              {currentStep === 2 && 'Step 2 of 3: Symptoms & Clinical Context'}
              {currentStep === 3 && 'Step 3 of 3: Review & Clinical Consent'}
            </span>
          </div>
          <div className="assessment-header__right">
            <span className="status-dot">
              <span className="status-dot__circle"></span> Intake Active
            </span>
            <span className="encrypted-badge">
              <svg fill="none" viewBox="0 0 24 24" stroke="currentColor">
                <path strokeLinecap="round" strokeLinejoin="round" strokeWidth="2" d="M12 15v2m-6 4h12a2 2 0 002-2v-6a2 2 0 00-2-2H6a2 2 0 00-2 2v6a2 2 0 002 2zm10-10V7a4 4 0 00-8 0v4h8z" />
              </svg>
              Local Session Draft
            </span>
          </div>
        </div>
      </div>

      {/* Step Progress Indicators */}
      <div className="step-indicator-bar">
        <button
          type="button"
          className={`step-pill ${currentStep === 1 ? 'step-pill--active' : currentStep > 1 ? 'step-pill--completed' : ''}`}
          onClick={() => setCurrentStep(1)}
        >
          <span className="step-pill__num">1</span>
          <span>Patient Profile</span>
        </button>

        <button
          type="button"
          className={`step-pill ${currentStep === 2 ? 'step-pill--active' : currentStep > 2 ? 'step-pill--completed' : ''}`}
          onClick={() => {
            if (state.age !== '' && state.age !== null) setCurrentStep(2);
          }}
        >
          <span className="step-pill__num">2</span>
          <span>Symptoms &amp; Context</span>
        </button>

        <button
          type="button"
          className={`step-pill ${currentStep === 3 ? 'step-pill--active' : ''}`}
          onClick={() => {
            const hasText = state.reportedText && state.reportedText.trim().length > 0;
            const hasChips = state.selectedSymptoms && state.selectedSymptoms.length > 0;
            if (state.age !== '' && (hasText || hasChips)) setCurrentStep(3);
          }}
        >
          <span className="step-pill__num">3</span>
          <span>Review &amp; Consent</span>
        </button>
      </div>

      <div className="assessment-layout">
        {/* Main Form Content */}
        <div className="card card--large">
          <div className="assessment-form">
            {/* Validation Alert */}
            {state.validationError && (
              <div className="validation-alert" role="alert" style={{ marginBottom: '1.25rem' }}>
                <svg fill="none" viewBox="0 0 24 24" stroke="currentColor" strokeWidth="2">
                  <path strokeLinecap="round" strokeLinejoin="round" d="M12 9v3.75m9-.75a9 9 0 11-18 0 9 9 0 0118 0zm-9 3.75h.008v.008H12v-.008z" />
                </svg>
                <span>{state.validationError}</span>
              </div>
            )}

            {/* ============================================================ */}
            {/* STEP 1: Patient Profile & Health Background                   */}
            {/* ============================================================ */}
            {currentStep === 1 && (
              <div className="step-content">
                <div className="assessment-form__header">
                  <h1>Patient Profile &amp; Clinical Background</h1>
                  <p>
                    Essential demographics and medical history allow MediSense to apply precise age-based physiological safety checks.
                  </p>
                </div>

                <div style={{ display: 'flex', flexDirection: 'column', gap: '1.5rem', marginTop: '1.5rem' }}>
                  {/* Identification */}
                  <div className="form-grid-2">
                    <div className="form-group">
                      <label htmlFor="patient-name-input" className="form-label">
                        <span>Patient Display Name</span>
                        <span className="form-label__sub">(Optional / Redacted from AI)</span>
                      </label>
                      <input
                        id="patient-name-input"
                        type="text"
                        className="input"
                        placeholder="e.g., Alex Johnson"
                        disabled={state.isAnonymous}
                        value={state.patientName}
                        onChange={(e) => updateState({ patientName: e.target.value })}
                      />
                    </div>

                    <div className="form-group" style={{ justifyContent: 'center' }}>
                      <label className="checkbox-row" style={{ marginTop: '1.75rem' }}>
                        <input
                          id="patient-anonymous-checkbox"
                          type="checkbox"
                          checked={state.isAnonymous}
                          onChange={(e) => {
                            const checked = e.target.checked;
                            updateState({
                              isAnonymous: checked,
                              patientName: checked ? '' : state.patientName,
                            });
                          }}
                        />
                        <span><strong>Remain Anonymous</strong> (No identifier stored)</span>
                      </label>
                    </div>
                  </div>

                  {/* Demographics: Age and Sex */}
                  <div className="form-grid-2">
                    <div className="form-group">
                      <label htmlFor="patient-age-input" className="form-label">
                        <span>Age *</span>
                        <span className="form-label__sub">Required for pediatric/geriatric safety rules</span>
                      </label>
                      <div style={{ display: 'flex', gap: '0.5rem' }}>
                        <input
                          id="patient-age-input"
                          type="number"
                          min="0"
                          max="130"
                          className="input"
                          placeholder="e.g., 34"
                          value={state.age}
                          onChange={(e) => {
                            updateState({ age: e.target.value });
                            if (state.validationError) clearValidationError();
                          }}
                        />
                        <select
                          id="patient-age-unit-select"
                          className="select"
                          style={{ width: '130px' }}
                          value={state.ageUnit}
                          onChange={(e) => updateState({ ageUnit: e.target.value })}
                        >
                          <option value="YEARS">Years</option>
                          <option value="MONTHS">Months</option>
                        </select>
                      </div>
                    </div>

                    <div className="form-group">
                      <label htmlFor="patient-sex-select" className="form-label">
                        <span>Biological Sex</span>
                        <span className="form-label__sub">For physiological reference ranges</span>
                      </label>
                      <select
                        id="patient-sex-select"
                        className="select"
                        value={state.biologicalSex}
                        onChange={(e) => updateState({ biologicalSex: e.target.value })}
                      >
                        <option value="">Select biological sex...</option>
                        <option value="Female">Female</option>
                        <option value="Male">Male</option>
                        <option value="Intersex">Intersex</option>
                        <option value="Other">Other</option>
                        <option value="Prefer not to say">Prefer not to say</option>
                      </select>
                    </div>
                  </div>

                  {/* Conditional Pregnancy Status for Females */}
                  {state.biologicalSex === 'Female' && (
                    <div className="form-group" style={{ background: '#F8FAFC', padding: '1rem', borderRadius: 'var(--radius-xl)', border: '1px solid #E2E8F0' }}>
                      <label htmlFor="pregnancy-status-select" className="form-label">
                        <span>Pregnancy / Postpartum Status</span>
                        <span className="form-label__sub">Informs medication safety &amp; acute risk triage</span>
                      </label>
                      <select
                        id="pregnancy-status-select"
                        className="select"
                        value={state.pregnancyStatus}
                        onChange={(e) => updateState({ pregnancyStatus: e.target.value })}
                      >
                        <option value="NOT_PREGNANT">Not Pregnant</option>
                        <option value="FIRST_TRIMESTER">First Trimester (Weeks 1–12)</option>
                        <option value="SECOND_TRIMESTER">Second Trimester (Weeks 13–26)</option>
                        <option value="THIRD_TRIMESTER">Third Trimester (Weeks 27+)</option>
                        <option value="POSTPARTUM">Postpartum (Within 6 weeks)</option>
                        <option value="NOT_APPLICABLE">Not Applicable</option>
                      </select>
                    </div>
                  )}

                  {/* Medical Conditions */}
                  <div className="form-group">
                    <label className="form-label">
                      <span>Existing Medical Conditions</span>
                      <span className="form-label__sub">Select any diagnosed conditions</span>
                    </label>
                    <div className="symptom-chips__list">
                      {commonConditions.map((cond) => {
                        const isSelected = state.medicalConditions.includes(cond);
                        return (
                          <button
                            key={cond}
                            type="button"
                            className={`btn-chip ${isSelected ? 'btn-chip--active' : ''}`}
                            onClick={() => toggleCondition(cond)}
                          >
                            {isSelected && (
                              <svg fill="none" viewBox="0 0 24 24" stroke="currentColor" strokeWidth="2.5">
                                <path strokeLinecap="round" strokeLinejoin="round" d="M4.5 12.75l6 6 9-13.5" />
                              </svg>
                            )}
                            <span>{cond}</span>
                          </button>
                        );
                      })}
                    </div>
                  </div>

                  {/* Medications & Allergies */}
                  <div className="form-grid-2">
                    <div className="form-group">
                      <label htmlFor="medications-input" className="form-label">
                        <span>Current Medications</span>
                        <span className="form-label__sub">Prescriptions, OTC, or supplements</span>
                      </label>
                      <input
                        id="medications-input"
                        type="text"
                        className="input"
                        placeholder="e.g., Lisinopril 10mg, Metformin, Vitamin D"
                        value={state.currentMedications}
                        onChange={(e) => updateState({ currentMedications: e.target.value })}
                      />
                    </div>

                    <div className="form-group">
                      <label htmlFor="allergies-input" className="form-label">
                        <span>Known Allergies</span>
                        <span className="form-label__sub">Medications, foods, or environmental</span>
                      </label>
                      <input
                        id="allergies-input"
                        type="text"
                        className="input"
                        placeholder="e.g., Penicillin, Sulfa drugs, Peanuts"
                        disabled={state.noKnownAllergies}
                        value={state.allergies}
                        onChange={(e) => updateState({ allergies: e.target.value })}
                      />
                      <label className="checkbox-row" style={{ marginTop: '0.4rem', fontSize: '0.8125rem' }}>
                        <input
                          id="no-known-allergies-checkbox"
                          type="checkbox"
                          checked={state.noKnownAllergies}
                          onChange={(e) => {
                            const checked = e.target.checked;
                            updateState({
                              noKnownAllergies: checked,
                              allergies: checked ? '' : state.allergies,
                            });
                          }}
                        />
                        <span>No known allergies</span>
                      </label>
                    </div>
                  </div>

                  {/* Clinical Risk Checkboxes */}
                  <div className="form-grid-2">
                    <label className="checkbox-row" style={{ background: '#FAF8F5', padding: '0.75rem', borderRadius: 'var(--radius-xl)', border: '1px solid var(--color-border-input)' }}>
                      <input
                        id="immune-compromised-checkbox"
                        type="checkbox"
                        checked={state.immuneCompromised}
                        onChange={(e) => updateState({ immuneCompromised: e.target.checked })}
                      />
                      <div>
                        <strong>Immunocompromised Status</strong>
                        <div style={{ fontSize: '0.75rem', color: 'var(--color-text-dim)' }}>
                          Chemotherapy, transplant recipient, or immunosuppressive therapy
                        </div>
                      </div>
                    </label>

                    <label className="checkbox-row" style={{ background: '#FAF8F5', padding: '0.75rem', borderRadius: 'var(--radius-xl)', border: '1px solid var(--color-border-input)' }}>
                      <input
                        id="previous-episodes-checkbox"
                        type="checkbox"
                        checked={state.previousEpisodes}
                        onChange={(e) => updateState({ previousEpisodes: e.target.checked })}
                      />
                      <div>
                        <strong>Prior Similar Episodes</strong>
                        <div style={{ fontSize: '0.75rem', color: 'var(--color-text-dim)' }}>
                          Has experienced similar symptoms before
                        </div>
                      </div>
                    </label>
                  </div>

                  {/* Step 1 Actions */}
                  <div className="assessment-submit" style={{ marginTop: '1rem' }}>
                    <button
                      id="proceed-to-symptoms-btn"
                      type="button"
                      className="btn-primary btn-primary--full"
                      onClick={handleProceedToSymptoms}
                    >
                      <span>Continue to Symptoms &amp; Clinical Context</span>
                      <svg fill="none" viewBox="0 0 24 24" stroke="currentColor" strokeWidth="2.2">
                        <path strokeLinecap="round" strokeLinejoin="round" d="M13.5 4.5L21 12m0 0l-7.5 7.5M21 12H3" />
                      </svg>
                    </button>
                  </div>
                </div>
              </div>
            )}

            {/* ============================================================ */}
            {/* STEP 2: Symptoms & Clinical Context                          */}
            {/* ============================================================ */}
            {currentStep === 2 && (
              <div className="step-content">
                <div className="assessment-form__header">
                  <h1>Tell us how you're feeling</h1>
                  <p>
                    Describe the symptoms you're experiencing. You can write them naturally, use voice dictation, or pick from common clinical observations.
                  </p>
                </div>

                {/* Speech error alert */}
                {speechError && (
                  <div className="validation-alert" style={{ background: '#FDF2E9', borderColor: '#FADBD8', color: '#B03A2E', marginTop: '1rem' }} role="alert">
                    <svg fill="none" viewBox="0 0 24 24" stroke="currentColor" strokeWidth="2">
                      <path strokeLinecap="round" strokeLinejoin="round" d="M12 9v3.75m9-.75a9 9 0 11-18 0 9 9 0 0118 0zm-9 3.75h.008v.008H12v-.008z" />
                    </svg>
                    <span>{speechError}</span>
                  </div>
                )}

                {/* Textarea with Speech input */}
                <div className="textarea-group" style={{ marginTop: '1.25rem' }}>
                  <div className="textarea-group__header">
                    <label htmlFor="symptom-text" className="textarea-group__label">
                      Describe your symptoms in your own words
                    </label>
                    <button
                      type="button"
                      id="voice-input-btn"
                      className={`btn-voice ${isListening ? 'btn-chip--active' : ''}`}
                      onClick={handleToggleVoiceInput}
                      title="Speech-to-text input"
                      style={isListening ? { backgroundColor: 'var(--color-primary-light, #e8f5e9)', color: 'var(--color-primary, #1e7e34)', borderColor: 'var(--color-primary, #1e7e34)' } : {}}
                    >
                      <svg fill="none" viewBox="0 0 24 24" stroke="currentColor" strokeWidth="2">
                        <path strokeLinecap="round" strokeLinejoin="round" d="M12 18.75a6 6 0 006-6v-1.5m-6 7.5a6 6 0 01-6-6v-1.5m6 7.5v3.75m-3.75 0h7.5M12 15a3 3 0 01-3-3V4.5a3 3 0 016 0v7.5a3 3 0 01-3 3z" />
                      </svg>
                      {isListening ? 'Listening (click to stop)...' : 'Speech input'}
                    </button>
                  </div>
                  <textarea
                    id="symptom-text"
                    rows="4"
                    className="textarea"
                    placeholder="Example: I've had a fever, headache, and body aches since yesterday morning, but no chest pain or shortness of breath..."
                    value={state.reportedText}
                    onChange={handleTextChange}
                  />
                </div>

                {/* Symptom Chips */}
                <div className="symptom-chips">
                  <div className="symptom-chips__header">
                    <span className="symptom-chips__title">Or select common symptoms</span>
                    <span className="symptom-chips__counter">
                      Selected symptoms: {state.selectedSymptoms.length}
                    </span>
                  </div>
                  <p className="symptom-chips__hint">Tap to add or clarify specific observations</p>

                  <div className="symptom-chips__list">
                    {state.availableSymptomList.map((symptom) => {
                      const isSelected = state.selectedSymptoms.includes(symptom);
                      return (
                        <button
                          key={symptom}
                          type="button"
                          id={`chip-${symptom.toLowerCase().replace(/\s+/g, '-')}`}
                          className={`btn-chip ${isSelected ? 'btn-chip--active' : ''}`}
                          onClick={() => toggleSymptom(symptom)}
                        >
                          {isSelected && (
                            <svg fill="none" viewBox="0 0 24 24" stroke="currentColor" strokeWidth="2.5">
                              <path strokeLinecap="round" strokeLinejoin="round" d="M4.5 12.75l6 6 9-13.5" />
                            </svg>
                          )}
                          <span>{symptom}</span>
                        </button>
                      );
                    })}
                  </div>
                </div>

                {/* Body Area & Symptom Trend */}
                <div className="form-grid-2" style={{ marginTop: '1.5rem', paddingTop: '1.25rem', borderTop: '1px solid var(--color-border-divider)' }}>
                  <div className="form-group">
                    <label htmlFor="body-area-select" className="intake-selectors__label">Affected Body Area</label>
                    <select
                      id="body-area-select"
                      className="select"
                      value={state.bodyArea}
                      onChange={(e) => updateState({ bodyArea: e.target.value })}
                    >
                      <option value="">General / Whole body</option>
                      <option value="Head & Neck">Head &amp; Neck</option>
                      <option value="Chest & Respiration">Chest &amp; Respiration</option>
                      <option value="Abdomen & Digestive">Abdomen &amp; Digestive</option>
                      <option value="Back & Spine">Back &amp; Spine</option>
                      <option value="Limbs & Joints">Limbs &amp; Joints</option>
                      <option value="Skin">Skin / Dermatological</option>
                    </select>
                  </div>

                  <div className="form-group">
                    <label htmlFor="symptom-trend-select" className="intake-selectors__label">Symptom Trend</label>
                    <select
                      id="symptom-trend-select"
                      className="select"
                      value={state.symptomTrend}
                      onChange={(e) => updateState({ symptomTrend: e.target.value })}
                    >
                      <option value="STABLE">Stable (About the same)</option>
                      <option value="IMPROVING">Improving (Getting better)</option>
                      <option value="WORSENING">Worsening (Getting worse)</option>
                      <option value="FLUCTUATING">Fluctuating (Comes and goes)</option>
                    </select>
                  </div>
                </div>

                {/* Onset & Severity */}
                <div className="intake-selectors">
                  <div>
                    <label htmlFor="duration-select" className="intake-selectors__label">Onset &amp; Duration</label>
                    <select
                      id="duration-select"
                      className="select"
                      value={state.onsetDuration}
                      onChange={(e) => updateState({ onsetDuration: e.target.value })}
                    >
                      <option value="Less than 24 hours">Less than 24 hours</option>
                      <option value="1–3 days">1–3 days</option>
                      <option value="4–7 days">4–7 days</option>
                      <option value="More than a week">More than a week</option>
                    </select>
                  </div>

                  <div>
                    <label className="intake-selectors__label">Disruption / Severity</label>
                    <div className="severity-grid">
                      {['Mild', 'Moderate', 'Significant'].map((level) => (
                        <button
                          key={level}
                          type="button"
                          id={`severity-${level.toLowerCase()}`}
                          className={`severity-btn ${state.severity === level ? 'severity-btn--active' : ''}`}
                          onClick={() => setSeverity(level)}
                        >
                          {level}
                          <small>{level === 'Mild' ? 'Noticeable' : level === 'Moderate' ? 'Limiting' : 'Severe'}</small>
                        </button>
                      ))}
                    </div>
                  </div>
                </div>

                {/* Optional Vital Signs */}
                <div style={{ marginTop: '1.5rem', background: '#FAF8F5', border: '1px solid var(--color-border-input)', borderRadius: 'var(--radius-xl)', padding: '1.25rem' }}>
                  <div style={{ display: 'flex', alignItems: 'center', justifyContent: 'space-between', marginBottom: '0.75rem' }}>
                    <label className="intake-selectors__label" style={{ margin: 0 }}>Optional Vital Signs</label>
                    <span style={{ fontSize: '0.75rem', color: 'var(--color-text-dim)' }}>Enhances physiological accuracy</span>
                  </div>

                  <div className="form-grid-3">
                    <div className="form-group">
                      <label htmlFor="temperature-input" className="form-label">
                        <span>Temperature</span>
                      </label>
                      <div style={{ display: 'flex', gap: '0.35rem' }}>
                        <input
                          id="temperature-input"
                          type="number"
                          step="0.1"
                          className="input"
                          placeholder="e.g. 38.2"
                          value={state.temperature}
                          onChange={(e) => updateState({ temperature: e.target.value })}
                        />
                        <select
                          id="temperature-unit-select"
                          className="select"
                          style={{ width: '70px' }}
                          value={state.temperatureUnit}
                          onChange={(e) => updateState({ temperatureUnit: e.target.value })}
                        >
                          <option value="C">°C</option>
                          <option value="F">°F</option>
                        </select>
                      </div>
                    </div>

                    <div className="form-group">
                      <label htmlFor="heart-rate-input" className="form-label">
                        <span>Heart Rate (bpm)</span>
                      </label>
                      <input
                        id="heart-rate-input"
                        type="number"
                        min="30"
                        max="260"
                        className="input"
                        placeholder="e.g. 78"
                        value={state.heartRate}
                        onChange={(e) => updateState({ heartRate: e.target.value })}
                      />
                    </div>

                    <div className="form-group">
                      <label htmlFor="blood-pressure-input" className="form-label">
                        <span>Blood Pressure</span>
                      </label>
                      <input
                        id="blood-pressure-input"
                        type="text"
                        className="input"
                        placeholder="e.g. 120/80"
                        value={state.bloodPressure}
                        onChange={(e) => updateState({ bloodPressure: e.target.value })}
                      />
                    </div>
                  </div>
                </div>

                {/* Step 2 Actions */}
                <div className="assessment-submit" style={{ marginTop: '1.5rem' }}>
                  <button
                    type="button"
                    className="btn-secondary"
                    onClick={() => setCurrentStep(1)}
                  >
                    ← Back to Patient Profile
                  </button>

                  <button
                    id="proceed-to-review-btn"
                    type="button"
                    className="btn-primary"
                    onClick={handleProceedToReview}
                  >
                    <span>Review &amp; Consent</span>
                    <svg fill="none" viewBox="0 0 24 24" stroke="currentColor" strokeWidth="2.2">
                      <path strokeLinecap="round" strokeLinejoin="round" d="M13.5 4.5L21 12m0 0l-7.5 7.5M21 12H3" />
                    </svg>
                  </button>
                </div>
              </div>
            )}

            {/* ============================================================ */}
            {/* STEP 3: Review, AI Consent & Submission                      */}
            {/* ============================================================ */}
            {currentStep === 3 && (
              <div className="step-content">
                <div className="assessment-form__header">
                  <h1>Review &amp; Submit Assessment</h1>
                  <p>
                    Verify your intake details before clinical evaluation. De-identified clinical context is sent for triage and medical-source correlation.
                  </p>
                </div>

                {/* Review Card: Patient Details */}
                <div className="review-section">
                  <div className="review-section__title">
                    <span>Patient Profile Summary</span>
                    <button
                      type="button"
                      className="btn-text"
                      style={{ fontSize: '0.8125rem' }}
                      onClick={() => setCurrentStep(1)}
                    >
                      Edit Profile
                    </button>
                  </div>
                  <div className="review-grid">
                    <div>
                      <div className="review-item__label">Patient Name</div>
                      <div className="review-item__value">
                        {state.isAnonymous ? 'Anonymous Patient' : state.patientName || 'Not specified'}
                      </div>
                    </div>

                    <div>
                      <div className="review-item__label">Age &amp; Sex</div>
                      <div className="review-item__value">
                        {state.age ? `${state.age} ${state.ageUnit.toLowerCase()}` : 'Not specified'}, {state.biologicalSex || 'Unspecified sex'}
                        {state.biologicalSex === 'Female' && state.pregnancyStatus && state.pregnancyStatus !== 'NOT_PREGNANT' && ` (${state.pregnancyStatus.replace(/_/g, ' ')})`}
                      </div>
                    </div>

                    <div>
                      <div className="review-item__label">Medical Conditions</div>
                      <div className="review-item__value">
                        {state.medicalConditions.length > 0 ? state.medicalConditions.join(', ') : 'None reported'}
                      </div>
                    </div>

                    <div>
                      <div className="review-item__label">Medications &amp; Allergies</div>
                      <div className="review-item__value">
                        Meds: {state.currentMedications || 'None'} · Allergies: {state.noKnownAllergies ? 'None known' : state.allergies || 'None reported'}
                      </div>
                    </div>
                  </div>
                </div>

                {/* Review Card: Symptoms */}
                <div className="review-section">
                  <div className="review-section__title">
                    <span>Symptoms &amp; Clinical Context</span>
                    <button
                      type="button"
                      className="btn-text"
                      style={{ fontSize: '0.8125rem' }}
                      onClick={() => setCurrentStep(2)}
                    >
                      Edit Symptoms
                    </button>
                  </div>
                  <div className="review-grid">
                    <div>
                      <div className="review-item__label">Reported Symptoms</div>
                      <div className="review-item__value">
                        {state.selectedSymptoms.length > 0 ? state.selectedSymptoms.join(', ') : 'Described in narrative'}
                      </div>
                    </div>

                    <div>
                      <div className="review-item__label">Onset &amp; Severity</div>
                      <div className="review-item__value">
                        {state.onsetDuration} · {state.severity} severity
                      </div>
                    </div>

                    <div>
                      <div className="review-item__label">Body Area &amp; Trend</div>
                      <div className="review-item__value">
                        {state.bodyArea || 'General body'} · Trend: {state.symptomTrend || 'Stable'}
                      </div>
                    </div>

                    {(state.temperature || state.heartRate || state.bloodPressure) && (
                      <div>
                        <div className="review-item__label">Recorded Vitals</div>
                        <div className="review-item__value">
                          {state.temperature ? `${state.temperature}°${state.temperatureUnit} ` : ''}
                          {state.heartRate ? `· ${state.heartRate} bpm ` : ''}
                          {state.bloodPressure ? `· BP ${state.bloodPressure}` : ''}
                        </div>
                      </div>
                    )}
                  </div>

                  {state.reportedText && (
                    <div style={{ marginTop: '0.75rem', paddingTop: '0.75rem', borderTop: '1px dashed var(--color-border-input)' }}>
                      <div className="review-item__label">Narrative</div>
                      <div style={{ fontSize: '0.875rem', fontStyle: 'italic', color: 'var(--color-text)' }}>
                        "{state.reportedText}"
                      </div>
                    </div>
                  )}
                </div>

                {/* Consent & AI Disclosure Card */}
                <div className="consent-card">
                  <div style={{ display: 'flex', alignItems: 'flex-start', gap: '0.75rem' }}>
                    <div style={{ color: '#166534', flexShrink: 0, marginTop: '2px' }}>
                      <svg fill="none" viewBox="0 0 24 24" stroke="currentColor" strokeWidth="2" style={{ width: '1.25rem', height: '1.25rem' }}>
                        <path strokeLinecap="round" strokeLinejoin="round" d="M9 12.75L11.25 15 15 9.75m-3-7.036A11.959 11.959 0 013.598 6 11.99 11.99 0 003 9.749c0 5.592 3.824 10.29 9 11.623 5.176-1.332 9-6.03 9-11.622 0-1.31-.21-2.571-.598-3.751h-.152c-3.196 0-6.1-1.248-8.25-3.285z" />
                      </svg>
                    </div>
                    <div>
                      <h4 style={{ margin: '0 0 0.25rem 0', color: '#166534', fontSize: '0.9375rem', fontWeight: 700 }}>
                        Privacy &amp; AI Processing Disclosure
                      </h4>
                      <p style={{ margin: 0, fontSize: '0.8125rem', color: '#14532D', lineHeight: 1.5 }}>
                        MediSense uses Google Gemini AI to analyze clinical symptoms and synthesize guidance grounded in authoritative medical literature.
                        <strong> Your name is strictly stripped and never sent to external AI services.</strong> Only de-identified clinical indicators are submitted.
                      </p>

                      <label className="checkbox-row" style={{ marginTop: '0.75rem', color: '#166534', fontWeight: 600 }}>
                        <input
                          id="consent-ai-checkbox"
                          type="checkbox"
                          checked={state.consentForAiProcessing}
                          onChange={(e) => updateState({ consentForAiProcessing: e.target.checked })}
                        />
                        <span>I consent to sending de-identified clinical context to Google Gemini AI</span>
                      </label>
                      <div style={{ fontSize: '0.75rem', color: '#15803D', marginTop: '0.25rem', marginLeft: '1.75rem' }}>
                        If unselected, MediSense will evaluate symptoms using local rule-based safety triage and curated clinical knowledge.
                      </div>
                    </div>
                  </div>
                </div>

                {/* Final Submission */}
                <div className="assessment-submit" style={{ marginTop: '1.5rem' }}>
                  <button
                    type="button"
                    className="btn-secondary"
                    onClick={() => setCurrentStep(2)}
                  >
                    ← Back to Symptoms
                  </button>

                  <button
                    id="analyze-symptoms-btn"
                    type="button"
                    className="btn-primary"
                    onClick={handleFinalSubmit}
                  >
                    <span>Submit for Clinical Evaluation</span>
                    <svg fill="none" viewBox="0 0 24 24" stroke="currentColor" strokeWidth="2.2">
                      <path strokeLinecap="round" strokeLinejoin="round" d="M13.5 4.5L21 12m0 0l-7.5 7.5M21 12H3" />
                    </svg>
                  </button>
                </div>
              </div>
            )}
          </div>
        </div>

        {/* Sidebar */}
        <div className="sidebar">
          <div className="sidebar-card">
            <div className="sidebar-card__header">
              <div className="sidebar-card__icon">
                <svg fill="none" viewBox="0 0 24 24" stroke="currentColor" strokeWidth="2">
                  <path strokeLinecap="round" strokeLinejoin="round" d="M12 6v6h4.5m4.5 0a9 9 0 11-18 0 9 9 0 0118 0z" />
                </svg>
              </div>
              <h3 className="sidebar-card__title">How MediSense works</h3>
            </div>
            <p className="sidebar-card__text">
              MediSense evaluates symptoms against physiological red-flag safety criteria, correlates with MedlinePlus medical topics, and persists every assessment with a permanent reference ID in MySQL.
            </p>

            <div className="sidebar-steps">
              <div className="sidebar-step">
                <span className="sidebar-step__number">1</span>
                <span><strong>Structured Intake:</strong> Collects demographics, health history, medications, allergies, and symptom nuances.</span>
              </div>
              <div className="sidebar-step">
                <span className="sidebar-step__number">2</span>
                <span><strong>Physiological Triage:</strong> Independent rule-based engine screens for emergency warning signs (chest pain, stroke signs, respiratory failure).</span>
              </div>
              <div className="sidebar-step">
                <span className="sidebar-step__number">3</span>
                <span><strong>Medical Grounding:</strong> Cross-references recommendations against authoritative sources from MedlinePlus, NHS, and WHO.</span>
              </div>
            </div>
          </div>

          {/* Emergency Notice */}
          <div className="emergency-notice">
            <svg fill="none" viewBox="0 0 24 24" stroke="currentColor" strokeWidth="2">
              <path strokeLinecap="round" strokeLinejoin="round" d="M12 9v3.75m-9.303 3.376c-.866 1.5.217 3.374 1.948 3.374h14.71c1.73 0 2.813-1.874 1.948-3.374L13.949 3.378c-.866-1.5-3.032-1.5-3.898 0L2.697 16.126zM12 15.75h.007v.008H12v-.008z" />
            </svg>
            <p>
              If you are experiencing <strong>chest compression, severe shortness of breath, sudden numbness, or heavy blood loss</strong>, seek emergency care or dial 911/112 immediately.
            </p>
          </div>
        </div>
      </div>
    </div>
  );
}
