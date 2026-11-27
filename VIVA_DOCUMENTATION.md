# MediSense – Health Guidance & Triage Platform
## Comprehensive Viva & Academic Presentation Documentation

---

# 1. Project Overview & Quick Elevator Pitches

**Project Title:** MediSense – Health Guidance & Clinical Triage Platform  
**Academic Domain:** Full-Stack Software Engineering, Healthcare AI Integration, Relational Database Engineering, Applied API Security  
**Problem Solved:** When people feel unwell, searching symptoms online often leads to extreme anxiety ("cyberchondria") due to alarmist and unverified search results.  
**Why it was created:** To provide structured, source-grounded health guidance without speculative diagnoses, fabricated certainty, or hardcoded fake data.  
**Target Audience:** Individuals seeking clarity on their symptoms before deciding whether to visit an emergency department, primary care clinic, or manage with supportive home care.  
**Key Innovations:**
1. **Source-Grounded Medical Evidence:** Retrieves clinical references from accredited authorities (**MedlinePlus**, **NHS UK**, **WHO**) with URLs and review dates.
2. **Google Gemini AI Integration:** Leverages Google's official Gemini API with structured JSON schemas and strict token budgets.
3. **Decoupled Emergency Circuit-Breaker:** Physiological red flags (e.g. chest pain with breathing difficulty) immediately trigger emergency triage (112 / 911 directives) independently of Gemini.
4. **Transparent Provenance Tracking:** Complete database provenance tracking in MySQL 8 via Spring JDBC and Flyway migrations.

### 30-Second Elevator Pitch (For Examiner / Professor)
> "Good morning, Professor. My project is MediSense, an educational health guidance and clinical triage platform. It addresses the cyberchondria caused by alarmist online search algorithms by integrating the official Google Gemini API with authoritative public medical knowledge from MedlinePlus, the NHS, and WHO. Crucially, the system decouples emergency safety from AI: our rule-based Triage Engine runs first and immediately triggers emergency protocols whenever physiological red flags like chest pain or breathing distress are detected. The application is built with React 19 on the frontend and Spring Boot 3 on the backend using Spring JDBC and `JdbcTemplate` for high-performance parameterized SQL. Database schema evolution is managed via Flyway across 8 normalized tables and 14 curated clinical topics. The entire architecture is covered by 38 automated backend tests and live Google Places integration."

### 1-Minute Comprehensive Pitch
> "MediSense is an end-to-end full-stack healthcare platform engineered to bridge symptom uncertainty and accredited medical care with patient-first transparency.
>
> On the frontend, patients articulate their symptoms through natural language text, browser-native speech recognition, or structured clinical indicators. When submitted, our Spring Boot 3 REST API validates the payload and immediately evaluates clinical safety rules using our independent `TriageEngine`. Even if an AI model predicts a benign outcome, recognized red flags like chest pain or severe shortness of breath unconditionally trigger an emergency override with 112/911 ambulance directives.
>
> Concurrently, our `MedicalKnowledgeService` retrieves relevant evidence from authoritative public sources like MedlinePlus, NHS Health A to Z, and the World Health Organization. This grounded context is passed to the Google Gemini API with a strict JSON schema to generate educational considerations, supportive self-care, and escalation triggers—strictly rejecting arbitrary confidence percentages. 
>
> The entire assessment, its supporting medical sources, and AI metadata are persisted in MySQL using Spring JDBC. Patients can view their source-backed recommendations, inspect genuine medical literature links, reload past assessments by reference ID, or discover real nearby accredited hospitals using the Google Places API."

---

# 2. System Architecture & End-to-End Data Flow

