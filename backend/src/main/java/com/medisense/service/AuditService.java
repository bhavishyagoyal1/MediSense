package com.medisense.service;

import com.medisense.model.AssessmentAudit;
import com.medisense.repository.AuditRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.HexFormat;

@Service
public class AuditService {

    private static final Logger log = LoggerFactory.getLogger(AuditService.class);
    private final AuditRepository auditRepository;

    public AuditService(AuditRepository auditRepository) {
        this.auditRepository = auditRepository;
    }

    public void logEvent(String referenceId, String eventType, String status, Long durationMs, String errorCategory, String rawClientIp) {
        try {
            String ipHash = hashIp(rawClientIp);
            AssessmentAudit audit = new AssessmentAudit(referenceId, eventType, status, durationMs, errorCategory, ipHash);
            auditRepository.logEvent(audit);
        } catch (Exception e) {
            log.warn("Failed to record audit event: {}", e.getMessage());
        }
    }

    private String hashIp(String rawIp) {
        if (rawIp == null || rawIp.isEmpty()) {
            return null;
        }
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(rawIp.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hash).substring(0, 16);
        } catch (Exception e) {
            return "unknown";
        }
    }
}
