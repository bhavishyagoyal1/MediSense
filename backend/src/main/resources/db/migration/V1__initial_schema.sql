-- Flyway Migration V1: Initial Schema for MediSense Health Assistant

CREATE TABLE IF NOT EXISTS assessment (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    reference_id VARCHAR(64) NOT NULL UNIQUE,
    reported_text TEXT,
    onset_duration VARCHAR(64) NOT NULL,
    severity VARCHAR(32) NOT NULL,
    triage_level VARCHAR(32) NOT NULL,
    triage_explanation TEXT NOT NULL,
    prediction_status VARCHAR(64) NOT NULL,
    possible_condition VARCHAR(255) NULL,
    model_confidence DOUBLE NULL,
    model_version VARCHAR(64) NULL,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP NOT NULL,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP NOT NULL,
    INDEX idx_assessment_reference (reference_id),
    INDEX idx_assessment_created (created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS assessment_symptom (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    assessment_id BIGINT NOT NULL,
    symptom_code VARCHAR(100) NULL,
    symptom_name VARCHAR(150) NOT NULL,
    CONSTRAINT fk_symptom_assessment
        FOREIGN KEY (assessment_id) REFERENCES assessment (id)
        ON DELETE CASCADE,
    INDEX idx_symptom_assessment_id (assessment_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS assessment_guidance (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    assessment_id BIGINT NOT NULL,
    guidance_type VARCHAR(64) NOT NULL,
    guidance_text TEXT NOT NULL,
    display_order INT NOT NULL DEFAULT 0,
    CONSTRAINT fk_guidance_assessment
        FOREIGN KEY (assessment_id) REFERENCES assessment (id)
        ON DELETE CASCADE,
    INDEX idx_guidance_assessment_id (assessment_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS assessment_audit (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    reference_id VARCHAR(64) NULL,
    event_type VARCHAR(64) NOT NULL,
    status VARCHAR(32) NOT NULL,
    duration_ms BIGINT NULL,
    error_category VARCHAR(128) NULL,
    client_ip_hash VARCHAR(64) NULL,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP NOT NULL,
    INDEX idx_audit_ref (reference_id),
    INDEX idx_audit_event (event_type),
    INDEX idx_audit_created (created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
