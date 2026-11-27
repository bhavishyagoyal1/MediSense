import { createContext, useContext, useState, useEffect } from 'react';
import MediSenseAPI from '../services/api';

const AppContext = createContext(null);

const STORAGE_KEY_REF = 'medisense_last_reference_id';
const STORAGE_KEY_RESULT = 'medisense_last_result';

export const defaultState = {
  // Step 1: Patient details & health background
  patientName: '',
  isAnonymous: false,
  age: '',
  ageUnit: 'YEARS',
  biologicalSex: '',
  pregnancyStatus: 'NOT_PREGNANT',
  medicalConditions: [],
  currentMedications: '',
  allergies: '',
  noKnownAllergies: false,
  immuneCompromised: false,
  previousEpisodes: false,

  // Step 2: Symptoms & clinical context
  reportedText: '',
  selectedSymptoms: [],
  bodyArea: '',
  symptomTrend: 'STABLE',
  onsetDuration: '1–3 days',
  severity: 'Moderate',
  temperature: '',
  temperatureUnit: 'C',
  heartRate: '',
  bloodPressure: '',

  // Step 3: Consent & step tracking
  consentForAiProcessing: true,
  currentStep: 1,

  // Assessment results & navigation
  assessmentResult: null,
  selectedHospitalId: null,
  arrivedFromAssessment: false,
  validationError: null,
  isLoadingAssessment: false,
  assessmentError: null,

  availableSymptomList: [
    'Fever',
    'Headache',
    'Cough',
    'Fatigue',
    'Body pain',
    'Nausea',
    'Vomiting',
    'Sore throat',
    'Stomach pain',
    'Dizziness',
    'Chills',
    'Loss of smell',
  ],
};

export function AppProvider({ children }) {
  const [state, setState] = useState(() => {
    // Attempt hydration from sessionStorage
    try {
      const savedResult = sessionStorage.getItem(STORAGE_KEY_RESULT);
      if (savedResult) {
        const parsed = JSON.parse(savedResult);
        return {
          ...defaultState,
          assessmentResult: parsed,
          arrivedFromAssessment: true,
        };
      }
    } catch {
      // Ignore sessionStorage parsing errors
    }
    return defaultState;
  });

  const updateState = (updates) => {
    setState((prev) => ({ ...prev, ...updates }));
  };

  const toggleSymptom = (symptom) => {
    setState((prev) => {
      const idx = prev.selectedSymptoms.indexOf(symptom);
      const newSymptoms =
        idx > -1
          ? prev.selectedSymptoms.filter((s) => s !== symptom)
          : [...prev.selectedSymptoms, symptom];
      return { ...prev, selectedSymptoms: newSymptoms, validationError: null };
    });
  };

  const toggleCondition = (condition) => {
    setState((prev) => {
      const idx = prev.medicalConditions.indexOf(condition);
      const newConditions =
        idx > -1
          ? prev.medicalConditions.filter((c) => c !== condition)
          : [...prev.medicalConditions, condition];
      return { ...prev, medicalConditions: newConditions };
    });
  };

  const setSeverity = (val) => {
    setState((prev) => ({ ...prev, severity: val }));
  };

  const setCurrentStep = (step) => {
    setState((prev) => ({ ...prev, currentStep: step, validationError: null }));
  };

  const resetIntakeForm = () => {
    setState((prev) => ({
      ...defaultState,
      assessmentResult: prev.assessmentResult,
    }));
  };

  const setAssessmentResult = (result) => {
    if (result && result.referenceId) {
      try {
        sessionStorage.setItem(STORAGE_KEY_REF, result.referenceId);
        sessionStorage.setItem(STORAGE_KEY_RESULT, JSON.stringify(result));
      } catch {
        // Ignore storage errors
      }
    }
    setState((prev) => ({
      ...prev,
      assessmentResult: result,
      arrivedFromAssessment: true,
      assessmentError: null,
    }));
  };

  const loadAssessmentByReference = async (referenceId) => {
    try {
      updateState({ isLoadingAssessment: true, assessmentError: null });
      const res = await MediSenseAPI.getAssessmentByReference(referenceId);
      if (res && res.data) {
        setAssessmentResult(res.data);
        return res.data;
      }
    } catch (err) {
      updateState({
        assessmentError: err.message || 'Failed to retrieve assessment from server.',
      });
      throw err;
    } finally {
      updateState({ isLoadingAssessment: false });
    }
  };

  const clearValidationError = () => {
    setState((prev) => ({ ...prev, validationError: null }));
  };

  return (
    <AppContext.Provider
      value={{
        state,
        updateState,
        toggleSymptom,
        toggleCondition,
        setSeverity,
        setCurrentStep,
        resetIntakeForm,
        setAssessmentResult,
        loadAssessmentByReference,
        clearValidationError,
      }}
    >
      {children}
    </AppContext.Provider>
  );
}

export function useAppState() {
  const context = useContext(AppContext);
  if (!context) {
    throw new Error('useAppState must be used within AppProvider');
  }
  return context;
}
