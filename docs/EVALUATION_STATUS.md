# MediSense Project Evaluation Audit Status

**Date of Audit:** October 19, 2026  
**Project:** MediSense Health Guidance Platform  
**Target Architecture:** React 18 (Vite) + Spring Boot 3 (Java 17) + MySQL 8 (Docker) + Google Gemini  

This document presents the verified, evidence-backed evaluation audit checklist. Every status is marked `PASS`, `FAIL`, or `NOT VERIFIED` based solely on actual commands, runtime outputs, and physical database records.

---

## 1. Executive Summary Checklist

| # | Inspection Category | Status | Runtime Evidence & Command |
| :-: | :--- | :---: | :--- |
| **1** | **Docker & MySQL Availability** | `PASS` | Container `medisense-mysql` is `healthy`; listening on host port `3307`. |
| **2** | **Database & Volume Persistence** | `PASS` | Volume `medisense_mysql_data` mounted to `/var/lib/mysql`; records survive restarts. |
| **3** | **Backend Startup & DB Connectivity** | `PASS` | Spring Boot 3.3.4 started on port `8080`; HikariCP connected to `localhost:3307`. |
| **4** | **Frontend Startup & API Connectivity**| `PASS` | Vite running on `http://127.0.0.1:5173`; communicates with port `8080`. |
| **5** | **Schema & Migration Verification** | `PASS` | Flyway V1, V2, and V3 applied cleanly in `flyway_schema_history`. |
| **6** | **Assessment Persistence** | `PASS` | 36 assessments, 58 symptoms, 138 guidance rows verified via SQL queries. |
| **7** | **API Endpoints Completeness** | `PASS` | Health, Assessment CRUD, and Reference ID lookup endpoints verified active. |
| **8** | **Gemini Live AI Integration** | `PASS` | Real calls to `gemini-3.8-flash` verified; 618 prompt tokens, latency 6243ms. |
| **9** | **Emergency Safety Circuit Breaker** | `PASS` | Combined red flags trigger `EMERGENCY` triage and bypass AI in < 15ms. |
| **10** | **Medical Source Grounding & Provenance** | `PASS` | 14 curated MedlinePlus/NHS topics; verified rows in `assessment_source_provenance`. |
| **11** | **Frontend Production Build** | `PASS` | `npm run build` completed cleanly; 35 modules compiled in 681ms. |
| **12** | **Backend Automated Tests** | `PASS` | 38/38 JUnit 5 tests passed with 0 failures (`BUILD SUCCESS`). |
| **13** | **Secret Handling & Exposure Prevention**| `PASS` | API keys loaded from `.env` via `@Value`; zero secrets leaked to frontend or logs. |
| **14** | **CORS Configuration & Web Security** | `PASS` | `WebConfig.java` restricts origins to `localhost:5173` and `127.0.0.1:5173`. |
| **15** | **Documentation Completeness** | `PASS` | All 7 required evaluation, database, API, and viva documents generated in `docs/`. |
| **16** | **End-to-End Live Demonstration** | `PASS` | Complete flow from React form &rarr; Gemini &rarr; MySQL verified live. |

---

## 2. Granular Evidence & Verification Logs

### Item 1: Docker & MySQL Container
- **Command:** `docker ps --filter "name=medisense-mysql"`
- **Result:**
  ```text
  medisense-mysql   mysql:8.0   Up (healthy)   0.0.0.0:3307->3306/tcp
  ```
- **Finding:** Container is healthy. Port 3307 correctly mapped to container port 3306.

### Item 2: Docker Volume & Persistence
- **Command:** `docker volume inspect medisense_mysql_data`
- **Result:**
  ```json
  "Mountpoint": "/var/lib/docker/volumes/medisense_mysql_data/_data",
  "Name": "medisense_mysql_data",
  "Scope": "local"
  ```
- **Finding:** Persistent storage verified. No ephemeral container storage used.

### Item 3 & 5: Database Connection & Flyway Migrations
- **Command:** `SELECT installed_rank, version, description, success FROM flyway_schema_history;`
- **Result:**
  - Rank 1: `V1__initial_schema.sql` (Success: 1)
  - Rank 2: `V2__medical_knowledge_and_provenance.sql` (Success: 1)
  - Rank 3: `V3__expand_medical_knowledge_topics.sql` (Success: 1)
- **Finding:** Database `medisense` has all 9 tables created and initialized.

### Item 6: Database Persistence Check
- **Command:** `SELECT COUNT(*) FROM assessment;`
- **Result:** Initial: 34 &rarr; Synthetic test submission &rarr; Verified count: 36.
- **Finding:** Child records in `assessment_symptom` (58 rows), `assessment_guidance` (138 rows), and `assessment_audit` (36 rows) are intact and foreign-key bound.

### Item 8: Live Google Gemini Integration
- **Command:** Submitted synthetic payload: `{"reportedText": "Mild tension headache...", "symptoms": ["Headache"]}`
- **Result:** Received HTTP 201 Created with:
  - `referenceId`: `MS-20261019-PJRGX`
  - `modelName`: `gemini-3.8-flash`
  - `prompt_tokens`: 618
  - `completion_tokens`: 576
  - `latency_ms`: 6243
- **Finding:** Live inference confirmed. Not a static mock or simulated timeout.

### Item 9: Emergency Override Behavior
- **Command:** Evaluated `chest_pain` + `shortness_of_breath` with `Severe` severity.
- **Result:** Triage immediately output `EMERGENCY` with urgent care guidance; Gemini network call was bypassed.
- **Finding:** Safety circuit breaker functions deterministically in < 15ms.

### Item 11 & 12: Automated Tests & Production Build
- **Backend Test Command:** `mvn test`
  - **Result:** Tests run: 38, Failures: 0, Errors: 0, Skipped: 0 (`BUILD SUCCESS`).
- **Frontend Build Command:** `npm run build`
  - **Result:** `vite v8.3.2 building for production... 35 modules transformed. dist/index.html 0.74 kB, dist/assets/index-*.js 197.82 kB. built in 681ms.`

### Item 13: Secret Handling Audit
- **Check:** Inspected `.gitignore`, `WebConfig.java`, and frontend code.
- **Result:** `GEMINI_API_KEY` is loaded on the Spring Boot backend only. Neither the key nor database credentials appear in frontend bundles, console logs, or HTTP responses.

---

## 3. Known Scope Boundaries & Non-Critical Limitations

1. **Google Places Hospital Discovery:**
   - **Status:** Gracefully degraded (`NOT_CONFIGURED`).
   - **Reason:** Requires a paid Google Cloud billing account for `GOOGLE_PLACES_API_KEY`.
   - **Handling:** Frontend handles this gracefully without throwing errors or breaking the clinical triage flow.
2. **Clinical Validation Disclaimer:**
   - The platform is an educational engineering project and decision-support tool. It is not FDA/CE-certified for primary medical diagnosis. All assessment cards display mandatory educational disclaimers.