```
[ React 19 Frontend (Vite) ]
       │
       ▼  HTTP POST /api/v1/assessments
[ Spring Boot 3 REST API: AssessmentController ]
       │
       ▼
[ AssessmentService (Orchestrator) ]
       ├── Step 1: TriageEngine (Evaluates red flags BEFORE AI)
       │           └── If chest_pain + shortness_of_breath -> EMERGENCY_OVERRIDE
       │
       ├── Step 2: MedicalKnowledgeService
       │           └── Queries MySQL for MedlinePlus / NHS / WHO topics & evidence
       │
       ├── Step 3: GeminiAssessmentService
       │           └── Calls Google Gemini API (gemini-1.5-flash) with structured schema
       │           └── If key missing / timeout / 429 -> Fallback to curated knowledge
       │
       └── Step 4: JdbcAssessmentRepository & JdbcMedicalKnowledgeRepository
                   └── Persists assessment, symptoms, guidance, sources, & AI metadata
```

---

# 3. Four Core Technical Pillars

### Pillar 1: Google Gemini API Integration (`GeminiAssessmentService.java`)
- **Official REST Integration:** Connects to `https://generativelanguage.googleapis.com/v1beta/models/{model}:generateContent?key={apiKey}`.
- **Structured JSON Mode:** Enforces `responseMimeType: "application/json"` with schema properties: `assessmentStatus`, `symptomSummary`, `possibleConditions`, `guidance`, `redFlags`, `recommendedCareLevel`, and `limitations`.
- **Fault Tolerance:** Catches 401/403 authentication errors, 429 quota exhaustion, read timeouts (`GEMINI_TIMEOUT_MS`), and malformed JSON.
- **Safety Fallback:** If the API key is missing or the service is unreachable, it never invents AI responses; it returns an honest `PREDICTION_UNAVAILABLE` or `ASSESSMENT_INCOMPLETE` status with safe knowledge-base recommendations.

### Pillar 2: Authoritative Medical Knowledge Sources
- **Curated Authorities:**
  - **MedlinePlus** (U.S. National Library of Medicine): U.S. government public domain work.
  - **NHS Health A to Z** (National Health Service England): Open Government Licence (OGL v3.0).
  - **WHO Health Topics** (World Health Organization): Open access educational guidance.
- **Traceable Provenance:** Every recommendation stored in `assessment_guidance` is linked to its `supporting_source_title`, `supporting_source_url`, `purpose`, and `warning_or_limitation`.
- **UI Evidence Provenance Card:** The React Results page renders verified clickable badges linking directly to MedlinePlus, NHS, or WHO articles.

### Pillar 3: Decoupled Emergency Triage Safety (`TriageEngine.java`)
- **The Problem:** Machine learning models are probabilistic. If an ML model associates chest pain with indigestion, relying on it could cost a patient their life.
- **The Solution:** A deterministic rule-based circuit breaker that runs **prior to and independently of** Gemini.
- **Critical Rules:**
  - Solitary red flags (e.g. chest pain, breathing difficulty, slurred speech) trigger urgent/emergency triage.
  - Combined red flags (`chest_pain` + `shortness_of_breath`) unconditionally trigger `EMERGENCY_OVERRIDE`.
  - Gemini's output is **never** permitted to downgrade an emergency classification.
  - Subword safety: Checks prevent false positives (e.g. benign "cough" does not trigger "coughing blood").

### Pillar 4: High-Performance Database Persistence & Migrations
- **Spring JDBC & `JdbcTemplate`:** Direct SQL parameterization without Hibernate/JPA overhead, eliminating lazy-loading errors and the N+1 problem.
- **Flyway Migrations:** Two automated, repeatable migrations:
  - `V1__initial_schema.sql`: Base assessment, symptom, guidance, and audit tables.
  - `V2__medical_knowledge_and_provenance.sql`: Source tables, clinical topics, provenance join table, AI metadata, and schema extensions.

---

# 4. Database Schema Details (8 Normalized Tables)

