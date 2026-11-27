# MediSense System Architecture & Complete Assessment Data Flow

This document provides the definitive architectural blueprint and execution flow analysis of the **MediSense Health Guidance Platform**.

---

## 1. High-Level System Architecture Diagram

```mermaid
graph TD
    subgraph Client Workstation ["User Workstation (Browser)"]
        UI["React 18 SPA (Vite)"]
        CTX["AppContext (Global State)"]
        API_JS["api.js (Fetch Service)"]
        UI --> CTX
        UI --> API_JS
    end

    subgraph Host Network ["Windows Host (Port 8080)"]
        CTRL["AssessmentController"]
        VAL["Jakarta Validation (@Valid)"]
        ASRV["AssessmentService (Orchestrator)"]
        TENG["TriageEngine (Deterministic Safety)"]
        KSRV["MedicalKnowledgeService"]
        GSRV["GeminiAssessmentService"]
        AUD["AuditService"]
        EXC["GlobalExceptionHandler"]

        API_JS -->|HTTP POST JSON| CTRL
        CTRL --> VAL
        CTRL --> ASRV
        ASRV --> TENG
        ASRV --> KSRV
        ASRV --> GSRV
        ASRV --> AUD
        CTRL -.->|On Error| EXC
    end

    subgraph Cloud AI ["Google Cloud (HTTPS Port 443)"]
        GEMINI["Google Gemini API (gemini-3.8-flash)"]
        GSRV -->|HTTPS REST Request| GEMINI
        GEMINI -->|Structured JSON Output| GSRV
    end

    subgraph Docker Container ["Docker: medisense-mysql (Port 3307 -> 3306)"]
        REPO["JdbcAssessmentRepository (JdbcTemplate)"]
        KREPO["JdbcMedicalKnowledgeRepository"]
        AREPO["JdbcAuditRepository"]
        VOL[("Persistent Volume: medisense_mysql_data")]

        ASRV --> REPO
        KSRV --> KREPO
        AUD --> AREPO
        REPO --> VOL
        KREPO --> VOL
        AREPO --> VOL
    end
```

---

## 2. Complete Assessment Execution Flowchart

```mermaid
sequenceDiagram
    autonumber
    actor User as Patient / User
    participant Browser as React Frontend (Vite)
    participant Controller as AssessmentController
    participant Service as AssessmentService
    participant Triage as TriageEngine
    participant Knowledge as MedicalKnowledgeService
    participant Gemini as GeminiAssessmentService
    participant DB as JdbcAssessmentRepository (MySQL)

    User->>Browser: Enters symptoms, narrative, severity, duration
    Browser->>Browser: Validates non-empty input
    Browser->>Controller: POST /api/v1/assessments
    Note over Controller: Validates @Valid constraints (Max 2000 chars)
    Controller->>Service: createAssessment(request, clientIp)
    
    Service->>Triage: evaluate(symptoms, reportedText, severity)
    Note over Triage: Checks combinations of Red Flags (Chest pain, Dyspnea, Stroke)
    
    alt Emergency Red Flag Detected
        Triage-->>Service: Returns EMERGENCY triage level
        Note over Service: EMERGENCY CIRCUIT BREAKER ACTIVATED<br/>Bypasses Google Gemini completely (<15ms)
        Service->>Knowledge: matchRelevantTopics(symptoms)
        Knowledge-->>Service: Emergency guidance topics
    else Non-Emergency Symptom Presentation
        Triage-->>Service: Returns LOW / MODERATE / HIGH_URGENT
        Service->>Knowledge: matchRelevantTopics(symptoms)
        Knowledge-->>Service: Curated clinical topics (MedlinePlus/NHS)
        Service->>Gemini: generateAssessment(request, triage, topics)
        Gemini->>Gemini: Injects prompt + JSON Schema + Grounding context
        Gemini-->>Service: Structured JSON (differential, guidance, citations)
    end

    Service->>DB: saveAssessment(assessment) [BEGIN TRANSACTION]
    DB->>DB: INSERT INTO assessment (Master record)
    DB->>DB: INSERT INTO assessment_symptom (1:N)
    DB->>DB: INSERT INTO assessment_guidance (1:N)
    DB->>DB: INSERT INTO assessment_source_provenance (1:N)
    DB->>DB: INSERT INTO ai_assessment_metadata (Tokens, latency)
    DB->>DB: INSERT INTO assessment_audit (Audit event)
    DB-->>Service: Saved assessment with Reference ID
    Service-->>Controller: AssessmentResponseDto
    Controller-->>Browser: HTTP 201 CREATED (ApiResponse)
    Browser->>User: Renders Results Page with Triage badge & Citations
```

---

## 3. Component Responsibilities & Important Source Files

