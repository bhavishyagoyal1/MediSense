package com.medisense.repository;

import com.medisense.model.*;
import org.springframework.dao.EmptyResultDataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Repository;

import java.sql.PreparedStatement;
import java.sql.Statement;
import java.sql.Timestamp;
import java.sql.Types;
import java.util.List;
import java.util.Optional;

@Repository
public class JdbcAssessmentRepository implements AssessmentRepository {

    private final JdbcTemplate jdbcTemplate;

    public JdbcAssessmentRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    private final RowMapper<Assessment> assessmentRowMapper = (rs, rowNum) -> {
        Assessment a = new Assessment();
        a.setId(rs.getLong("id"));
        a.setReferenceId(rs.getString("reference_id"));
        a.setReportedText(rs.getString("reported_text"));
        a.setOnsetDuration(rs.getString("onset_duration"));
        a.setSeverity(rs.getString("severity"));

        String triageStr = rs.getString("triage_level");
        if (triageStr != null) {
            try {
                a.setTriageLevel(TriageLevel.valueOf(triageStr));
            } catch (IllegalArgumentException e) {
                a.setTriageLevel(TriageLevel.MODERATE);
            }
        }

        a.setTriageExplanation(rs.getString("triage_explanation"));

        String predStatusStr = rs.getString("prediction_status");
        if (predStatusStr != null) {
            try {
                a.setPredictionStatus(PredictionStatus.valueOf(predStatusStr));
            } catch (IllegalArgumentException e) {
                a.setPredictionStatus(PredictionStatus.PREDICTION_UNAVAILABLE);
            }
        }

        a.setPossibleCondition(rs.getString("possible_condition"));

        double conf = rs.getDouble("model_confidence");
        if (!rs.wasNull()) {
            a.setModelConfidence(conf);
        }

        a.setModelVersion(rs.getString("model_version"));
        a.setAiStatus(rs.getString("ai_status"));
        a.setAiModelName(rs.getString("ai_model_name"));
        a.setRecommendedCareLevel(rs.getString("recommended_care_level"));
        a.setAiLimitations(rs.getString("ai_limitations"));

        try {
            long patientId = rs.getLong("patient_id");
            if (!rs.wasNull()) {
                a.setPatientId(patientId);
            }
        } catch (Exception ignored) {
        }

        try {
            a.setEvidenceStatus(rs.getString("evidence_status"));
        } catch (Exception ignored) {
        }

        Timestamp created = rs.getTimestamp("created_at");
        if (created != null) {
            a.setCreatedAt(created.toLocalDateTime());
        }
        Timestamp updated = rs.getTimestamp("updated_at");
        if (updated != null) {
            a.setUpdatedAt(updated.toLocalDateTime());
        }
        return a;
    };

    private final RowMapper<AssessmentSymptom> symptomRowMapper = (rs, rowNum) -> {
        AssessmentSymptom s = new AssessmentSymptom();
        s.setId(rs.getLong("id"));
        s.setAssessmentId(rs.getLong("assessment_id"));
        s.setSymptomCode(rs.getString("symptom_code"));
        s.setSymptomName(rs.getString("symptom_name"));
        return s;
    };

    private final RowMapper<AssessmentGuidance> guidanceRowMapper = (rs, rowNum) -> {
        AssessmentGuidance g = new AssessmentGuidance();
        g.setId(rs.getLong("id"));
        g.setAssessmentId(rs.getLong("assessment_id"));
        g.setGuidanceType(rs.getString("guidance_type"));
        g.setGuidanceText(rs.getString("guidance_text"));
        g.setDisplayOrder(rs.getInt("display_order"));
        g.setSupportingSourceTitle(rs.getString("supporting_source_title"));
        g.setSupportingSourceUrl(rs.getString("supporting_source_url"));
        g.setPurpose(rs.getString("purpose"));
        g.setWarningOrLimitation(rs.getString("warning_or_limitation"));
        try {
            g.setVerificationStatus(rs.getString("verification_status"));
        } catch (Exception ignored) {
        }
        return g;
    };

