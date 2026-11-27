package com.medisense.model;

import java.time.LocalDateTime;

public class AiAssessmentMetadata {
    private Long id;
    private Long assessmentId;
    private String modelName;
    private String status;
    private Integer promptTokens;
    private Integer completionTokens;
    private Long latencyMs;
    private String rawResponseHash;
    private String errorMessage;
    private LocalDateTime createdAt;

    public AiAssessmentMetadata() {
    }

    public AiAssessmentMetadata(Long assessmentId, String modelName, String status,
                                Integer promptTokens, Integer completionTokens, Long latencyMs,
                                String rawResponseHash, String errorMessage) {
        this.assessmentId = assessmentId;
        this.modelName = modelName;
        this.status = status;
        this.promptTokens = promptTokens;
        this.completionTokens = completionTokens;
        this.latencyMs = latencyMs;
        this.rawResponseHash = rawResponseHash;
        this.errorMessage = errorMessage;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getAssessmentId() {
        return assessmentId;
    }

    public void setAssessmentId(Long assessmentId) {
        this.assessmentId = assessmentId;
    }

    public String getModelName() {
        return modelName;
    }

    public void setModelName(String modelName) {
        this.modelName = modelName;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public Integer getPromptTokens() {
        return promptTokens;
    }

    public void setPromptTokens(Integer promptTokens) {
        this.promptTokens = promptTokens;
    }

    public Integer getCompletionTokens() {
        return completionTokens;
    }

    public void setCompletionTokens(Integer completionTokens) {
        this.completionTokens = completionTokens;
    }

    public Long getLatencyMs() {
        return latencyMs;
    }

    public void setLatencyMs(Long latencyMs) {
        this.latencyMs = latencyMs;
    }

    public String getRawResponseHash() {
        return rawResponseHash;
    }

    public void setRawResponseHash(String rawResponseHash) {
        this.rawResponseHash = rawResponseHash;
    }

    public String getErrorMessage() {
        return errorMessage;
    }

    public void setErrorMessage(String errorMessage) {
        this.errorMessage = errorMessage;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }
}
