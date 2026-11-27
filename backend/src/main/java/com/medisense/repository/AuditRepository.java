package com.medisense.repository;

import com.medisense.model.AssessmentAudit;

public interface AuditRepository {
    void logEvent(AssessmentAudit audit);
}
