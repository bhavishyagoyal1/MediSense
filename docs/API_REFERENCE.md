# MediSense REST API Reference Specification

This document provides the definitive specification of all RESTful web services implemented in the **MediSense Health Guidance Platform**. All endpoints, request/response models, HTTP status codes, and validation constraints are documented directly from the Spring Boot controller source code.

---

## 1. REST Architecture & Core Concepts Explained Simply

- **REST (Representational State Transfer):** An architectural style for networked applications where clients interact with stateless server resources using standard HTTP verbs.
- **JSON (JavaScript Object Notation):** A lightweight, human-readable data format used for request bodies and response payloads.
- **HTTP Methods:**
  - `GET`: Safe, idempotent read operations. Never alters server state.
  - `POST`: Creates a new resource (e.g., submitting a new clinical assessment).
- **HTTP Status Codes:**
  - `200 OK`: Request succeeded.
  - `201 Created`: Resource was created and persisted successfully.
  - `400 Bad Request`: Validation failure (e.g., payload exceeds length limit or missing required input).
  - `404 Not Found`: Target resource does not exist (e.g., unknown Reference ID).
  - `500 Internal Server Error`: Unhandled server exception.
  - `503 Service Unavailable`: Dependent downstream provider not configured or unreachable (e.g., Google Places without API key).

---

## 2. Standard Envelope Formats

All MediSense API endpoints wrap responses in a standardized generic envelope: `ApiResponse<T>`.

### 2.1 Success Envelope Structure
```json
{
  "success": true,
  "data": { ... },
  "error": null,
  "timestamp": "2026-10-19T11:35:14.913218Z"
}
```

### 2.2 Error Envelope Structure
```json
{
  "success": false,
  "data": null,
  "error": {
    "code": "VALIDATION_FAILED",
    "message": "Reported symptom narrative must not exceed 2000 characters",
    "timestamp": "2026-10-19T11:35:14.913218Z",
    "fieldErrors": {
      "reportedText": "Reported symptom narrative must not exceed 2000 characters"
    }
  },
  "timestamp": "2026-10-19T11:35:14.913218Z"
}
```

Relevant source files:
- Envelopes: `com.medisense.dto.ApiResponse<T>`, `com.medisense.dto.ErrorDetails`
- Global Exception Handler: `com.medisense.exception.GlobalExceptionHandler`

---

## 3. Implemented REST Endpoints

### 3.1 Create Clinical Assessment
- **Path:** `/api/v1/assessments`
- **Method:** `POST`
- **Purpose:** Ingests user-reported symptoms, triggers safety triage rules, invokes Gemini (`gemini-3.8-flash`) if non-emergency, associates MedlinePlus/NHS authoritative sources, and persists the assessment in MySQL.
- **Content-Type:** `application/json`
- **Controller File:** `backend/src/main/java/com/medisense/controller/AssessmentController.java`
- **Service File:** `backend/src/main/java/com/medisense/service/AssessmentService.java`
- **Security:** Public / Unauthenticated; client IP address is hashed using SHA-256 for audit logging.

#### Request DTO: `AssessmentRequestDto`
| Field Name | Type | Required? | Validation Constraints | Description |
| :--- | :--- | :---: | :--- | :--- |
| `reportedText` | `String` | Optional* | Max 2000 characters | Narrative text entered by user |
| `symptoms` | `List<String>`| Optional* | List of symptom names | Selected symptoms list |
| `onsetDuration`| `String` | Optional | Max 50 characters (Default: `"1–3 days"`) | Duration of symptoms |
| `severity` | `String` | Optional | Max 30 characters (Default: `"Moderate"`) | Patient-selected severity |

*\*Validation Note: At least one of `reportedText` or `symptoms` must be provided (enforced via `hasAnyInput()` validation check).*

#### Synthetic Request Example:
```json
{
  "reportedText": "Mild tension headache for two days with light sensitivity",
  "symptoms": ["Headache"],
  "onsetDuration": "1–3 days",
  "severity": "Mild"
}
```

