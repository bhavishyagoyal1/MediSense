# MediSense Evaluation Runbook & Live Demonstration Guide

This runbook provides the exact, step-by-step procedure to start, verify, demonstrate, and safely shut down the **MediSense Health Guidance Platform** for a university evaluation or viva examination.

---

## 1. System Architecture & Port Mapping Overview

Before running any commands, understand how the components communicate across ports:

| Service | Execution Environment | Port | URL / Socket |
| :--- | :--- | :--- | :--- |
| **MySQL 8 Database** | Docker container (`medisense-mysql`) | `3307` (Host published) &rarr; `3306` (Container) | `127.0.0.1:3307` |
| **Spring Boot 3 Backend** | Windows host process (Java 17 JDK) | `8080` | `http://localhost:8080` |
| **React + Vite Frontend** | Windows host process (Node.js) | `5173` | `http://127.0.0.1:5173` |
| **Google Gemini API** | Cloud AI endpoint (HTTPS outbound) | `443` | `generativelanguage.googleapis.com` |

> **Crucial Port Architecture Note:**
> MySQL inside the Docker container listens on internal port `3306`. The host publishes it to port `3307` (`-p 3307:3306`). This prevents conflicts if your host machine has a native Windows MySQL service installed on default port `3306`. The Spring Boot backend connects to `jdbc:mysql://localhost:3307/medisense`.

---

## 2. Prerequisites Checklist

Ensure the following tools are installed and operational on your Windows workstation:
1. **Docker Desktop:** Installed and running (Linux containers mode).
2. **Java Development Kit (JDK):** Version 17 (verify via `java -version`).
3. **Node.js & npm:** Node.js v18+ or v20+ (verify via `node -v` and `npm -v`).
4. **Git & PowerShell:** Standard Windows PowerShell terminal.

---

## 3. Step-by-Step Startup Sequence

### Step 3.1: Start MySQL Database in Docker
Open a PowerShell terminal in the project root (`stitch_medisense_health_assistant`):

```powershell
# 1. Start the existing MySQL container using Docker Compose
docker compose up -d

# 2. Verify that the container is healthy and running
docker ps --filter "name=medisense-mysql"
```

Expected output:
```text
STATUS: Up (healthy)   PORTS: 0.0.0.0:3307->3306/tcp
```

> **SAFETY WARNING:**
> **NEVER run `docker compose down -v`!**
> The `-v` flag deletes Docker volumes and will permanently wipe the `medisense_mysql_data` volume containing your assessment records and Flyway migration schema. Always use `docker compose down` or `docker compose stop`.

---

### Step 3.2: Start the Spring Boot Backend
Open a second PowerShell window, navigate to the `backend` directory, and run:

```powershell
cd c:\Users\bhavi\Downloads\stitch_medisense_health_assistant\backend

# Using the Maven wrapper to start Spring Boot
.\mvnw.cmd spring-boot:run
```

Expected startup logs:
- `HikariPool-1 - Added connection com.mysql.cj.jdbc.ConnectionImpl...`
- `Flyway Community Edition ... - Current version of schema "medisense": 3`
- `Tomcat started on port 8080 (http) with context path ''`
- `Started MediSenseApplication in ... seconds`

---

### Step 3.3: Start the React + Vite Frontend
Open a third PowerShell window, navigate to `medisense-react`, and run:

```powershell
cd c:\Users\bhavi\Downloads\stitch_medisense_health_assistant\medisense-react

# Launch Vite development server
npm run dev -- --host 127.0.0.1 --port 5173
```

Expected output:
```text
  VITE v8.3.2  ready in 200 ms

  ➜  Local:   http://127.0.0.1:5173/
  ➜  Network: use --host to expose
```

---

## 4. Health Check Verification Commands

Run these quick checks to ensure all subsystems are ready before the evaluator arrives:

### Check 1: Backend Health Endpoint
```powershell
curl.exe -s "http://localhost:8080/api/v1/health"
```
Expected JSON Response:
```json
{
  "success": true,
  "data": {
    "status": "UP",
    "database": "HEALTHY",
    "placesProvider": "NOT_CONFIGURED",
    "modelService": "CONFIGURED (gemini-3.8-flash)",
    "knowledgeBase": "ACTIVE (14 Curated Topics)",
    "timestamp": "..."
  }
}
```

### Check 2: Docker Database Connectivity
```powershell
docker exec medisense-mysql mysql -uroot -proot medisense -e "SELECT COUNT(*) AS total_assessments FROM assessment;"
```

---

## 5. Live University Demonstration Sequence (5 Minutes)

Follow this structured sequence to demonstrate the application to your evaluators:

### Scene 1: Introduction & System Health (1 Minute)
1. Open Google Chrome and navigate to `http://127.0.0.1:5173`.
2. Explain: *"MediSense is an AI-assisted health triage and guidance platform built with a React frontend, Spring Boot 3 backend, and MySQL 8 database in Docker. It integrates Google Gemini for clinical guidance synthesis and grounds all recommendations in authoritative medical sources like MedlinePlus and NHS."*
3. Open a browser tab to `http://localhost:8080/api/v1/health` to prove the backend, database connection, and knowledge base are active.

### Scene 2: Standard Clinical Assessment with AI & Grounded Sources (2 Minutes)
1. On the frontend (`http://127.0.0.1:5173`), click **"Start Assessment"** (or navigate to `/assessment`).
2. Enter the following synthetic evaluation scenario:
   - **Reported Text:** `Mild tension headache for two days with light sensitivity`
   - **Select Symptoms:** Check `Headache`
   - **Onset Duration:** `1–3 days`
   - **Severity:** `Mild`
