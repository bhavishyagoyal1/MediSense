-- Flyway Migration V2: Medical Knowledge Base, Provenance, and AI Assessment Metadata

-- 1. Table: Medical Sources
CREATE TABLE IF NOT EXISTS medical_source (
    id VARCHAR(64) PRIMARY KEY,
    name VARCHAR(150) NOT NULL,
    publisher VARCHAR(150) NOT NULL,
    base_url VARCHAR(255) NOT NULL,
    license_terms VARCHAR(255) NOT NULL,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP NOT NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 2. Table: Curated Medical Knowledge Topics
CREATE TABLE IF NOT EXISTS medical_knowledge_topic (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    source_id VARCHAR(64) NOT NULL,
    topic_code VARCHAR(100) NOT NULL UNIQUE,
    title VARCHAR(200) NOT NULL,
    canonical_url VARCHAR(500) NOT NULL,
    last_reviewed_date VARCHAR(64) NULL,
    summary TEXT NOT NULL,
    key_symptoms VARCHAR(500) NOT NULL,
    recommended_actions TEXT NOT NULL,
    red_flags TEXT NOT NULL,
    content_hash VARCHAR(64) NOT NULL,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP NOT NULL,
    CONSTRAINT fk_topic_source
        FOREIGN KEY (source_id) REFERENCES medical_source (id)
        ON DELETE CASCADE,
    INDEX idx_topic_code (topic_code),
    INDEX idx_topic_source (source_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 3. Table: Assessment to Source Provenance Link
CREATE TABLE IF NOT EXISTS assessment_source_provenance (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    assessment_id BIGINT NOT NULL,
    source_id VARCHAR(64) NOT NULL,
    topic_id BIGINT NOT NULL,
    topic_title VARCHAR(200) NOT NULL,
    topic_url VARCHAR(500) NOT NULL,
    relevance_score DOUBLE NOT NULL DEFAULT 1.0,
    retrieved_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP NOT NULL,
    CONSTRAINT fk_prov_assessment
        FOREIGN KEY (assessment_id) REFERENCES assessment (id)
        ON DELETE CASCADE,
    CONSTRAINT fk_prov_source
        FOREIGN KEY (source_id) REFERENCES medical_source (id)
        ON DELETE CASCADE,
    CONSTRAINT fk_prov_topic
        FOREIGN KEY (topic_id) REFERENCES medical_knowledge_topic (id)
        ON DELETE CASCADE,
    INDEX idx_prov_assessment (assessment_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 4. Table: AI Assessment Metadata
CREATE TABLE IF NOT EXISTS ai_assessment_metadata (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    assessment_id BIGINT NOT NULL,
    model_name VARCHAR(100) NOT NULL,
    status VARCHAR(64) NOT NULL,
    prompt_tokens INT NULL,
    completion_tokens INT NULL,
    latency_ms BIGINT NULL,
    raw_response_hash VARCHAR(64) NULL,
    error_message VARCHAR(500) NULL,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP NOT NULL,
    CONSTRAINT fk_ai_meta_assessment
        FOREIGN KEY (assessment_id) REFERENCES assessment (id)
        ON DELETE CASCADE,
    INDEX idx_ai_meta_assessment (assessment_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 5. Extend assessment table for AI provenance (ANSI SQL compatible separate statements)
ALTER TABLE assessment ADD COLUMN ai_status VARCHAR(64) NULL DEFAULT 'PREDICTION_UNAVAILABLE';
ALTER TABLE assessment ADD COLUMN ai_model_name VARCHAR(100) NULL;
ALTER TABLE assessment ADD COLUMN recommended_care_level VARCHAR(64) NULL;
ALTER TABLE assessment ADD COLUMN ai_limitations TEXT NULL;

-- 6. Extend assessment_guidance for source attribution and clinical rationale
ALTER TABLE assessment_guidance ADD COLUMN supporting_source_title VARCHAR(255) NULL;
ALTER TABLE assessment_guidance ADD COLUMN supporting_source_url VARCHAR(500) NULL;
ALTER TABLE assessment_guidance ADD COLUMN purpose TEXT NULL;
ALTER TABLE assessment_guidance ADD COLUMN warning_or_limitation TEXT NULL;

-- 7. Seed Authoritative Medical Sources
INSERT IGNORE INTO medical_source (id, name, publisher, base_url, license_terms) VALUES
('MEDLINEPLUS', 'MedlinePlus Health Information', 'U.S. National Library of Medicine / National Institutes of Health', 'https://medlineplus.gov/', 'U.S. Government Public Domain Information'),
('NHS_UK', 'NHS Health A to Z & Conditions', 'NHS England', 'https://www.nhs.uk/conditions/', 'Open Government Licence v3.0 (Crown Copyright)'),
('WHO', 'World Health Organization Health Topics', 'World Health Organization', 'https://www.who.int/health-topics', 'WHO Open Access (CC BY-NC-SA 3.0 IGO)');

-- 8. Seed Traceable Curated Medical Topics (Verified Authoritative URLs & Guidance)
INSERT IGNORE INTO medical_knowledge_topic
(source_id, topic_code, title, canonical_url, last_reviewed_date, summary, key_symptoms, recommended_actions, red_flags, content_hash)
VALUES
('MEDLINEPLUS', 'chest-pain', 'Chest Pain Overview', 'https://medlineplus.gov/chestpain.html', '2023-08-15',
 'Chest pain is a discomfort or pain that you feel anywhere along the front of your body between your neck and upper abdomen. It is a critical warning sign that requires immediate emergency evaluation to rule out acute coronary syndrome.',
 'chest pain, chest tightness, chest pressure, shortness of breath, left arm pain',
 'Call emergency services (911/112) immediately; Rest in an upright seated position; Do not drive yourself to the hospital.',
 'Crushing pressure, pain radiating to jaw or left arm, severe shortness of breath, sudden sweating or syncope',
 'hash_medlineplus_chest_pain_01'),

('NHS_UK', 'shortness-of-breath', 'Shortness of breath', 'https://www.nhs.uk/conditions/shortness-of-breath/', '2023-11-20',
 'Shortness of breath (breathlessness or dyspnoea) can be caused by many conditions, ranging from respiratory infections or asthma to cardiovascular emergencies. Sudden or severe difficulty breathing is a medical emergency.',
 'shortness of breath, difficulty breathing, wheezing, gasping, breathlessness',
 'Sit upright in a comfortable position; Use prescribed rescue inhaler if diagnosed with asthma; Seek urgent clinical care.',
 'Sudden onset breathlessness, inability to speak full sentences, blue lips or fingers, chest pain or confusion',
 'hash_nhs_shortness_of_breath_01'),

('MEDLINEPLUS', 'fever-adults', 'Fever in Adults', 'https://medlineplus.gov/fever.html', '2023-09-12',
 'A fever is a temporary increase in your body temperature, often due to an illness. For an adult, a fever may be uncomfortable, but usually is not dangerous unless it rises above 103 F (39.4 C) or persists beyond 3 days.',
 'fever, high temperature, chills, sweating, body aches',
 'Stay well hydrated with water, oral rehydration solutions, or clear broths; Rest in a cool, comfortable environment; Consider over-the-counter antipyretics (acetaminophen or ibuprofen) if appropriate and not contraindicated.',
 'Temperature exceeding 103 F (39.4 C), fever persisting more than 3 consecutive days, stiff neck, severe headache, confusion, or difficulty breathing',
 'hash_medlineplus_fever_01'),

('NHS_UK', 'cough', 'Cough in Adults', 'https://www.nhs.uk/conditions/cough/', '2023-10-05',
 'A cough is a reflex action to clear your airways of mucus and irritants. Most acute coughs are caused by viral respiratory infections such as colds or flu and typically clear up within 3 to 4 weeks.',
 'cough, dry cough, phlegm, throat clearing, chest congestion',
 'Drink plenty of warm fluids; Try a teaspoon of honey (for adults and children over 1 year) to soothe airway irritation; Rest and avoid tobacco smoke or respiratory irritants.',
 'Coughing up blood (hemoptysis), persistent chest pain, shortness of breath, high unexplained fever, or a cough lasting longer than 3 weeks',
 'hash_nhs_cough_01'),

('MEDLINEPLUS', 'headache', 'Headache Overview', 'https://medlineplus.gov/headache.html', '2023-07-28',
 'Headaches are among the most common nervous system disorders. Most headaches are primary (tension, migraine) and respond to rest and hydration, but sudden severe headaches can indicate serious conditions.',
 'headache, throbbing head, tension, temple pain, migraine',
 'Rest in a quiet, dark room; Apply a cool compress to your forehead; Ensure regular hydration and avoid known triggers (skipping meals, bright glare, excessive screen time).',
 'Sudden thunderclap headache reaching maximum severity in seconds, headache with stiff neck and high fever, headache with sudden confusion, speech difficulty, or numbness',
 'hash_medlineplus_headache_01'),

('NHS_UK', 'sore-throat', 'Sore Throat', 'https://www.nhs.uk/conditions/sore-throat/', '2023-06-18',
 'A sore throat is very common and usually nothing to worry about. Most cases are caused by common viral infections and improve within one week without antibiotics.',
 'sore throat, pain swallowing, scratchy throat, swollen glands',
 'Gargle with warm, salty water (adults only); Drink plenty of cool or warm fluids; Suck on lozenges or hard candies; Rest adequately.',
 'Difficulty breathing or swallowing saliva (drooling), high fever, severe one-sided throat pain, or symptoms lasting longer than 10 to 14 days',
 'hash_nhs_sore_throat_01'),

('MEDLINEPLUS', 'dizziness-vertigo', 'Dizziness and Vertigo', 'https://medlineplus.gov/dizzinessandvertigo.html', '2023-05-14',
 'Dizziness is a feeling of being lightheaded, woozy, or off-balance. Vertigo creates the false sensation that you or your surroundings are spinning. Common causes include inner ear disorders, dehydration, or medication effects.',
 'dizziness, vertigo, spinning, lightheadedness, loss of balance',
 'Sit or lie down immediately when feeling dizzy; Avoid sudden position changes; Hydrate with water; Do not operate machinery or drive while dizzy.',
 'Dizziness accompanied by sudden chest pain, shortness of breath, sudden numbness or weakness on one side of body, slurred speech, or loss of consciousness',
 'hash_medlineplus_dizziness_01'),

('WHO', 'cardiovascular-warning', 'Cardiovascular Diseases Warning Guide', 'https://www.who.int/health-topics/cardiovascular-diseases', '2023-12-01',
 'Cardiovascular diseases are the leading cause of death globally. Recognizing early warning signs of acute coronary events and stroke is essential for timely life-saving interventions.',
 'chest pain, chest pressure, shortness of breath, radiating arm pain, cold sweat',
 'Recognize early ischemic markers; Call local emergency response numbers immediately; Avoid physical exertion.',
 'Chest discomfort persisting more than a few minutes, pain radiating to neck, shoulder, or back, lightheadedness, cold sweats',
 'hash_who_cvd_01');