### 3.1 Frontend Presentation Tier (`medisense-react/`)
- **`src/pages/AssessmentPage.jsx`**: Form container for symptom selection, free-text narrative input, severity slider, and onset duration dropdown. Handles client-side validation and transition to results.
- **`src/pages/ResultsPage.jsx`**: Displays triage tier badge (color-coded), differential diagnosis cards, "What You Can Do" guidance, red-flag emergency warnings, clickable MedlinePlus citations, and nearby hospital discovery recommendations.
- **`src/services/api.js`**: Centralized HTTP client wrapper. Resolves backend origin (`http://localhost:8080/api/v1`), sets request headers, parses envelopes, and handles network degradation.
- **`src/context/AppContext.jsx`**: React Context provider storing the currently active assessment session in client memory.

### 3.2 Backend Controller Tier (`backend/src/main/java/com/medisense/controller/`)
- **`AssessmentController.java`**:
  - `createAssessment(@Valid @RequestBody AssessmentRequestDto, HttpServletRequest)`: Ingests new assessments, extracts client IP, and delegates to service layer.
  - `getAssessmentByReferenceId(@PathVariable String referenceId)`: Public REST endpoint for retrieving historical assessments without exposing internal database IDs.
  - `getAssessmentById(@PathVariable Long id)`: Internal database ID lookup.
- **`HealthController.java`**:
  - `checkHealth()`: Queries `SELECT 1` against MySQL, tests Gemini model configuration, counts curated topics, and returns composite health status.
- **`HospitalController.java`**:
  - Discovers nearby care facilities via `GooglePlacesHospitalService`.

### 3.3 Backend Service Tier (`backend/src/main/java/com/medisense/service/`)
- **`AssessmentService.java`**: The core orchestrator. Coordinates triage evaluation, topic matching, AI invocation, reference ID generation (`MS-YYYYMMDD-XXXXX`), and transaction persistence.
- **`TriageEngine.java`**: The deterministic clinical safety engine. Evaluates symptom severity, duration, and red-flag rules. Sets triage categories: `EMERGENCY`, `HIGH_URGENT`, `MODERATE`, `LOW`. Generates symptom-tailored explanations.
- **`GeminiAssessmentService.java`**: Encapsulates external LLM communication. Constructs JSON prompts with strict schema constraints, calls `gemini-3.8-flash`, measures latency and token usage, and falls back to deterministic guidance if the API is unreachable.
- **`MedicalKnowledgeService.java`**: Matches user symptoms against curated knowledge topics (`headache`, `fever`, `chest_pain`, etc.) and extracts grounded summaries for LLM context.
- **`AuditService.java`**: Computes SHA-256 hashes of client IP addresses and writes non-repudiable audit logs.

### 3.4 Data Access Tier (`backend/src/main/java/com/medisense/repository/`)
- **`JdbcAssessmentRepository.java`**: Performs atomic, parameterized SQL writes across `assessment`, `assessment_symptom`, `assessment_guidance`, `assessment_source_provenance`, and `ai_assessment_metadata`.
- **`JdbcMedicalKnowledgeRepository.java`**: Loads pre-seeded medical topics and sources from MySQL.
- **`JdbcAuditRepository.java`**: Inserts audit trail records into `assessment_audit`.

---

## 4. Grounding & Citation Mechanics

Evaluators frequently ask: *"How do you prove the AI didn't invent the citations?"*

1. **Database-Seeded Grounding:** When a user reports "Headache", `MedicalKnowledgeService` queries table `medical_knowledge_topic` where `topic_code = 'headache'`.
2. **Context Injection:** Spring Boot injects the official topic summary into Gemini's system prompt:
   ```text
   GROUNDING MEDICAL TOPIC:
   Title: Headache Overview
   Publisher: U.S. National Library of Medicine / National Institutes of Health
   Canonical URL: https://medlineplus.gov/headache.html
   Summary: Primary headaches include tension and migraine...
   ```
3. **Structured Binding:** Gemini is constrained by JSON schema to bind each recommendation to the supporting source title.
4. **Provenance Persistence:** Upon receiving the response, `JdbcAssessmentRepository` inserts a foreign-keyed row into `assessment_source_provenance` recording the exact URL (`https://medlineplus.gov/headache.html`) and relevance score.

---

## 5. Emergency Circuit Breaker Design Pattern

```
[Incoming Request]
        │
        ▼
[TriageEngine.evaluate()] ── Red Flag Found? (e.g. Chest pain + Dyspnea)
        │
       YES ──────────────────────────────────────────────┐
        │                                                │
        ▼                                                ▼
[Bypass Gemini AI Entirely]                  [Call Gemini Assessment API]
(Latency < 15ms)                                (Latency ~3.5s - 6s)
        │                                                │
        ▼                                                ▼
[Direct SQL Insert: EMERGENCY]              [Structured Differential & Self-Care]
        │                                                │
        └───────────────────────┬────────────────────────┘
                                │
                                ▼
                   [Return 201 to Frontend]
```

This ensures that under zero circumstances does an emergency patient wait for an LLM response or receive unvetted AI output.