3. Click **"Generate Assessment"**.
4. Show the loading screen while Spring Boot processes the request, retrieves authoritative sources, and queries Gemini (`gemini-3.8-flash`).
5. On the **Results Page** (`/results`):
   - Highlight the **Reference ID** (e.g., `MS-20261019-XXXXX`).
   - Show the **Triage Badge** (e.g., `LOW - General supportive self-care`).
   - Show the **Possible Conditions** generated with clinical rationale.
   - Show the **"What You Can Do" Guidance Cards** and point out the clickable citation link to **MedlinePlus** (`https://medlineplus.gov/headache.html`).
   - Emphasize the educational disclaimer: *"This assessment is for educational guidance only and does not constitute a medical diagnosis."*

### Scene 3: Database Verification in MySQL (1 Minute)
Demonstrate that the assessment was persistently recorded in MySQL:
1. Open PowerShell and run:
   ```powershell
   docker exec -it medisense-mysql mysql -uroot -proot medisense
   ```
2. Run this query to show the newly created record:
   ```sql
   SELECT id, reference_id, triage_level, possible_condition, ai_status, ai_model_name, created_at 
   FROM assessment 
   ORDER BY id DESC LIMIT 1;
   ```
3. Show the child records in `assessment_symptom` and `assessment_guidance` linked via foreign key:
   ```sql
   SELECT g.guidance_type, g.guidance_text, g.supporting_source_title 
   FROM assessment_guidance g 
   JOIN assessment a ON a.id = g.assessment_id 
   ORDER BY g.id DESC LIMIT 3;
   ```
4. Point out the token usage and latency tracked in `ai_assessment_metadata`:
   ```sql
   SELECT model_name, status, prompt_tokens, completion_tokens, latency_ms 
   FROM ai_assessment_metadata 
   ORDER BY id DESC LIMIT 1;
   ```

### Scene 4: Emergency Red Flag Circuit Breaker (1 Minute)
Demonstrate how the system handles critical life-threatening conditions safely:
1. Return to the assessment form and enter:
   - **Symptoms:** Check `Chest Pain` and `Shortness of Breath`
   - **Severity:** `Severe`
2. Submit the assessment.
3. Observe the immediate response (<20ms):
   - **Triage Level:** `EMERGENCY / IMMEDIATE` (Bright Red Warning).
   - **Action Notice:** *"Call 911 / 112 immediately or proceed to the nearest emergency department."*
4. Explain: *"The backend includes a deterministic safety circuit breaker in `TriageEngine.java`. When severe red-flag combinations are detected, it bypasses the external AI call entirely to eliminate network latency and AI hallucination risks."*

---

## 6. Proving Data Persistence Across Restarts

If the examiner asks: *"How do I know this data is actually saved in a persistent database and not just stored in memory?"*

Follow this 4-step proof:
1. **Record current assessment count:**
   ```powershell
   docker exec medisense-mysql mysql -uroot -proot medisense -e "SELECT COUNT(*) AS count_before FROM assessment;"
   ```
2. **Stop the Spring Boot backend:** Press `Ctrl+C` in the backend PowerShell window.
3. **Query the MySQL container directly:**
   ```powershell
   docker exec medisense-mysql mysql -uroot -proot medisense -e "SELECT id, reference_id, triage_level, possible_condition FROM assessment ORDER BY id DESC LIMIT 3;"
   ```
   *The records are still there because MySQL runs independently inside Docker.*
4. **Restart the backend:** Run `.\mvnw.cmd spring-boot:run`. Once restarted, query the API by reference ID:
   ```powershell
   curl.exe -s "http://localhost:8080/api/v1/assessments/reference/MS-20261019-PJRGX"
   ```
   *The backend re-reads the full assessment object directly from MySQL via `JdbcAssessmentRepository`.*

---

## 7. Troubleshooting Common Evaluation Issues

| Problem | Root Cause | Exact Solution |
| :--- | :--- | :--- |
| **Port 8080 already in use** | A previous instance of Java or Spring Boot is running in the background. | Run `Get-Process -Name java \| Stop-Process -Force` in PowerShell, then re-run `mvnw.cmd spring-boot:run`. |
| **Port 5173 already in use** | A dangling Node.js process is holding port 5173. | Run `Get-Process -Name node \| Stop-Process -Force`, then run `npm run dev -- --host 127.0.0.1 --port 5173`. |
| **Cannot connect to database on 3307** | Docker container `medisense-mysql` is stopped or Docker Desktop is paused. | Run `docker start medisense-mysql`. If Docker Desktop is closed, launch Docker Desktop and wait for the engine to initialize. |
| **CORS policy error in browser** | Origin header mismatch between frontend and backend. | `WebConfig.java` is configured to allow `http://localhost:5173`, `http://127.0.0.1:5173`, and `http://localhost:3000`. Ensure you access the frontend via `http://127.0.0.1:5173` or `http://localhost:5173`. |
| **Places API shows "Not Configured"** | `GOOGLE_PLACES_API_KEY` is not set in `.env`. | This is expected and normal for local evaluation; the application gracefully degrades hospital search without crashing. |

---

## 8. Safe Shutdown Procedure

To cleanly stop the platform without losing data:

1. In the **Frontend Terminal**: Press `Ctrl+C` to terminate the Vite development server.
2. In the **Backend Terminal**: Press `Ctrl+C` to gracefully shut down Spring Boot.
3. In the **Docker Terminal**: Stop the MySQL container:
   ```powershell
   docker compose stop
   ```
   *(Or `docker compose down` WITHOUT the `-v` flag to preserve all persistent volumes).*
