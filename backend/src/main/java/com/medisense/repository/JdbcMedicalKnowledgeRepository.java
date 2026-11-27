package com.medisense.repository;

import com.medisense.model.AiAssessmentMetadata;
import com.medisense.model.AssessmentSourceProvenance;
import com.medisense.model.MedicalKnowledgeTopic;
import com.medisense.model.MedicalSource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import java.util.*;

@Repository
public class JdbcMedicalKnowledgeRepository implements MedicalKnowledgeRepository {

    private final JdbcTemplate jdbcTemplate;

    public JdbcMedicalKnowledgeRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    private final RowMapper<MedicalSource> sourceRowMapper = (rs, rowNum) -> {
        MedicalSource s = new MedicalSource();
        s.setId(rs.getString("id"));
        s.setName(rs.getString("name"));
        s.setPublisher(rs.getString("publisher"));
        s.setBaseUrl(rs.getString("base_url"));
        s.setLicenseTerms(rs.getString("license_terms"));
        if (rs.getTimestamp("created_at") != null) {
            s.setCreatedAt(rs.getTimestamp("created_at").toLocalDateTime());
        }
        return s;
    };

    private final RowMapper<MedicalKnowledgeTopic> topicRowMapper = (rs, rowNum) -> {
        MedicalKnowledgeTopic t = new MedicalKnowledgeTopic();
        t.setId(rs.getLong("id"));
        t.setSourceId(rs.getString("source_id"));
        t.setTopicCode(rs.getString("topic_code"));
        t.setTitle(rs.getString("title"));
        t.setCanonicalUrl(rs.getString("canonical_url"));
        t.setLastReviewedDate(rs.getString("last_reviewed_date"));
        t.setSummary(rs.getString("summary"));
        t.setKeySymptoms(rs.getString("key_symptoms"));
        t.setRecommendedActions(rs.getString("recommended_actions"));
        t.setRedFlags(rs.getString("red_flags"));
        t.setContentHash(rs.getString("content_hash"));
        if (rs.getTimestamp("created_at") != null) {
            t.setCreatedAt(rs.getTimestamp("created_at").toLocalDateTime());
        }
        return t;
    };

    private final RowMapper<AssessmentSourceProvenance> provenanceRowMapper = (rs, rowNum) -> {
        AssessmentSourceProvenance p = new AssessmentSourceProvenance();
        p.setId(rs.getLong("id"));
        p.setAssessmentId(rs.getLong("assessment_id"));
        p.setSourceId(rs.getString("source_id"));
        p.setTopicId(rs.getLong("topic_id"));
        p.setTopicTitle(rs.getString("topic_title"));
        p.setTopicUrl(rs.getString("topic_url"));
        p.setRelevanceScore(rs.getDouble("relevance_score"));
        try {
            p.setSourceType(rs.getString("source_type"));
            p.setVerificationStatus(rs.getString("verification_status"));
            p.setEvidenceSnippet(rs.getString("evidence_snippet"));
        } catch (Exception ignored) {
        }
        if (rs.getTimestamp("retrieved_at") != null) {
            p.setRetrievedAt(rs.getTimestamp("retrieved_at").toLocalDateTime());
        }
        return p;
    };

    private final RowMapper<AiAssessmentMetadata> aiMetadataRowMapper = (rs, rowNum) -> {
        AiAssessmentMetadata m = new AiAssessmentMetadata();
        m.setId(rs.getLong("id"));
        m.setAssessmentId(rs.getLong("assessment_id"));
        m.setModelName(rs.getString("model_name"));
        m.setStatus(rs.getString("status"));
        m.setPromptTokens(rs.getObject("prompt_tokens", Integer.class));
        m.setCompletionTokens(rs.getObject("completion_tokens", Integer.class));
        m.setLatencyMs(rs.getObject("latency_ms", Long.class));
        m.setRawResponseHash(rs.getString("raw_response_hash"));
        m.setErrorMessage(rs.getString("error_message"));
        if (rs.getTimestamp("created_at") != null) {
            m.setCreatedAt(rs.getTimestamp("created_at").toLocalDateTime());
        }
        return m;
    };