    private final RowMapper<Patient> patientRowMapper = (rs, rowNum) -> {
        Patient p = new Patient();
        p.setId(rs.getLong("id"));
        p.setExternalId(rs.getString("external_id"));
        p.setDisplayName(rs.getString("display_name"));
        p.setAnonymous(rs.getBoolean("is_anonymous"));
        Timestamp created = rs.getTimestamp("created_at");
        if (created != null) p.setCreatedAt(created.toInstant());
        Timestamp updated = rs.getTimestamp("updated_at");
        if (updated != null) p.setUpdatedAt(updated.toInstant());
        return p;
    };

    private final RowMapper<AssessmentPatientContext> contextRowMapper = (rs, rowNum) -> {
        AssessmentPatientContext ctx = new AssessmentPatientContext();
        ctx.setId(rs.getLong("id"));
        ctx.setAssessmentId(rs.getLong("assessment_id"));

        long pId = rs.getLong("patient_id");
        if (!rs.wasNull()) ctx.setPatientId(pId);

        ctx.setAge(rs.getInt("age"));
        ctx.setAgeUnit(rs.getString("age_unit"));
        ctx.setBiologicalSex(rs.getString("biological_sex"));
        ctx.setPregnancyStatus(rs.getString("pregnancy_status"));
        ctx.setMedicalConditions(rs.getString("medical_conditions"));
        ctx.setCurrentMedications(rs.getString("current_medications"));
        ctx.setAllergies(rs.getString("allergies"));
        ctx.setImmuneCompromised(rs.getBoolean("immune_compromised"));
        ctx.setPreviousEpisodes(rs.getBoolean("previous_episodes"));

        double temp = rs.getDouble("temperature_celsius");
        if (!rs.wasNull()) ctx.setTemperatureCelsius(temp);

        int hr = rs.getInt("heart_rate_bpm");
        if (!rs.wasNull()) ctx.setHeartRateBpm(hr);

        ctx.setBloodPressure(rs.getString("blood_pressure"));
        ctx.setBodyArea(rs.getString("body_area"));
        ctx.setSymptomTrend(rs.getString("symptom_trend"));
        ctx.setAiConsentGiven(rs.getBoolean("ai_consent_given"));

        Timestamp created = rs.getTimestamp("created_at");
        if (created != null) ctx.setCreatedAt(created.toInstant());

        return ctx;
    };

    @Override
    public Long saveAssessment(Assessment assessment) {
        String sql = "INSERT INTO assessment (reference_id, reported_text, onset_duration, severity, " +
                "triage_level, triage_explanation, prediction_status, possible_condition, model_confidence, " +
                "model_version, ai_status, ai_model_name, recommended_care_level, ai_limitations, patient_id, evidence_status) " +
                "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";

        KeyHolder keyHolder = new GeneratedKeyHolder();

        jdbcTemplate.update(connection -> {
            PreparedStatement ps = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS);
            ps.setString(1, assessment.getReferenceId());
            ps.setString(2, assessment.getReportedText());
            ps.setString(3, assessment.getOnsetDuration());
            ps.setString(4, assessment.getSeverity());
            ps.setString(5, assessment.getTriageLevel() != null ? assessment.getTriageLevel().name() : "MODERATE");
            ps.setString(6, assessment.getTriageExplanation());
            ps.setString(7, assessment.getPredictionStatus() != null ? assessment.getPredictionStatus().name() : "PREDICTION_UNAVAILABLE");
            ps.setString(8, assessment.getPossibleCondition());
            if (assessment.getModelConfidence() != null) {
                ps.setDouble(9, assessment.getModelConfidence());
            } else {
                ps.setNull(9, Types.DOUBLE);
            }
            ps.setString(10, assessment.getModelVersion());
            ps.setString(11, assessment.getAiStatus() != null ? assessment.getAiStatus() : "PREDICTION_UNAVAILABLE");
            ps.setString(12, assessment.getAiModelName());
            ps.setString(13, assessment.getRecommendedCareLevel());
            ps.setString(14, assessment.getAiLimitations());

            if (assessment.getPatientId() != null) {
                ps.setLong(15, assessment.getPatientId());
            } else {
                ps.setNull(15, Types.BIGINT);
            }
            ps.setString(16, assessment.getEvidenceStatus() != null ? assessment.getEvidenceStatus() : "LOCAL_CURATED");

            return ps;
        }, keyHolder);