#### Response DTO: `AssessmentResponseDto`
```json
{
  "success": true,
  "data": {
    "id": 36,
    "referenceId": "MS-20261019-PJRGX",
    "reportedText": "Mild tension headache for two days with light sensitivity",
    "onsetDuration": "1-3 days",
    "severity": "Mild",
    "predictionStatus": "PREDICTED",
    "possibleCondition": "Tension Headache",
    "modelVersion": "gemini-3.8-flash",
    "triage": {
      "level": "LOW",
      "levelLabel": "LOW",
      "title": "General supportive self-care",
      "explanation": "Your reported symptoms (headache) suggest a mild, self-limiting presentation...",
      "emergency": false
    },
    "symptoms": ["Headache"],
    "whatYouCanDo": [
      "Rest in a quiet, dark room.",
      "Apply a cool compress to your forehead.",
      "Ensure regular hydration and avoid known triggers such as skipping meals and excessive screen time."
    ],
    "possibleConditions": [
      {
        "name": "Tension Headache",
        "probabilityCategory": "POSSIBLE",
        "rationale": "Reported mild headache over a multi-day duration aligns with characteristics of common primary tension headaches.",
        "supportingSources": ["Headache Overview"]
      }
    ],
    "guidance": [
      {
        "recommendation": "Rest in a quiet, dark room.",
        "purpose": "Helps reduce external stimuli, which can alleviate headache pain and sensitivity to light.",
        "supportingSources": [
          {
            "id": "headache",
            "title": "Headache Overview",
            "publisher": "U.S. National Library of Medicine / National Institutes of Health",
            "url": "https://medlineplus.gov/headache.html"
          }
        ]
      }
    ],
    "redFlags": [
      "Sudden thunderclap headache reaching maximum severity in seconds",
      "Headache with stiff neck and high fever"
    ],
    "recommendedCareLevel": "SELF_CARE",
    "limitations": "This assessment is for educational guidance only and does not constitute a medical diagnosis or treatment plan.",
    "modelName": "gemini-3.8-flash"
  }
}
```

#### Status Codes:
- `201 Created`: Assessment evaluated, synthesized, and persisted successfully.
- `400 Bad Request`: Empty input, narrative exceeds 2000 chars, or invalid JSON syntax.
- `500 Internal Server Error`: Server failure or database persistence error.

---

### 3.2 Retrieve Assessment by Reference ID
- **Path:** `/api/v1/assessments/reference/{referenceId}`
- **Method:** `GET`
- **Purpose:** Fetches a previously completed assessment and its associated guidance, symptoms, and citations using the public reference identifier.
- **Path Parameter:** `referenceId` (e.g., `MS-20261019-PJRGX`)
- **Status Codes:**
  - `200 OK`: Assessment retrieved successfully.
  - `404 Not Found`: No assessment matching the reference ID was found.

---

### 3.3 Retrieve Assessment by Database ID
- **Path:** `/api/v1/assessments/{id}`
- **Method:** `GET`
- **Purpose:** Internal lookup by numeric database primary key.
- **Path Parameter:** `id` (e.g., `36`)
- **Status Codes:**
  - `200 OK`: Retrieved successfully.
  - `404 Not Found`: ID does not exist.

---

### 3.4 Paginated Assessment History
- **Path:** `/api/v1/assessments?page={page}&size={size}`
- **Method:** `GET`
- **Query Parameters:**
  - `page`: Page index (Default: `0`)
  - `size`: Records per page (Default: `10`)
- **Status Codes:** `200 OK`

---

### 3.5 System Health & Component Status
- **Path:** `/api/v1/health`
- **Method:** `GET`
- **Purpose:** Verifies operational readiness of MySQL connection pool, Gemini model configuration, Medical Knowledge Base topics, and Places provider.
- **Response Structure:**
```json
{
  "success": true,
  "data": {
    "status": "UP",
    "database": "HEALTHY",
    "placesProvider": "NOT_CONFIGURED",
    "modelService": "CONFIGURED (gemini-3.8-flash)",
    "knowledgeBase": "ACTIVE (14 Curated Topics)",
    "timestamp": "2026-10-19T11:35:14.913218Z"
  }
}
```

