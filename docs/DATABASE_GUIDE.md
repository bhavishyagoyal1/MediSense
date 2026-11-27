# MediSense Database Architecture & Inspection Guide

This guide provides the complete, evidence-based technical specification of the MySQL database used in the **MediSense Health Guidance Platform**. All details, schemas, table names, and row counts in this document reflect the verified runtime state in the local Docker environment.

---

## 1. Database Architecture & Container Details

| Property | Value | Notes |
| :--- | :--- | :--- |
| **DBMS** | MySQL Community Server 8.0 | Running inside Linux Docker container |
| **Container Name** | `medisense-mysql` | Defined in `docker-compose.yml` |
| **Database Name** | `medisense` | Initialized automatically upon first boot |
| **Container Internal Port** | `3306` | Standard internal MySQL port |
| **Host Published Port** | `3307` | Host port mapped to container (`127.0.0.1:3307`) |
| **Persistent Volume** | `medisense_mysql_data` | Docker volume mounted to `/var/lib/mysql` |
| **Volume Mountpoint** | `/var/lib/docker/volumes/medisense_mysql_data/_data` | Verified via `docker volume inspect` |
| **Schema Migrations** | Flyway Community Edition | 3 successful migrations applied |
| **Access Mechanism** | Spring JDBC (`JdbcTemplate`) | HikariCP connection pooling, parameterized SQL |

> **Host Port 3307 vs Container Port 3306 vs Windows MySQL:**
> A standard Windows workstation might have an instance of MySQL Server or MariaDB already running as a native Windows service listening on port `3306`. To guarantee zero conflict, Docker publishes the container's internal port `3306` to host port `3307`. Both Spring Boot (`application.yml`) and MySQL Workbench connect using port `3307`.

---

## 2. Verified Flyway Migration History

Flyway automatically applies incremental, version-controlled SQL scripts at application startup and logs them in `flyway_schema_history`:

```sql
SELECT installed_rank, version, description, script, installed_on, success 
FROM flyway_schema_history;
```

| Rank | Version | Description | Migration Script | Applied On | Success |
| :---: | :---: | :--- | :--- | :--- | :---: |
| **1** | `1` | `initial schema` | `V1__initial_schema.sql` | 2026-10-18 18:10:54 | **1 (True)** |
| **2** | `2` | `medical knowledge and provenance` | `V2__medical_knowledge_and_provenance.sql` | 2026-10-18 18:44:35 | **1 (True)** |
| **3** | `3` | `expand medical knowledge topics` | `V3__expand_medical_knowledge_topics.sql` | 2026-10-18 19:02:10 | **1 (True)** |

- **V1 (`V1__initial_schema.sql`):** Created base triage and assessment persistence tables (`assessment`, `assessment_symptom`, `assessment_guidance`, `assessment_audit`, `ai_assessment_metadata`).
- **V2 (`V2__medical_knowledge_and_provenance.sql`):** Introduced authoritative medical source tracking (`medical_source`, `medical_knowledge_topic`, `assessment_source_provenance`), and added AI metadata columns to `assessment`.
- **V3 (`V3__expand_medical_knowledge_topics.sql`):** Seeded 14 comprehensive clinical topics covering primary complaints, emergency warning signs, and official MedlinePlus/NHS guidelines.

---

## 3. Actual Database Row Counts (Live Measurement)

*Recorded from live MySQL container on October 19, 2026:*

| Table Name | Row Count | Primary Key | Description |
| :--- | :---: | :--- | :--- |
| `assessment` | **36** | `id` (BIGINT AUTO_INCREMENT) | Master clinical assessment sessions |
| `assessment_symptom` | **58** | `id` (BIGINT AUTO_INCREMENT) | Individual symptoms entered for each assessment |
| `assessment_guidance` | **138** | `id` (BIGINT AUTO_INCREMENT) | Self-care recommendations, precautions, and care actions |
| `assessment_source_provenance`| **51** | `id` (BIGINT AUTO_INCREMENT) | Grounded medical sources and topic citations |
| `ai_assessment_metadata` | **31** | `id` (BIGINT AUTO_INCREMENT) | Token counts, latency, and model metrics per AI run |
| `assessment_audit` | **36** | `id` (BIGINT AUTO_INCREMENT) | Immutable security and operational audit trail |
| `medical_knowledge_topic` | **14** | `id` (BIGINT AUTO_INCREMENT) | Curated medical topics with summaries and red flags |
| `medical_source` | **3** | `id` (VARCHAR(64)) | Trusted publishers (MedlinePlus, NHS, WHO) |
| `flyway_schema_history` | **3** | `installed_rank` (INT) | Migration tracking log |