        Number key = extractGeneratedKey(keyHolder);
        if (key != null) {
            assessment.setId(key.longValue());
            return key.longValue();
        }
        return null;
    }

    @Override
    public void saveSymptoms(Long assessmentId, List<AssessmentSymptom> symptoms) {
        if (symptoms == null || symptoms.isEmpty()) {
            return;
        }
        String sql = "INSERT INTO assessment_symptom (assessment_id, symptom_code, symptom_name) VALUES (?, ?, ?)";
        for (AssessmentSymptom s : symptoms) {
            jdbcTemplate.update(sql, assessmentId, s.getSymptomCode(), s.getSymptomName());
        }
    }

    @Override
    public void saveGuidance(Long assessmentId, List<AssessmentGuidance> guidanceList) {
        if (guidanceList == null || guidanceList.isEmpty()) {
            return;
        }
        String sql = "INSERT INTO assessment_guidance " +
                "(assessment_id, guidance_type, guidance_text, display_order, supporting_source_title, supporting_source_url, purpose, warning_or_limitation, verification_status) " +
                "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)";
        for (AssessmentGuidance g : guidanceList) {
            jdbcTemplate.update(sql,
                    assessmentId,
                    g.getGuidanceType(),
                    g.getGuidanceText(),
                    g.getDisplayOrder(),
                    g.getSupportingSourceTitle(),
                    g.getSupportingSourceUrl(),
                    g.getPurpose(),
                    g.getWarningOrLimitation(),
                    g.getVerificationStatus() != null ? g.getVerificationStatus() : "CURATED_LOCAL"
            );
        }
    }

    @Override
    public Long savePatient(Patient patient) {
        if (patient == null) return null;
        String sql = "INSERT INTO patient (external_id, display_name, is_anonymous) VALUES (?, ?, ?)";
        KeyHolder keyHolder = new GeneratedKeyHolder();
        jdbcTemplate.update(conn -> {
            PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS);
            ps.setString(1, patient.getExternalId());
            ps.setString(2, patient.getDisplayName());
            ps.setBoolean(3, patient.isAnonymous());
            return ps;
        }, keyHolder);

        Number key = extractGeneratedKey(keyHolder);
        if (key != null) {
            patient.setId(key.longValue());
            return key.longValue();
        }
        return null;
    }

    @Override
    public Optional<Patient> findPatientById(Long id) {
        if (id == null) return Optional.empty();
        String sql = "SELECT * FROM patient WHERE id = ?";
        try {
            return Optional.ofNullable(jdbcTemplate.queryForObject(sql, patientRowMapper, id));
        } catch (EmptyResultDataAccessException e) {
            return Optional.empty();
        }
    }

    @Override
    public void savePatientContext(AssessmentPatientContext ctx) {
        if (ctx == null || ctx.getAssessmentId() == null) return;
        String sql = "INSERT INTO assessment_patient_context (" +
                "assessment_id, patient_id, age, age_unit, biological_sex, pregnancy_status, " +
                "medical_conditions, current_medications, allergies, immune_compromised, previous_episodes, " +
                "temperature_celsius, heart_rate_bpm, blood_pressure, body_area, symptom_trend, ai_consent_given) " +
                "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";

        jdbcTemplate.update(sql,
                ctx.getAssessmentId(),
                ctx.getPatientId(),
                ctx.getAge(),
                ctx.getAgeUnit() != null ? ctx.getAgeUnit() : "YEARS",
                ctx.getBiologicalSex(),
                ctx.getPregnancyStatus(),
                ctx.getMedicalConditions(),
                ctx.getCurrentMedications(),
                ctx.getAllergies(),
                ctx.getImmuneCompromised() != null ? ctx.getImmuneCompromised() : false,
                ctx.getPreviousEpisodes() != null ? ctx.getPreviousEpisodes() : false,
                ctx.getTemperatureCelsius(),
                ctx.getHeartRateBpm(),
                ctx.getBloodPressure(),
                ctx.getBodyArea(),
                ctx.getSymptomTrend(),
                ctx.isAiConsentGiven()
        );
    }

    @Override
    public Optional<AssessmentPatientContext> findPatientContextByAssessmentId(Long assessmentId) {
        if (assessmentId == null) return Optional.empty();
        String sql = "SELECT * FROM assessment_patient_context WHERE assessment_id = ?";
        try {
            return Optional.ofNullable(jdbcTemplate.queryForObject(sql, contextRowMapper, assessmentId));
        } catch (EmptyResultDataAccessException e) {
            return Optional.empty();
        }
    }

    @Override
    public Optional<Assessment> findById(Long id) {
        String sql = "SELECT * FROM assessment WHERE id = ?";
        try {
            Assessment assessment = jdbcTemplate.queryForObject(sql, assessmentRowMapper, id);
            if (assessment != null) {
                assessment.setSymptoms(findSymptomsByAssessmentId(id));
                assessment.setGuidance(findGuidanceByAssessmentId(id));
                findPatientContextByAssessmentId(id).ifPresent(assessment::setPatientContext);
            }
            return Optional.ofNullable(assessment);
        } catch (EmptyResultDataAccessException e) {
            return Optional.empty();
        }
    }

    @Override
    public Optional<Assessment> findByReferenceId(String referenceId) {
        String sql = "SELECT * FROM assessment WHERE reference_id = ?";
        try {
            Assessment assessment = jdbcTemplate.queryForObject(sql, assessmentRowMapper, referenceId);
            if (assessment != null) {
                assessment.setSymptoms(findSymptomsByAssessmentId(assessment.getId()));
                assessment.setGuidance(findGuidanceByAssessmentId(assessment.getId()));
                findPatientContextByAssessmentId(assessment.getId()).ifPresent(assessment::setPatientContext);
            }
            return Optional.ofNullable(assessment);
        } catch (EmptyResultDataAccessException e) {
            return Optional.empty();
        }
    }

    @Override
    public List<Assessment> findAll(int offset, int limit) {
        String sql = "SELECT * FROM assessment ORDER BY created_at DESC LIMIT ? OFFSET ?";
        List<Assessment> list = jdbcTemplate.query(sql, assessmentRowMapper, limit, offset);
        for (Assessment a : list) {
            a.setSymptoms(findSymptomsByAssessmentId(a.getId()));
            a.setGuidance(findGuidanceByAssessmentId(a.getId()));
            findPatientContextByAssessmentId(a.getId()).ifPresent(a::setPatientContext);
        }
        return list;
    }

    @Override
    public List<AssessmentSymptom> findSymptomsByAssessmentId(Long assessmentId) {
        String sql = "SELECT * FROM assessment_symptom WHERE assessment_id = ? ORDER BY id ASC";
        return jdbcTemplate.query(sql, symptomRowMapper, assessmentId);
    }

    @Override
    public List<AssessmentGuidance> findGuidanceByAssessmentId(Long assessmentId) {
        String sql = "SELECT * FROM assessment_guidance WHERE assessment_id = ? ORDER BY display_order ASC, id ASC";
        return jdbcTemplate.query(sql, guidanceRowMapper, assessmentId);
    }

    private Number extractGeneratedKey(KeyHolder keyHolder) {
        if (keyHolder.getKeys() != null) {
            Object idVal = keyHolder.getKeys().get("id");
            if (idVal == null) {
                idVal = keyHolder.getKeys().get("ID");
            }
            if (idVal instanceof Number) {
                return (Number) idVal;
            }
        }
        if (keyHolder.getKeyList() != null && !keyHolder.getKeyList().isEmpty()) {
            for (Object val : keyHolder.getKeyList().get(0).values()) {
                if (val instanceof Number) {
                    return (Number) val;
                }
            }
        }
        return null;
    }
}
