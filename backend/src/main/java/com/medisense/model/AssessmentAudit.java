package com.medisense.model;

import java.time.LocalDateTime;

public class AssessmentAudit {
    private Long id;
    private String referenceId;
    private String eventType;
    private String status;
    private Long durationMs;
    private String errorCategory;
    private String clientIpHash;
    private LocalDateTime createdAt;

    public AssessmentAudit() {
    }

    public AssessmentAudit(String referenceId, String eventType, String status, Long durationMs, String errorCategory, String clientIpHash) {
        this.referenceId = referenceId;
        this.eventType = eventType;
        this.status = status;
        this.durationMs = durationMs;
        this.errorCategory = errorCategory;
        this.clientIpHash = clientIpHash;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getReferenceId() {
        return referenceId;
    }

    public void setReferenceId(String referenceId) {
        this.referenceId = referenceId;
    }

    public String getEventType() {
        return eventType;
    }

    public void setEventType(String eventType) {
        this.eventType = eventType;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public Long getDurationMs() {
        return durationMs;
    }

    public void setDurationMs(Long durationMs) {
        this.durationMs = durationMs;
    }

    public String getErrorCategory() {
        return errorCategory;
    }

    public void setErrorCategory(String errorCategory) {
        this.errorCategory = errorCategory;
    }

    public String getClientIpHash() {
        return clientIpHash;
    }

    public void setClientIpHash(String clientIpHash) {
        this.clientIpHash = clientIpHash;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }
}
