# MediSense — AI-Powered Health Guidance & Clinical Triage Platform

A production-grade, educational full-stack healthcare triage and guidance platform. MediSense combines **Google Gemini AI**, evidence-based medical knowledge from accredited sources (**MedlinePlus**, **NHS UK**, **WHO**), an **independent physiological emergency triage circuit-breaker**, and **real-time healthcare facility discovery** via **OpenStreetMap** — engineered with Spring Boot 3, React 19, and MySQL.

![MediSense Screenshot](screen.png)

[![Backend Tests](https://img.shields.io/badge/JUnit5%20Tests-53%20Passing-brightgreen)]()
[![Java](https://img.shields.io/badge/Java-17%20LTS-orange)]()
[![Spring Boot](https://img.shields.io/badge/Spring%20Boot-3.3.4-brightgreen)]()
[![React](https://img.shields.io/badge/React-19.1.0-blue)]()
[![Vite](https://img.shields.io/badge/Vite-8.3.2-purple)]()
[![Database](https://img.shields.io/badge/Database-MySQL%208.0+-blue)]()
[![Deployment](https://img.shields.io/badge/Deployment-Vercel%20%2B%20Koyeb-informational)]()

> ⚠️ **Educational Health Guidance Disclaimer:** MediSense is an academic and educational decision-support project. It is **not** a certified medical diagnostic device. User authentication is not currently implemented — **never enter real patient data or protected health information (PHI)**. Information provided is for preliminary triage support and must be evaluated by a licensed healthcare professional. Never ignore emergency symptoms.

---

## Table of Contents

- [Core Principles](#core-principles)
- [Key Features](#key-features)
- [Technology Stack](#technology-stack)
- [System Architecture](#system-architecture)
- [Repository Structure](#repository-structure)
- [Prerequisites](#prerequisites)
- [Local Setup & Installation](#local-setup--installation)
- [Environment Variables](#environment-variables)
- [Automated Testing Suite (53 Tests)](#automated-testing-suite-53-tests)
- [API Reference](#api-reference)
- [Database Schema & Migrations](#database-schema--migrations)
- [Deployment Guide (Vercel & Koyeb)](#deployment-guide-vercel--koyeb)
- [Security Audit & Privacy Considerations](#security-audit--privacy-considerations)
- [Future Improvements](#future-improvements)

---

## Core Principles

Searching symptoms online often triggers severe anxiety ("cyberchondria") due to alarmist or speculative algorithmic conclusions. MediSense solves this problem with four foundational engineering principles:

1. **Independent Emergency Circuit-Breaker:** Critical physiological red flags (e.g., chest pain with respiratory distress, sudden facial or speech impairment, coughing blood) immediately trigger emergency directives (dial 112 / 911; ambulance transport) **before and independently of** any AI processing. An AI model is **never** permitted to downgrade or delay an emergency.
2. **Grounded Medical Evidence:** Precautions and guidance are never fabricated. They are retrieved from accredited public medical authorities (**MedlinePlus - U.S. NLM**, **NHS England**, **World Health Organization**), complete with traceable titles, review dates, and direct links.
3. **Structured Gemini Assessment:** Patient symptoms and retrieved evidence are processed using Google Gemini with strict JSON schema constraints. Possible conditions are categorized as educational possibilities, never confirmed diagnoses. Arbitrary probability percentages are strictly rejected.
4. **Graceful Fallback & Honest Failure:** If the Gemini API is unconfigured, rate-limited, or unavailable, MediSense returns an explicit `PREDICTION_UNAVAILABLE` or `AI_CONSENT_DECLINED` status and safely delivers curated medical knowledge rather than hallucinating an AI response.
5. **No Docker Overhead:** The entire application runs natively on lightweight runtimes (Java 17 LTS and Node.js), avoiding container overhead during development and cloud deployment.

---

## Key Features

| Feature | Description |
|---|---|
| **Comprehensive Clinical Intake** | Captures patient demographics, age, sex, vitals (temperature, heart rate, BP), symptom duration, severity, and medical history |
| **Emergency Triage Engine** | 15+ rule-based emergency evaluations that trigger instant ambulance directives and bypass AI latency |
| **Grounded AI Analysis** | Google Gemini (default: `gemini-2.0-flash` / `gemini-1.5-flash`) synthesizes evidence into possible conditions and care recommendations |
| **Medical Knowledge Base** | 14 curated clinical topics from MedlinePlus, NHS, and WHO with verified provenance |
| **Free Hospital Finder** | Nearby healthcare facility discovery using OpenStreetMap (Nominatim + Overpass API) — **completely free, no API key required** |
| **Patient Privacy Controls** | Anonymous assessment option (no personal identifiers stored); cryptographic SHA-256 IP hashing for audit trails |
| **Browser Speech-to-Text** | Native Web Speech API integration for hands-free symptom narration |
| **Print & PDF Export** | Clean clinical intake summary export for consultation with a medical professional |
| **Responsive Clinical UI** | Accessible healthcare typography and design tokens (`DESIGN.md`), fully responsive across mobile and desktop |

---

## Technology Stack

### Backend
- **Language:** Java 17 LTS
- **Framework:** Spring Boot 3.3.4 (`web`, `jdbc`, `validation`, `actuator`)
- **Data Access:** Spring `JdbcTemplate` with parameterized queries (no ORM overhead)
- **Migrations:** Flyway Database Migrations (`flyway-core`, `flyway-mysql`)
- **Testing:** JUnit 5, Mockito, Spring Boot Test, H2 In-Memory Database (53 automated tests)
- **Build System:** Apache Maven with Maven Wrapper (`./mvnw`)

### Frontend
- **Library:** React 19.1.0
- **Build Tool:** Vite 8.3.2
- **Routing:** React Router DOM 7
- **Styling:** Custom CSS3 Design System (lightweight, zero runtime CSS-in-JS dependencies)
- **Speech API:** Browser-native Web Speech Recognition

### External Integrations
- **AI Assessment:** Google Gemini REST API (`generateContent`)
- **Healthcare Discovery:** OpenStreetMap (Nominatim Geocoding + Overpass API)
- **Medical References:** MedlinePlus Web Service (U.S. National Library of Medicine)

---

## System Architecture

```
┌────────────────────────────────────────────────────────┐
│               React 19 Frontend (Vite)                 │
│   Pages: Home, Assessment, Loading, Results, Hospitals │
└───────────────────────────┬────────────────────────────┘
                            │ REST API (JSON over HTTP)
                            ▼
┌────────────────────────────────────────────────────────┐
│            Spring Boot 3 REST Controllers              │
│   ├── AssessmentController   /api/v1/assessments       │
│   ├── HospitalController     /api/v1/hospitals         │
│   └── HealthController       /api/v1/health            │
└───────────────────────────┬────────────────────────────┘
                            ▼
┌────────────────────────────────────────────────────────┐
│           Orchestration & Clinical Safety              │
│   ├── 1. TriageEngine (Rule-based emergency breaker)   │
│   ├── 2. MedicalKnowledgeService (MedlinePlus, NHS)    │
│   ├── 3. GeminiAssessmentService (Structured AI)       │
│   └── 4. OpenStreetMapHospitalService (Free discovery) │
└───────────────────────────┬────────────────────────────┘
                            ▼
┌────────────────────────────────────────────────────────┐
│              Persistence (Spring JDBC)                 │
│   ├── JdbcAssessmentRepository                         │
│   ├── JdbcMedicalKnowledgeRepository                   │
│   └── JdbcAuditRepository                              │
└───────────────────────────┬────────────────────────────┘
                            ▼
┌────────────────────────────────────────────────────────┐
│           MySQL 8.0+ (Flyway-Managed Schema)           │
│   10 relational tables across 4 versioned migrations   │
└────────────────────────────────────────────────────────┘
```

---

## Repository Structure

```
MediSense/
├── backend/                                   # Spring Boot 3 Java backend
│   ├── pom.xml                                # Maven build specification
│   ├── mvnw / mvnw.cmd                        # Maven wrapper scripts
│   ├── .mvn/wrapper/                          # Maven wrapper binaries
│   ├── src/main/java/com/medisense/
│   │   ├── MediSenseApplication.java          # Application entrypoint & .env loader
│   │   ├── config/                            # CORS (WebConfig), RestClientConfig
│   │   ├── controller/                        # REST endpoints (Assessment, Hospital, Health)
│   │   ├── dto/                               # Typed request & response records
│   │   ├── exception/                         # GlobalExceptionHandler & error models
│   │   ├── integration/                       # OpenStreetMap, MedlinePlus, Google Places
│   │   ├── model/                             # Domain models & enumerations
│   │   ├── repository/                        # JDBC repositories & row mappers
│   │   └── service/                           # Assessment, Triage, Gemini, Audit services
│   ├── src/main/resources/
│   │   ├── application.yml                    # Configuration & environment bindings
│   │   └── db/migration/                      # Versioned Flyway SQL migrations (V1–V4)
│   └── src/test/                              # 53 automated unit & integration tests
│
├── medisense-react/                           # React 19 + Vite frontend
│   ├── package.json                           # Dependencies & build scripts
│   ├── vite.config.js                         # Vite build configuration
│   ├── vercel.json                            # Vercel SPA route rewrite rules
│   ├── index.html                             # Single page entrypoint
│   ├── public/                                # Public assets (favicon, images, icons)
│   └── src/
│       ├── App.jsx                            # Router configuration
│       ├── main.jsx                           # React DOM mount
│       ├── index.css                          # Clinical design system & tokens
│       ├── components/                        # Header, Footer, ScrollToTop
│       ├── context/                           # AppContext (state persistence)
│       ├── pages/                             # Page components (Home, Assessment, etc.)
│       └── services/api.js                    # Backend REST API client
│
├── docs/                                      # Comprehensive technical documentation
│   ├── API_REFERENCE.md                       # Complete REST API documentation
│   ├── ARCHITECTURE_AND_DATA_FLOW.md          # Architectural deep-dive & flow diagrams
│   ├── DATABASE_GUIDE.md                      # Database schemas, ER diagram & tables
│   ├── EVALUATION_RUNBOOK.md                  # Test execution & verification guide
│   ├── PROJECT_EXPLANATION_FOR_VIVA.md        # Academic explanation & viva preparation
│   └── VIVA_QUESTIONS.md                      # Viva defense Q&A reference
│
├── .env.example                               # Safe environment template (no secrets)
├── .gitignore                                 # Git exclusion rules (secrets, builds, IDE)
├── DESIGN.md                                  # Design system tokens & aesthetic principles
├── DEPLOYMENT.md                              # Complete Vercel & Render deployment guide
└── README.md                                  # Repository overview
```

---

## Prerequisites

| Requirement | Minimum Version | Verification Command |
|---|---|---|
| **Java Development Kit (JDK)** | 17 LTS | `java -version` |
| **Node.js** | 18+ LTS or 20+ LTS | `node -v` |
| **npm** | 9+ | `npm -v` |
| **MySQL Server** | 8.0+ | `mysql --version` |

---

## Local Setup & Installation

### 1. Clone Repository

```bash
git clone https://github.com/bhavishyagoyal1/MediSense.git
cd MediSense
```

### 2. Configure Database

Log in to your local MySQL server and create the database:

```sql
CREATE DATABASE IF NOT EXISTS medisense CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
```

> **Note:** Flyway automatically applies all 4 migrations (`V1` to `V4`) on backend boot.

### 3. Configure Environment Variables

Copy the template:

```bash
cp .env.example .env
```

Edit `.env` with your local MySQL password and optional Gemini API key:

```env
DB_HOST=127.0.0.1
DB_PORT=3306
DB_NAME=medisense
DB_USERNAME=root
DB_PASSWORD=your_actual_password

# Optional: Google Gemini API (leave blank for graceful knowledge-base fallback)
GEMINI_API_KEY=your_gemini_api_key
GEMINI_MODEL=gemini-2.0-flash
```

### 4. Run Backend

```bash
cd backend
./mvnw spring-boot:run
```

*On Windows PowerShell:*
```powershell
cd backend
.\mvnw.cmd spring-boot:run
```

Verify backend health at: [http://localhost:8080/api/v1/health](http://localhost:8080/api/v1/health)

### 5. Run Frontend

In a separate terminal:

```bash
cd medisense-react
npm install
npm run dev
```

Open [http://localhost:5173](http://localhost:5173) in your browser.

---

## Environment Variables

| Variable | Description | Default / Example | Required? |
|---|---|---|---|
| `SERVER_PORT` / `PORT` | Backend HTTP port | `8080` (or dynamically assigned by Render) | Optional |
| `DB_HOST` | MySQL hostname | `127.0.0.1` | **Yes** |
| `DB_PORT` | MySQL port | `3306` | **Yes** |
| `DB_NAME` | Database name | `medisense` | **Yes** |
| `DB_USERNAME` | Database username | `root` | **Yes** |
| `DB_PASSWORD` | Database password | `your_password` | **Yes** |
| `DB_SSL_ENABLED` | Enable SSL for cloud MySQL | `false` (set `true` for cloud providers) | Optional |
| `SPRING_DATASOURCE_URL` | Full JDBC URL override | (Constructed from `DB_*` vars if omitted) | Optional |
| `GEMINI_API_KEY` | Google AI Studio API key | (Empty) | Optional (Safe fallback if missing) |
| `GEMINI_MODEL` | Gemini model name | `gemini-2.0-flash` | Optional |
| `GEMINI_TIMEOUT_MS` | Gemini request timeout (ms) | `25000` | Optional |
| `FRONTEND_ORIGIN` | Allowed CORS origins | `http://localhost:5173,http://localhost:3000` | Optional |
| `VITE_API_BASE_URL` | Frontend API URL | `http://localhost:8080/api/v1` | Optional |

---

## Automated Testing Suite (53 Tests)

The backend features an automated test suite with **53 unit and integration tests** covering triage rules, evidence grounding, AI failure modes, and end-to-end REST persistence:

```bash
cd backend
./mvnw test
```

### Test Coverage Highlights:
- **`TriageEngineTest` (10 tests):** Verifies critical physiological red flags (chest pain + dyspnea, stroke symptoms, pediatric fever thresholds, emergency overrides).
- **`GeminiAssessmentServiceTest` (14 tests):** Tests prompt synthesis, JSON schema parsing, 429 rate-limiting, 401 auth failures, timeouts, pediatric aspirin contraindications, and evidence topical relevance checks.
- **`AssessmentServiceTest` (6 tests):** Validates end-to-end assessment workflows, patient intake persistence, and AI opt-out.
- **`HospitalProviderServiceTest` (7 tests):** Tests distance sorting, coordinate validation, and fallback mechanisms.
- **`MedlinePlusSourceClientTest` (5 tests):** Validates XXE attack prevention, unapproved domain rejection, XML parsing, and connection timeouts.
- **`AssessmentIntegrationTest` (7 tests):** Full Spring Boot MockMvc integration testing against an in-memory H2 database with Flyway migrations.
- **`MedicalKnowledgeServiceTest` (4 tests):** Tests source provenance and evidence retrieval.

---

## API Reference

### Health Check

```http
GET /api/v1/health
```

**Response (200 OK):**
```json
{
  "success": true,
  "data": {
    "status": "UP",
    "database": "HEALTHY",
    "placesProvider": "CONFIGURED",
    "modelService": "CONFIGURED (gemini-2.0-flash)",
    "knowledgeBase": "ACTIVE (14 Curated Topics)"
  }
}
```

### Submit Clinical Assessment

```http
POST /api/v1/assessments
Content-Type: application/json
```

```json
{
  "patientName": "Elena Rostova",
  "isAnonymous": false,
  "age": 34,
  "ageUnit": "YEARS",
  "biologicalSex": "FEMALE",
  "medicalConditions": "Mild asthma",
  "allergies": "Penicillin",
  "reportedText": "Elevated body heat since yesterday, frontal headache, and mild shivering.",
  "symptoms": ["Fever", "Headache", "Chills"],
  "onsetDuration": "1–3 days",
  "severity": "Moderate",
  "temperature": 38.2,
  "temperatureUnit": "C",
  "consentForAiProcessing": true
}
```

### Hospital Discovery (Free OpenStreetMap)

```http
GET /api/v1/hospitals/nearby?latitude=27.4925&longitude=77.6736&radius=10000
GET /api/v1/hospitals/nearby?query=Mathura
```

For full endpoint documentation with request/response schemas, see [`docs/API_REFERENCE.md`](docs/API_REFERENCE.md).

---

## Database Schema & Migrations

Managed automatically via Flyway across 4 migrations:

| Migration | File | Tables & Purpose |
|---|---|---|
| **V1** | `V1__initial_schema.sql` | `assessment`, `assessment_symptom`, `assessment_guidance`, `assessment_audit` |
| **V2** | `V2__medical_knowledge_and_provenance.sql` | `medical_source`, `medical_knowledge_topic`, `assessment_source_provenance`, `ai_assessment_metadata` |
| **V3** | `V3__expand_medical_knowledge_topics.sql` | Seeds 14 curated clinical topics from MedlinePlus, NHS England, and WHO |
| **V4** | `V4__patient_intake_and_live_evidence.sql` | Extends `assessment` with vitals, demographics, and live evidence tracking |

---

## Deployment Guide (Vercel & Koyeb)

MediSense is engineered for cloud deployment on free/starter tiers without any container overhead:

- **Frontend on Vercel:** Deploy from the `medisense-react/` root directory using the Vite preset. Set `VITE_API_BASE_URL` to your Koyeb backend URL. SPA route rewrites are handled by `medisense-react/vercel.json`.
- **Backend on Koyeb:** Deploy as a **Web Service using Native Cloud Native Buildpack** (**Strictly No Docker**). Koyeb detects Java 17 from `backend/system.properties` and `pom.xml`. Build command: `chmod +x mvnw && ./mvnw clean package -DskipTests`. Run command: `java -jar target/medisense-backend.jar`. Health check: `/api/v1/health` on port `8080`.
- **Database on Cloud MySQL:** Use any managed MySQL provider (Aiven, TiDB Cloud, Clever Cloud, Railway). Flyway executes all migrations automatically on initial boot.

📖 **For complete step-by-step instructions, see [`DEPLOYMENT.md`](DEPLOYMENT.md).**

---

## Security Audit & Privacy Considerations

- **No Exposed Secrets:** Git history and tracked files are audited. All credentials (`DB_PASSWORD`, `GEMINI_API_KEY`) are managed exclusively through environment variables.
- **Patient Privacy & Anonymization:** MediSense supports anonymous intake. IP addresses are cryptographically hashed using SHA-256 (truncated to 16 characters) before being recorded in `assessment_audit`.
- **SQL Injection Prevention:** All SQL queries are executed via Spring's `JdbcTemplate` using prepared statements with parameter placeholders (`?`).
- **Input Validation:** Incoming payloads are validated via Bean Validation annotations (`@Valid`, `@NotBlank`, `@Size`, `@Min`, `@Max`).
- **Critical Notice on Missing Authentication:** MediSense is an educational decision-support prototype. It does **not** currently implement user authentication or authorization (e.g., JWT, OAuth2, session cookies). Reference IDs (`MS-YYYYMMDD-XXXX`) are publicly retrievable within the demo scope. **Real patient data or Protected Health Information (PHI) must never be entered.** Full HIPAA/GDPR compliance controls and user authentication must be implemented before any production clinical rollout.

---

## Future Improvements

- [ ] User authentication with JWT & role-based access control (Patient / Doctor)
- [ ] Push notifications for urgent care escalation
- [ ] Multilingual symptom intake (Hindi, Spanish, French)
- [ ] Telemedicine appointment booking integration with nearby facilities
- [ ] Progressive Web App (PWA) offline triage capabilities

---

<p align="center">Made with ❤️ for transparent, medically grounded health guidance</p>