---

## 4. Entity-Relationship & Schema Breakdown

```
+------------------+         +-------------------------------+
|  medical_source  | <-------+    medical_knowledge_topic    |
| (id, name, pub)  | 1     N | (id, topic_code, title, urls) |
+------------------+         +---------------+---------------+
                                             |
                                             | 1
                                             |
                                             | N
+--------------------------------------------v-------------------------+
|                    assessment_source_provenance                      |
|             (id, assessment_id, source_id, topic_id, url)           |
+------------------------------------+---------------------------------+
                                     |
                                     | N
                                     |
+--------------------------+         | 1         +----------------------+
|    assessment_symptom    | <-------+---------> |  assessment_guidance |
| (id, assess_id, symptom) | N       |         N | (id, assess_id, txt) |
+--------------------------+         |           +----------------------+
                                     |
                           +---------v----------+
                           |     assessment     |
                           | (id, reference_id) |
                           +---------+----------+
                                     |
                     +---------------+---------------+
                     | 1                           1 |
                     | N                           | 1
           +---------v----------+        +---------v--------------+
           |  assessment_audit  |        | ai_assessment_metadata |
           | (id, ref_id, event)|        | (id, assess_id, tokens)|
           +--------------------+        +------------------------+
```

### Table 4.1: `assessment` (Master Table)
Stores each triage session and primary findings.
- `id` (BIGINT, Primary Key, Auto Increment)
- `reference_id` (VARCHAR(64), UNIQUE, Indexed): Alphanumeric tracking token format: `MS-YYYYMMDD-XXXXX`
- `reported_text` (TEXT): User's narrative description of their health issue
- `onset_duration` (VARCHAR(64)): Duration string (e.g., `1–3 days`, `Less than 24 hours`)
- `severity` (VARCHAR(32)): User-selected severity (`Mild`, `Moderate`, `Severe`)
- `triage_level` (VARCHAR(32)): Triage output (`EMERGENCY`, `HIGH_URGENT`, `MODERATE`, `LOW`)
- `triage_explanation` (TEXT): Clinical rationale summarizing why this triage tier was assigned
- `prediction_status` (VARCHAR(64)): `PREDICTED` or `EMERGENCY_OVERRIDE`
- `possible_condition` (VARCHAR(255)): Most probable clinical syndrome or differential
- `model_confidence` (DOUBLE, Nullable): Confidence metric if calculated
- `model_version` (VARCHAR(64)): AI model name (e.g., `gemini-3.8-flash`) or rule engine
- `ai_status` (VARCHAR(64)): `COMPLETED`, `CIRCUIT_BROKEN`, `FALLBACK`, or `FAILED`
- `ai_model_name` (VARCHAR(100)): Exact Gemini model identifier used during generation
- `recommended_care_level` (VARCHAR(64)): `EMERGENCY_SERVICES`, `URGENT_CARE`, `PRIMARY_CARE`, `SELF_CARE`
- `ai_limitations` (TEXT): Mandatory clinical disclaimer
- `created_at` (TIMESTAMP): Creation timestamp in UTC
- `updated_at` (TIMESTAMP): Record update timestamp

### Table 4.2: `assessment_symptom`
Stores normalized symptoms linked to the assessment.
- `id` (BIGINT, Primary Key)
- `assessment_id` (BIGINT, Foreign Key &rarr; `assessment.id`)
- `symptom_code` (VARCHAR(100)): Normalized identifier (e.g., `headache`, `fever`)
- `symptom_name` (VARCHAR(150)): Display name (e.g., `Headache`)

