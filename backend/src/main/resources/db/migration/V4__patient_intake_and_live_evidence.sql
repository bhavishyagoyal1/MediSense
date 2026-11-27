-- ==============================================================================
-- MediSense Database Migration V4: Patient Intake & Live Evidence Provenance
-- Preserves all existing records in assessment, assessment_guidance, etc.
-- ==============================================================================

-- 1. Normalized Patient Table
CREATE TABLE IF NOT EXISTS patient (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    external_id VARCHAR(64) NOT NULL UNIQUE,
    display_name VARCHAR(150) NULL,
    is_anonymous BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP NOT NULL,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP NOT NULL,
    INDEX idx_patient_external (external_id),
    INDEX idx_patient_created (created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 2. Immutable Clinical Patient Context Snapshot associated with each assessment
CREATE TABLE IF NOT EXISTS assessment_patient_context (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    assessment_id BIGINT NOT NULL,
    patient_id BIGINT NULL,
    age INT NOT NULL,
    age_unit VARCHAR(16) NOT NULL DEFAULT 'YEARS',
    biological_sex VARCHAR(32) NULL,
    pregnancy_status VARCHAR(64) NULL,
    medical_conditions TEXT NULL,
    current_medications TEXT NULL,
    allergies TEXT NULL,
    immune_compromised BOOLEAN DEFAULT FALSE,
    previous_episodes BOOLEAN DEFAULT FALSE,
    temperature_celsius DOUBLE NULL,
    heart_rate_bpm INT NULL,
    blood_pressure VARCHAR(32) NULL,
    body_area VARCHAR(64) NULL,
    symptom_trend VARCHAR(32) NULL,
    ai_consent_given BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP NOT NULL,
    CONSTRAINT fk_context_assessment FOREIGN KEY (assessment_id) REFERENCES assessment (id) ON DELETE CASCADE,
    CONSTRAINT fk_context_patient FOREIGN KEY (patient_id) REFERENCES patient (id) ON DELETE SET NULL,
    INDEX idx_context_assessment (assessment_id),
    INDEX idx_context_patient (patient_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 3. Add patient foreign key and evidence status columns to assessment table
ALTER TABLE assessment ADD COLUMN patient_id BIGINT NULL;
ALTER TABLE assessment ADD COLUMN evidence_status VARCHAR(64) NULL DEFAULT 'LOCAL_CURATED';

-- 4. Add provenance metadata to assessment_source_provenance
ALTER TABLE assessment_source_provenance MODIFY COLUMN topic_id BIGINT NULL;
ALTER TABLE assessment_source_provenance ADD COLUMN source_type VARCHAR(32) NULL DEFAULT 'LOCAL_CURATED';
ALTER TABLE assessment_source_provenance ADD COLUMN verification_status VARCHAR(64) NULL DEFAULT 'CURATED_LOCAL';
ALTER TABLE assessment_source_provenance ADD COLUMN evidence_snippet TEXT NULL;

-- 5. Add verification status to assessment_guidance
ALTER TABLE assessment_guidance ADD COLUMN verification_status VARCHAR(64) NULL DEFAULT 'CURATED_LOCAL';
