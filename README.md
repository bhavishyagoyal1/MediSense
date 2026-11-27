# MediSense — AI-Powered Health Assessment & Triage Platform

A full-stack clinical health guidance platform that combines **Google Gemini AI**, evidence-based medical knowledge from accredited sources, an **independent emergency triage engine**, and **real-time hospital discovery** — built with Spring Boot, React, and MySQL.

![MediSense Screenshot](screen.png)

---

## Table of Contents

- [Overview](#overview)
- [Key Features](#key-features)
- [Technology Stack](#technology-stack)
- [Architecture](#architecture)
- [Project Structure](#project-structure)
- [Prerequisites](#prerequisites)
- [Installation & Setup](#installation--setup)
- [Environment Variables](#environment-variables)
- [Running the Application](#running-the-application)
- [API Endpoints](#api-endpoints)
- [Database](#database)
- [Testing](#testing)
- [Documentation](#documentation)
- [Future Improvements](#future-improvements)
- [Contributing](#contributing)

---

## Overview

Searching symptoms online often triggers severe health anxiety due to alarmist or speculative results. **MediSense** solves this with a clinically responsible approach:

1. **Independent Emergency Triage** — Critical red flags (chest pain + breathing difficulty, sudden speech impairment, severe trauma) trigger immediate emergency directives *before* any AI processing. AI is never permitted to downgrade an emergency.
2. **Evidence-Grounded AI Assessment** — Google Gemini analyzes symptoms using strict JSON schema constraints, grounded with traceable clinical evidence from **MedlinePlus (NIH)**, **NHS UK**, and **WHO**.
3. **Graceful Degradation** — If the Gemini API is unavailable or unconfigured, MediSense returns curated medical guidance from its knowledge base rather than fabricating responses.
4. **Free Hospital Discovery** — Nearby healthcare facilities are discovered via **OpenStreetMap** (Nominatim + Overpass API) — completely free, no API key required.

> **Disclaimer:** MediSense is an educational project. It is not a certified diagnostic device. Information provided is for triage support and must be evaluated by a healthcare professional.

---

## Key Features

| Feature | Description |
|---------|-------------|
| **Symptom Assessment** | Multi-step clinical intake with patient demographics, vitals, symptom selection, and free-text description |
| **AI Clinical Analysis** | Google Gemini-powered assessment with structured JSON output — possible conditions, guidance, and care level |
| **Emergency Triage Engine** | Rule-based physiological safety engine that runs independently of AI — detects 15+ red-flag patterns |
| **Medical Knowledge Base** | 14 curated clinical topics from MedlinePlus, NHS, and WHO with traceable provenance |
| **Hospital Finder** | GPS-based or city-search healthcare facility discovery using OpenStreetMap (free, no API key) |
| **Voice Input** | Browser-native Web Speech API for hands-free symptom description |
| **Assessment History** | Persistent storage with unique reference IDs (e.g., `MS-20261127-KM7B6`) |
| **Print / Export** | Clinical intake summaries can be printed or saved as PDF |
| **Responsive Design** | Full mobile and desktop support with accessible clinical typography |

---

## Technology Stack

### Backend
| Technology | Purpose |
|------------|---------|
| Java 17 LTS | Runtime |
| Spring Boot 3.3.4 | Application framework |
| Spring JDBC / JdbcTemplate | Database access with parameterized queries |
| Flyway | Automated database migrations (4 versioned migrations) |
| Bean Validation | DTO validation (`@Valid`, `@NotBlank`, `@Size`) |
| JUnit 5 + Mockito | Unit and integration testing |

### Frontend
| Technology | Purpose |
|------------|---------|
| React 19 | UI library |
| Vite 8 | Build tool and dev server |
| React Router 7 | Client-side routing |
| Vanilla CSS3 | Custom responsive design system |
| Web Speech API | Browser-native speech-to-text |

### External Services
| Service | Purpose | API Key Required? |
|---------|---------|-------------------|
| Google Gemini API | AI-powered clinical assessment | Optional (free tier available) |
| OpenStreetMap Nominatim | Geocoding and hospital search | No |
| OpenStreetMap Overpass | Healthcare facility queries | No |

### Database
| Technology | Purpose |
|------------|---------|
| MySQL 8.0+ | Relational data storage |

---

## Architecture

```
┌─────────────────────────────────────────────┐
│          React 19 Frontend (Vite)            │
│  Pages: Home, Assessment, Results,          │
│         Hospitals, About                     │
└─────────────────┬───────────────────────────┘
                  │ REST API (JSON over HTTP)
                  ▼
┌─────────────────────────────────────────────┐
│     Spring Boot 3 REST Controllers          │
│  ├── AssessmentController  /api/v1/assessments │
│  ├── HospitalController   /api/v1/hospitals    │
│  └── HealthController     /api/v1/health       │
└─────────────────┬───────────────────────────┘
                  ▼
┌─────────────────────────────────────────────┐
│     Orchestration & Safety Layer            │
│  ├── TriageEngine (Emergency red-flags)     │
│  ├── MedicalKnowledgeService (Evidence)     │
│  ├── GeminiAssessmentService (AI)           │
│  └── OpenStreetMapHospitalService (Nearby)  │
└─────────────────┬───────────────────────────┘
                  ▼
┌─────────────────────────────────────────────┐
│     Persistence (Spring JDBC)               │
│  ├── AssessmentRepository                   │
│  ├── MedicalKnowledgeRepository             │
│  └── AuditRepository                        │
└─────────────────┬───────────────────────────┘
                  ▼
┌─────────────────────────────────────────────┐
│     MySQL 8.0+ (Flyway-managed schema)      │
│  10 tables across 4 versioned migrations    │
└─────────────────────────────────────────────┘
```

---

## Project Structure

```
MediSense/
├── backend/                          # Spring Boot backend
│   ├── pom.xml                       # Maven build config
│   ├── mvnw / mvnw.cmd              # Maven wrapper scripts
│   ├── .mvn/                         # Maven wrapper JAR
│   └── src/
│       ├── main/java/com/medisense/
│       │   ├── MediSenseApplication.java
│       │   ├── config/               # CORS, RestTemplate config
│       │   ├── controller/           # REST controllers
│       │   ├── dto/                  # Request/Response DTOs
│       │   ├── exception/            # Global exception handler
│       │   ├── integration/          # OpenStreetMap, Google Places, MedlinePlus
│       │   ├── model/                # Domain models
│       │   ├── repository/           # JDBC repositories
│       │   └── service/              # Business logic, Triage, Gemini AI
│       ├── main/resources/
│       │   ├── application.yml       # App configuration
│       │   ├── data/                 # Seed data (medical topics)
│       │   └── db/migration/         # Flyway SQL migrations (V1–V4)
│       └── test/                     # Unit & integration tests
│
├── medisense-react/                  # React frontend
│   ├── package.json
│   ├── vite.config.js
│   ├── index.html
│   ├── public/                       # Static assets (images, icons)
│   └── src/
│       ├── App.jsx                   # Router setup
│       ├── main.jsx                  # Entry point
│       ├── index.css                 # Design system
│       ├── components/               # Header, Footer, ScrollToTop
│       ├── context/                  # App state management
│       ├── pages/                    # All page components
│       └── services/api.js           # Backend API client
│
├── docs/                             # Project documentation
│   ├── API_REFERENCE.md
│   ├── ARCHITECTURE_AND_DATA_FLOW.md
│   ├── DATABASE_GUIDE.md
│   └── ...
│
├── .env.example                      # Environment variable template
├── .gitignore
├── DESIGN.md                         # UI design tokens
├── VIVA_DOCUMENTATION.md             # Academic documentation
└── README.md
```

---

## Prerequisites

| Requirement | Version | Check Command |
|-------------|---------|---------------|
| JDK | 17+ | `java -version` |
| Node.js | 18+ LTS | `node -v` |
| npm | 9+ | `npm -v` |
| MySQL | 8.0+ | `mysql --version` |

---

## Installation & Setup

### 1. Clone the Repository

```bash
git clone https://github.com/bhavishyagoyal1/MediSense.git
cd MediSense
```

### 2. Set Up MySQL Database

```sql
CREATE DATABASE IF NOT EXISTS medisense;
```

> Flyway migrations will create all tables automatically on first run.

### 3. Configure Environment Variables

```bash
cp .env.example .env
```

Edit `.env` and fill in your MySQL password and (optionally) your Gemini API key.

### 4. Install Frontend Dependencies

```bash
cd medisense-react
npm install
cd ..
```

---

## Environment Variables

Copy `.env.example` to `.env` and configure:

| Variable | Description | Required |
|----------|-------------|----------|
| `DB_HOST` | MySQL host | Yes |
| `DB_PORT` | MySQL port | Yes (default: `3306`) |
| `DB_NAME` | Database name | Yes (default: `medisense`) |
| `DB_USERNAME` | MySQL username | Yes |
| `DB_PASSWORD` | MySQL password | Yes |
| `GEMINI_API_KEY` | Google Gemini API key ([Get one free](https://aistudio.google.com/)) | No — app works without it |
| `GEMINI_MODEL` | Gemini model name | No (default: `gemini-2.0-flash`) |
| `GEMINI_TIMEOUT_MS` | Gemini request timeout (ms) | No (default: `25000`) |
| `VITE_API_BASE_URL` | Backend URL for the frontend | No (default: `http://localhost:8080/api/v1`) |

> **Note:** Hospital discovery uses OpenStreetMap and requires no API key.

---

## Running the Application

### Start the Backend (Port 8080)

```bash
cd backend
./mvnw spring-boot:run
```

On Windows:
```cmd
cd backend
mvnw.cmd spring-boot:run
```

### Start the Frontend (Port 5173)

```bash
cd medisense-react
npm run dev
```

### Access the Application

Open **http://localhost:5173** in your browser.

---

## API Endpoints

### Health Check

| Method | Endpoint | Description |
|--------|----------|-------------|
| `GET` | `/api/v1/health` | System health status (database, AI, knowledge base) |

### Assessments

| Method | Endpoint | Description |
|--------|----------|-------------|
| `POST` | `/api/v1/assessments` | Submit a symptom assessment |
| `GET` | `/api/v1/assessments/{id}` | Get assessment by ID |
| `GET` | `/api/v1/assessments/reference/{referenceId}` | Get assessment by reference ID |
| `GET` | `/api/v1/assessments?page=0&size=10` | List assessments (paginated) |

### Hospitals

| Method | Endpoint | Description |
|--------|----------|-------------|
| `GET` | `/api/v1/hospitals/nearby?latitude=...&longitude=...&radius=...` | Find nearby healthcare facilities |
| `GET` | `/api/v1/hospitals/nearby?query=Mathura` | Search by city/address name |
| `GET` | `/api/v1/hospitals/{placeId}` | Get facility details |
| `GET` | `/api/v1/hospitals/health` | Hospital service status |

### Example: Submit an Assessment

```bash
curl -X POST http://localhost:8080/api/v1/assessments \
  -H "Content-Type: application/json" \
  -d '{
    "patientName": "Anonymous",
    "age": 30,
    "ageUnit": "YEARS",
    "biologicalSex": "Male",
    "reportedText": "Persistent headache and mild fever for 2 days",
    "symptoms": ["Headache", "Fever"],
    "severity": "Moderate",
    "onsetDuration": "1–3 days",
    "consentForAiProcessing": true
  }'
```

---

## Database

MediSense uses **MySQL 8.0+** with **Flyway** for automated schema management.

### Migrations

| Migration | Description |
|-----------|-------------|
| `V1__initial_schema.sql` | Core tables: `assessment`, `assessment_symptom`, `assessment_guidance`, `assessment_audit` |
| `V2__medical_knowledge_and_provenance.sql` | Medical knowledge: `medical_source`, `medical_knowledge_topic`, `assessment_source_provenance`, `ai_assessment_metadata` |
| `V3__expand_medical_knowledge_topics.sql` | Expands knowledge base to 14 curated clinical topics |
| `V4__patient_intake_and_live_evidence.sql` | Patient intake fields and live evidence provenance |

> All migrations run automatically on application startup. No manual SQL execution required.

---

## Testing

The backend includes unit and integration tests:

```bash
cd backend
./mvnw test
```

Test coverage includes:
- **TriageEngine** — Emergency red-flag detection logic
- **AssessmentService** — End-to-end assessment orchestration
- **GeminiAssessmentService** — AI integration and error handling
- **MedicalKnowledgeService** — Knowledge base queries
- **HospitalProviderService** — Hospital search functionality
- **MedlinePlusSourceClient** — Medical source integration
- **AssessmentIntegrationTest** — Full controller integration tests

---

## Documentation

Additional documentation is available in the `docs/` directory:

| Document | Description |
|----------|-------------|
| [API Reference](docs/API_REFERENCE.md) | Complete REST API documentation |
| [Architecture & Data Flow](docs/ARCHITECTURE_AND_DATA_FLOW.md) | System architecture and data flow diagrams |
| [Database Guide](docs/DATABASE_GUIDE.md) | Database schema and migration details |
| [Evaluation Runbook](docs/EVALUATION_RUNBOOK.md) | Testing and evaluation procedures |
| [Project Explanation](docs/PROJECT_EXPLANATION_FOR_VIVA.md) | Detailed project explanation |

---

## Future Improvements

- User authentication and assessment history per user
- Multi-language support for symptom intake
- Real-time notification for critical triage levels
- Integration with more medical knowledge databases
- Appointment booking with nearby facilities
- Progressive Web App (PWA) support for offline access
- Admin dashboard for assessment analytics

---

## Contributing

1. Fork the repository
2. Create a feature branch (`git checkout -b feature/your-feature`)
3. Commit your changes (`git commit -m 'feat: add your feature'`)
4. Push to the branch (`git push origin feature/your-feature`)
5. Open a Pull Request

---

<p align="center">Built with ❤️ for better health awareness</p>