### Table 4.3: `assessment_guidance`
Stores action items, self-care measures, and warning signs.
- `id` (BIGINT, Primary Key)
- `assessment_id` (BIGINT, Foreign Key &rarr; `assessment.id`)
- `guidance_type` (VARCHAR(64)): `WHAT_YOU_CAN_DO`, `WHEN_TO_SEEK_CARE`, `RED_FLAG`
- `guidance_text` (TEXT): Actionable medical advice statement
- `display_order` (INT): Presentation ordering in UI
- `supporting_source_title` (VARCHAR(255)): Name of the authoritative medical publication
- `supporting_source_url` (VARCHAR(500)): Direct URL to official source topic
- `purpose` (TEXT): Explanation of why this recommendation is beneficial
- `warning_or_limitation` (TEXT): Clinical caveats or contraindications

### Table 4.4: `assessment_source_provenance`
Stores citation traceability between assessments and medical knowledge.
- `id` (BIGINT, Primary Key)
- `assessment_id` (BIGINT, Foreign Key &rarr; `assessment.id`)
- `source_id` (VARCHAR(64), Foreign Key &rarr; `medical_source.id`): E.g., `MEDLINEPLUS`
- `topic_id` (BIGINT, Foreign Key &rarr; `medical_knowledge_topic.id`): Topic ID in repository
- `topic_title` (VARCHAR(200)): Topic heading
- `topic_url` (VARCHAR(500)): Canonical web address
- `relevance_score` (DOUBLE): Grounding match score (e.g., `1.0`)
- `retrieved_at` (TIMESTAMP): Retrieval timestamp

### Table 4.5: `ai_assessment_metadata`
Stores operational AI telemetry for monitoring and auditability.
- `id` (BIGINT, Primary Key)
- `assessment_id` (BIGINT, Foreign Key &rarr; `assessment.id`)
- `model_name` (VARCHAR(100)): E.g., `gemini-3.8-flash`
- `status` (VARCHAR(64)): `COMPLETED`, `FALLBACK`, `OVERRIDDEN`
- `prompt_tokens` (INT): Number of input tokens consumed
- `completion_tokens` (INT): Number of output tokens generated
- `latency_ms` (BIGINT): Total API round-trip duration in milliseconds
- `raw_response_hash` (VARCHAR(64)): SHA-256 hash of raw JSON response for integrity
- `error_message` (VARCHAR(500)): Failure message if API call encountered an error
- `created_at` (TIMESTAMP): Timestamp of inference

### Table 4.6: `assessment_audit`
Immutable audit log tracking every user action and API invocation.
- `id` (BIGINT, Primary Key)
- `reference_id` (VARCHAR(64), Indexed): Associated assessment reference
- `event_type` (VARCHAR(64)): E.g., `ASSESSMENT_CREATED`, `LOOKUP_BY_REFERENCE`
- `status` (VARCHAR(32)): `SUCCESS`, `FAILURE`, `VALIDATION_ERROR`
- `duration_ms` (BIGINT): End-to-end processing time
- `client_ip_hash` (VARCHAR(64)): SHA-256 hash of client IP (privacy-preserving)
- `created_at` (TIMESTAMP): Audit record timestamp

### Table 4.7 & 4.8: `medical_source` & `medical_knowledge_topic`
- **`medical_source`:**
  - `MEDLINEPLUS` &rarr; U.S. National Library of Medicine
  - `NHS` &rarr; UK National Health Service
  - `WHO` &rarr; World Health Organization
- **`medical_knowledge_topic`:** 14 pre-seeded clinical topics:
  1. `fever` - Fever Overview
  2. `cough` - Cough Overview
  3. `headache` - Headache Overview
  4. `shortness_of_breath` - Shortness of Breath (Dyspnea)
  5. `chest_pain` - Chest Pain Warning & Evaluation
  6. `abdominal_pain` - Abdominal Pain Overview
  7. `sore_throat` - Sore Throat & Pharyngitis
  8. `fatigue` - Fatigue Overview
  9. `common_cold` - Common Cold & Upper Respiratory Infection
  10. `flu_influenza` - Influenza (Flu) Clinical Guidance
  11. `hypertension` - High Blood Pressure & Hypertensive Urgency
  12. `diabetes_hyperglycemia` - Diabetes Symptoms & Hyperglycemia
  13. `stroke_warning_signs` - Stroke Symptoms (FAST Protocol)
  14. `allergic_reaction` - Allergic Reactions & Anaphylaxis Warnings

---

## 5. Reference ID Architecture & Lifecycle