    @Override
    public List<MedicalKnowledgeTopic> findTopicsBySymptoms(List<String> symptoms, String narrative) {
        List<MedicalKnowledgeTopic> allTopics = getAllTopics();
        if (allTopics.isEmpty()) {
            return Collections.emptyList();
        }

        // Normalize structured symptoms
        Set<String> normalizedSymptoms = new LinkedHashSet<>();
        if (symptoms != null) {
            for (String s : symptoms) {
                if (s != null && !s.trim().isEmpty()) {
                    normalizedSymptoms.add(s.trim().toLowerCase(Locale.ROOT).replace('_', ' ').replace('-', ' '));
                }
            }
        }

        String normalizedNarrative = narrative != null ? narrative.toLowerCase(Locale.ROOT) : "";

        List<MedicalKnowledgeTopic> matched = new ArrayList<>();
        for (MedicalKnowledgeTopic topic : allTopics) {
            boolean topicMatches = false;

            // 1. Check topic code match (e.g. "chest-pain" or "fever-adults")
            String cleanCode = topic.getTopicCode() != null ? topic.getTopicCode().toLowerCase(Locale.ROOT).replace('-', ' ') : "";
            if (!cleanCode.isEmpty()) {
                if (normalizedSymptoms.contains(cleanCode) || normalizedNarrative.contains(cleanCode)) {
                    topicMatches = true;
                }
            }

            // 2. Check clinical key symptoms by individual clinical phrases (NOT isolated single words)
            if (!topicMatches && topic.getKeySymptoms() != null && !topic.getKeySymptoms().isEmpty()) {
                String[] phrases = topic.getKeySymptoms().split(",");
                for (String phrase : phrases) {
                    String cleanPhrase = phrase.trim().toLowerCase(Locale.ROOT);
                    if (cleanPhrase.isEmpty()) {
                        continue;
                    }

                    // Match against structured symptoms
                    for (String userSymptom : normalizedSymptoms) {
                        if (userSymptom.equals(cleanPhrase) || userSymptom.contains(cleanPhrase) || cleanPhrase.contains(userSymptom)) {
                            topicMatches = true;
                            break;
                        }
                    }
                    if (topicMatches) {
                        break;
                    }

                    // Match against free-text narrative using full phrase
                    if (!normalizedNarrative.isEmpty() && normalizedNarrative.contains(cleanPhrase)) {
                        topicMatches = true;
                        break;
                    }
                }
            }

            if (topicMatches) {
                matched.add(topic);
            }
        }

        // Return only genuinely matched topics; do not fabricate false topic matches
        return matched;
    }

    @Override
    public List<MedicalKnowledgeTopic> getAllTopics() {
        String sql = "SELECT * FROM medical_knowledge_topic ORDER BY id ASC";
        return jdbcTemplate.query(sql, topicRowMapper);
    }

    @Override
    public Optional<MedicalSource> findSourceById(String sourceId) {
        String sql = "SELECT * FROM medical_source WHERE id = ?";
        List<MedicalSource> list = jdbcTemplate.query(sql, sourceRowMapper, sourceId);
        return list.stream().findFirst();
    }

    @Override
    public List<MedicalSource> getAllSources() {
        String sql = "SELECT * FROM medical_source ORDER BY id ASC";
        return jdbcTemplate.query(sql, sourceRowMapper);
    }

    @Override
    public void saveAssessmentProvenance(Long assessmentId, List<AssessmentSourceProvenance> provenanceList) {
        if (provenanceList == null || provenanceList.isEmpty()) {
            return;
        }

        String sql = "INSERT INTO assessment_source_provenance " +
                "(assessment_id, source_id, topic_id, topic_title, topic_url, relevance_score, source_type, verification_status, evidence_snippet) " +
                "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)";

        for (AssessmentSourceProvenance p : provenanceList) {
            jdbcTemplate.update(sql,
                    assessmentId,
                    p.getSourceId(),
                    p.getTopicId(),
                    p.getTopicTitle(),
                    p.getTopicUrl(),
                    p.getRelevanceScore() != null ? p.getRelevanceScore() : 1.0,
                    p.getSourceType() != null ? p.getSourceType() : "LOCAL_CURATED",
                    p.getVerificationStatus() != null ? p.getVerificationStatus() : "CURATED_LOCAL",
                    p.getEvidenceSnippet()
            );
        }
    }

    @Override
    public List<AssessmentSourceProvenance> getProvenanceByAssessmentId(Long assessmentId) {
        String sql = "SELECT * FROM assessment_source_provenance WHERE assessment_id = ? ORDER BY id ASC";
        return jdbcTemplate.query(sql, provenanceRowMapper, assessmentId);
    }

    @Override
    public void saveAiMetadata(AiAssessmentMetadata metadata) {
        if (metadata == null) return;

        String sql = "INSERT INTO ai_assessment_metadata " +
                "(assessment_id, model_name, status, prompt_tokens, completion_tokens, latency_ms, raw_response_hash, error_message) " +
                "VALUES (?, ?, ?, ?, ?, ?, ?, ?)";

        jdbcTemplate.update(sql,
                metadata.getAssessmentId(),
                metadata.getModelName(),
                metadata.getStatus(),
                metadata.getPromptTokens(),
                metadata.getCompletionTokens(),
                metadata.getLatencyMs(),
                metadata.getRawResponseHash(),
                metadata.getErrorMessage()
        );
    }

    @Override
    public Optional<AiAssessmentMetadata> getAiMetadataByAssessmentId(Long assessmentId) {
        String sql = "SELECT * FROM ai_assessment_metadata WHERE assessment_id = ? ORDER BY id DESC LIMIT 1";
        List<AiAssessmentMetadata> list = jdbcTemplate.query(sql, aiMetadataRowMapper, assessmentId);
        return list.stream().findFirst();
    }
}