---

### 3.6 Nearby Hospitals Discovery
- **Path:** `/api/v1/hospitals/nearby`
- **Method:** `GET`
- **Query Parameters:**
  - `lat` / `latitude`: User latitude (e.g., `12.9716`)
  - `lng` / `longitude`: User longitude (e.g., `77.5946`)
  - `radiusMeters` / `radius`: Search radius (Default: `5000`)
  - `query`: Optional hospital keyword
- **Status Codes:**
  - `200 OK`: List of nearby hospitals returned.
  - `503 Service Unavailable`: If `GOOGLE_PLACES_API_KEY` is not configured.

---

### 3.7 Hospital Details by Place ID
- **Path:** `/api/v1/hospitals/{placeId}`
- **Method:** `GET`
- **Status Codes:** `200 OK` or `503 Service Unavailable`

---

### 3.8 Hospital Service Health
- **Path:** `/api/v1/hospitals/health`
- **Method:** `GET`
- **Response:**
```json
{
  "success": true,
  "data": {
    "provider": "GooglePlacesHospitalService",
    "configured": false,
    "status": "UNCONFIGURED"
  }
}
```

---

## 4. End-to-End Network Hop Architecture

Evaluators often ask: *"When the user clicks submit, where does the request go?"*

```
[Browser / React]
      │
      │ 1. HTTP POST /api/v1/assessments (JSON payload)
      ▼
[Spring Boot 8080] ─── 2. Parameterized SQL SELECT / INSERT ───► [MySQL 3307 Docker]
      │                                                                   │
      │ 3. HTTPS REST Call (Google AI Studio API)                         │
      ▼                                                                   │
[Google Gemini API]                                                       │
      │                                                                   │
      │ 4. Structured JSON response (Differential + Guidance)             │
      ▼                                                                   │
[Spring Boot 8080] ─── 5. Insert symptoms, guidance, audit, meta ─────────┘
      │
      │ 6. HTTP 201 CREATED (ApiResponse<AssessmentResponseDto>)
      ▼
[Browser / React Results Page]
```

---

## 5. Inspecting Requests in Chrome DevTools (Step-by-Step)

To prove live API interaction during an evaluation:
1. Open Google Chrome and go to `http://127.0.0.1:5173`.
2. Press **F12** (or Right-Click &rarr; **Inspect**) to open Chrome DevTools.
3. Click on the **Network** tab in the top bar.
4. Filter by **Fetch/XHR**.
5. Fill in the assessment form on the website and click **"Generate Assessment"**.
6. Observe the incoming network request:
   - **Name:** `assessments`
   - **Status:** `201 Created`
   - **Type:** `fetch`
   - **Time:** ~3 to 6 seconds (reflecting real Gemini model inference)
7. Click on the `assessments` row:
   - **Headers Tab:** Shows `Request URL: http://localhost:8080/api/v1/assessments`, `Method: POST`.
   - **Payload Tab:** Shows the JSON body sent from the React form.
   - **Response Tab:** Shows the complete `ApiResponse` containing the generated differential and citations.

---

## 6. How to Verify Real Gemini AI vs Fallback / Circuit Breaker

| Characteristic | Live Gemini Call | Deterministic Fallback | Emergency Circuit Breaker |
| :--- | :--- | :--- | :--- |
| **Response Latency** | 3,000ms – 6,500ms | < 50ms | < 15ms |
| **`modelVersion` Field** | `gemini-3.8-flash` | `RULE_BASED_FALLBACK` | `CIRCUIT_BREAKER_EMERGENCY` |
| **`ai_assessment_metadata`** | Row inserted with prompt & completion token counts | Row inserted with `status = 'FALLBACK'` | Bypassed entirely (no tokens consumed) |
| **Rationale & Guidance** | Synthesized dynamically based on patient description | Predefined static topic text | Immediate emergency call to action (911/112) |