1. **Generation:** In `AssessmentService.java`:
   ```java
   String datePart = LocalDate.now().format(DateTimeFormatter.BASIC_ISO_DATE); // 20261019
   String randomPart = UUID.randomUUID().toString().replace("-", "").substring(0, 5).toUpperCase();
   String referenceId = "MS-" + datePart + "-" + randomPart; // e.g., MS-20261019-PJRGX
   ```
2. **Persistence:** Written to `assessment.reference_id` with a `UNIQUE` index.
3. **Frontend Return:** Returned in `AssessmentResponseDto.referenceId` and displayed at the top of the Results page.
4. **Lookup Retrieval:** Anyone with the Reference ID can retrieve the assessment via `GET /api/v1/assessments/reference/{referenceId}` without exposing numeric primary keys.

---

## 6. Copy-Pasteable Read-Only Demonstration SQL Queries

Run these queries in PowerShell via `docker exec -it medisense-mysql mysql -uroot -proot medisense` or inside MySQL Workbench:

### Query 1: Verify Table Structure
```sql
SHOW TABLES;
```

### Query 2: Inspect Recent Assessments (Privacy-Safe)
```sql
SELECT 
    id, 
    reference_id, 
    triage_level, 
    possible_condition, 
    ai_status, 
    ai_model_name, 
    created_at 
FROM assessment 
ORDER BY id DESC 
LIMIT 5;
```

### Query 3: Find a Specific Assessment by Reference ID
```sql
SELECT 
    a.reference_id, 
    a.triage_level, 
    a.possible_condition, 
    a.recommended_care_level,
    a.created_at
FROM assessment a
WHERE a.reference_id = 'MS-20261019-PJRGX';
```

### Query 4: View Associated Symptoms for an Assessment
```sql
SELECT 
    s.id, 
    s.symptom_name, 
    s.symptom_code 
FROM assessment_symptom s
JOIN assessment a ON a.id = s.assessment_id
WHERE a.reference_id = 'MS-20261019-PJRGX';
```

### Query 5: View Grounded Guidance & Supporting Medical Sources
```sql
SELECT 
    g.guidance_type, 
    g.guidance_text, 
    g.supporting_source_title, 
    g.supporting_source_url 
FROM assessment_guidance g
JOIN assessment a ON a.id = g.assessment_id
WHERE a.reference_id = 'MS-20261019-PJRGX'
ORDER BY g.display_order ASC;
```

### Query 6: Inspect AI Token Consumption and API Latency
```sql
SELECT 
    m.model_name, 
    m.status, 
    m.prompt_tokens, 
    m.completion_tokens, 
    m.latency_ms, 
    m.created_at 
FROM ai_assessment_metadata m
JOIN assessment a ON a.id = m.assessment_id
WHERE a.reference_id = 'MS-20261019-PJRGX';
```

### Query 7: Audit Event Log
```sql
SELECT 
    event_type, 
    status, 
    duration_ms, 
    client_ip_hash, 
    created_at 
FROM assessment_audit 
WHERE reference_id = 'MS-20261019-PJRGX';
```

---

## 7. Connecting via MySQL Workbench (Optional GUI)

If you prefer to show examiners a graphical interface:

1. Download and install **MySQL Workbench** from `https://dev.mysql.com/downloads/workbench/` (official free tool from Oracle).
2. Click the **"+"** icon next to *MySQL Connections*.
3. Configure the connection parameters:
   - **Connection Name:** `MediSense Local Docker`
   - **Connection Method:** `Standard (TCP/IP)`
   - **Hostname:** `127.0.0.1`
   - **Port:** `3307` *(Host published port)*
   - **Username:** `root`
   - **Password:** Click *Store in Vault...* and enter `root`
   - **Default Schema:** `medisense`
4. Click **Test Connection**. It will display *"Successfully made the MySQL connection"*.
5. Click **OK**, open the connection, and run the queries listed in Section 6.

---

## 8. Privacy & Security Best Practices for Live Demonstrations

When showing examiners database records on a projector or shared screen:
- **Never run `SELECT * FROM assessment;`** because `reported_text` may contain personal narrative statements.
- Always use explicit column selections (`SELECT id, reference_id, triage_level, possible_condition FROM assessment...`).
- Notice that `assessment_audit.client_ip_hash` stores a SHA-256 cryptographic hash rather than cleartext IP addresses, demonstrating compliant privacy engineering.
