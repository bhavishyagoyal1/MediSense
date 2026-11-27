package com.medisense.repository;

import com.medisense.model.AssessmentAudit;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class JdbcAuditRepository implements AuditRepository {

    private final JdbcTemplate jdbcTemplate;

    public JdbcAuditRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    public void logEvent(AssessmentAudit audit) {
        String sql = "INSERT INTO assessment_audit (reference_id, event_type, status, duration_ms, error_category, client_ip_hash) " +
                "VALUES (?, ?, ?, ?, ?, ?)";
        jdbcTemplate.update(sql,
                audit.getReferenceId(),
                audit.getEventType(),
                audit.getStatus(),
                audit.getDurationMs(),
                audit.getErrorCategory(),
                audit.getClientIpHash());
    }
}