| Table | Purpose | Key Columns |
|---|---|---|
| `assessment` | Root intake & triage outcome | `id`, `reference_id`, `reported_text`, `severity`, `triage_level`, `ai_status`, `ai_model_name`, `recommended_care_level` |
| `assessment_symptom` | Normalized reported symptoms | `id`, `assessment_id` (FK), `symptom_name`, `symptom_code` |
| `assessment_guidance` | Actionable recommendations | `id`, `assessment_id` (FK), `guidance_text`, `purpose`, `supporting_source_title`, `supporting_source_url` |
| `assessment_audit` | Technical telemetry & latency | `id`, `reference_id`, `duration_ms`, `status`, `client_ip_hash` (SHA-256) |
| `medical_source` | Accredited medical publishers | `id`, `source_name`, `organization_name`, `base_url`, `licensing_terms` |
| `medical_knowledge_topic`| Curated clinical evidence | `id`, `source_id` (FK), `topic_title`, `symptom_keywords`, `summary_text`, `review_date` |
| `assessment_source_provenance`| Join table for assessment citations | `id`, `assessment_id` (FK), `topic_id` (FK), `relevance_score` |
| `ai_assessment_metadata` | AI execution metrics | `id`, `assessment_id` (FK), `model_name`, `prompt_tokens`, `candidate_tokens`, `latency_ms` |

---

# 5. Top Viva Questions & Model Answers

### Q1: Why did you choose Google Gemini instead of OpenAI or a local model?
**Answer:** Google Gemini provides official support for structured JSON schema outputs (`responseMimeType: "application/json"`), high-speed low-latency inference (`gemini-1.5-flash`), generous token windows, and straightforward REST API integration. Furthermore, our architecture is decoupled: `GeminiAssessmentService` encapsulates all model communication, meaning alternative models or local LLMs can be substituted by implementing the same service contract.

### Q2: Why does your application reject arbitrary confidence percentages?
**Answer:** In medical and clinical software, presenting arbitrary probabilities (e.g. "87% chance of Bronchitis") without a calibrated epidemiological model is dangerous and misleading ("pseudo-precision"). Unless a model is clinically calibrated against gold-standard patient cohort datasets, displaying confidence percentages creates false certainty. We present possible conditions strictly as conversational possibilities for patients to explore with a licensed physician.

### Q3: What happens if the Gemini API key is missing, expired, or rate-limited?
**Answer:** The system catches HTTP 401/403 (Authentication failure), HTTP 429 (Quota exceeded), or connection timeouts. Instead of failing or fabricating an AI response, it logs the error safely (without printing secrets), sets `assessmentStatus` to `PREDICTION_UNAVAILABLE` or `ASSESSMENT_INCOMPLETE`, and serves safe, source-grounded guidance directly from our verified MedlinePlus and NHS knowledge base.

### Q4: How does your application protect against SQL Injection?
**Answer:** We exclusively use Spring JDBC `JdbcTemplate` with parameterized queries (`PreparedStatement` placeholders `?`). Every variable is strongly typed and escaped by the MySQL JDBC driver, preventing user inputs from ever altering SQL syntax.

### Q5: Why is TriageEngine decoupled from Gemini?
**Answer:** Generative AI models are non-deterministic and can suffer from hallucinations or bias. If a patient experiencing a myocardial infarction (heart attack) reports mild symptoms alongside chest compression, an LLM might misclassify it as gastroesophageal reflux. Our rule-based `TriageEngine` operates as an unconditional safety circuit-breaker: it detects critical red flags and mandates emergency care before the AI is even queried, ensuring patient safety is never compromised.

### Q6: What are the licensing terms of the medical sources you integrated?
**Answer:**
- **MedlinePlus:** Produced by the U.S. National Library of Medicine (NIH), public domain in the U.S., allowing linking and excerpts with attribution.
- **NHS England:** Licensed under the Open Government Licence (OGL v3.0), permitting educational and public guidance reuse with attribution.
- **WHO:** Accessible under Creative Commons or WHO Open Access for non-commercial educational guidance.

### Q7: How did you verify the application?
**Answer:**
1. **38 Automated Backend Tests:** Executed via Maven (`mvn test`) using an in-memory H2 database, covering triage red-flag combinations, subword matching, Gemini JSON parsing, rate limiting, and MySQL persistence.
2. **Frontend Production Build:** Verified using Vite (`npm run build`), generating clean production assets with zero syntax errors.
3. **End-to-End API Verification:** Verified live using cURL against MySQL 8.0 on Docker, testing `/api/v1/health`, assessment submission, reference retrieval, and emergency override triggers.
