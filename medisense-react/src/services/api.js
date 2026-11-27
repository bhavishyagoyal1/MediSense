/**
 * MediSense API Service Layer
 * Connects directly to Spring Boot REST backend endpoints (/api/v1).
 */

const API_BASE_URL = import.meta.env.VITE_API_BASE_URL || 'http://localhost:8080/api/v1';

async function request(endpoint, options = {}) {
  const url = `${API_BASE_URL}${endpoint}`;
  const config = {
    headers: {
      'Content-Type': 'application/json',
      ...options.headers,
    },
    ...options,
  };

  try {
    const response = await fetch(url, config);
    const result = await response.json().catch(() => null);

    if (!response.ok) {
      const errorMsg =
        result?.error?.message ||
        `Request failed with status ${response.status} (${response.statusText})`;
      const errorCode = result?.error?.code || 'HTTP_ERROR';
      const error = new Error(errorMsg);
      error.code = errorCode;
      error.status = response.status;
      error.fieldErrors = result?.error?.fieldErrors;
      throw error;
    }

    return result;
  } catch (err) {
    if (err.name === 'TypeError' && err.message.includes('fetch')) {
      const networkError = new Error(
        'Unable to connect to MediSense backend server. Please check if the Spring Boot service is running at ' +
          API_BASE_URL
      );
      networkError.code = 'BACKEND_UNREACHABLE';
      throw networkError;
    }
    throw err;
  }
}

const MediSenseAPI = {
  // Assessment Endpoints
  submitSymptomAssessment: async function (payload) {
    const isAnon = Boolean(payload.isAnonymous);
    const patientName = isAnon ? null : (payload.patientName || '').trim() || null;
    
    let ageNum = null;
    if (payload.age !== undefined && payload.age !== null && payload.age !== '') {
      const parsed = parseInt(payload.age, 10);
      if (!isNaN(parsed)) ageNum = parsed;
    }

    let tempNum = null;
    if (payload.temperature !== undefined && payload.temperature !== null && payload.temperature !== '') {
      const parsedTemp = parseFloat(payload.temperature);
      if (!isNaN(parsedTemp)) tempNum = parsedTemp;
    }

    let hrNum = null;
    if (payload.heartRate !== undefined && payload.heartRate !== null && payload.heartRate !== '') {
      const parsedHr = parseInt(payload.heartRate, 10);
      if (!isNaN(parsedHr)) hrNum = parsedHr;
    }

    let formattedConditions = null;
    if (Array.isArray(payload.medicalConditions) && payload.medicalConditions.length > 0) {
      formattedConditions = payload.medicalConditions.join(', ');
    } else if (typeof payload.medicalConditions === 'string' && payload.medicalConditions.trim() !== '') {
      formattedConditions = payload.medicalConditions.trim();
    }

    let allergiesText = null;
    if (payload.noKnownAllergies) {
      allergiesText = 'None known';
    } else if (payload.allergies && payload.allergies.trim() !== '') {
      allergiesText = payload.allergies.trim();
    }

    const body = {
      // Patient Demographics
      patientName: patientName,
      isAnonymous: isAnon,
      age: ageNum,
      ageUnit: payload.ageUnit || 'YEARS',
      biologicalSex: (payload.biologicalSex || '').trim() || null,
      pregnancyStatus: (payload.pregnancyStatus || '').trim() || null,

      // Health Background
      medicalConditions: formattedConditions,
      currentMedications: (payload.currentMedications || '').trim() || null,
      allergies: allergiesText,
      immuneCompromised: Boolean(payload.immuneCompromised),
      previousEpisodes: Boolean(payload.previousEpisodes),

      // Symptoms & Clinical Context
      reportedText: payload.text || payload.reportedText || '',
      symptoms: payload.symptoms || payload.selectedSymptoms || [],
      onsetDuration: payload.onset || payload.onsetDuration || '1–3 days',
      severity: payload.severity || 'Moderate',
      bodyArea: (payload.bodyArea || '').trim() || null,
      symptomTrend: (payload.symptomTrend || '').trim() || null,

      // Vital Signs
      temperature: tempNum,
      temperatureUnit: payload.temperatureUnit || 'C',
      heartRate: hrNum,
      bloodPressure: (payload.bloodPressure || '').trim() || null,

      // AI Consent
      consentForAiProcessing: payload.consentForAiProcessing !== false,
    };

    return request('/assessments', {
      method: 'POST',
      body: JSON.stringify(body),
    });
  },

  getAssessmentById: async function (id) {
    return request(`/assessments/${id}`);
  },

  getAssessmentByReference: async function (referenceId) {
    return request(`/assessments/reference/${encodeURIComponent(referenceId)}`);
  },

  // Hospital Discovery Endpoints
  getNearbyHospitals: async function ({ latitude, longitude, radius, query } = {}) {
    const params = new URLSearchParams();
    if (latitude != null) params.append('latitude', latitude);
    if (longitude != null) params.append('longitude', longitude);
    if (radius != null) params.append('radius', radius);
    if (query != null && query.trim() !== '') params.append('query', query.trim());

    const queryString = params.toString();
    const endpoint = `/hospitals/nearby${queryString ? `?${queryString}` : ''}`;
    return request(endpoint);
  },

  getHospitalDetails: async function (placeId) {
    return request(`/hospitals/${encodeURIComponent(placeId)}`);
  },

  getHospitalServiceHealth: async function () {
    return request('/hospitals/health');
  },

  // Application Health
  checkHealth: async function () {
    return request('/health');
  },
};

export default MediSenseAPI;
