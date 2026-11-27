package com.medisense.model;

import java.time.LocalDateTime;

public class MedicalKnowledgeTopic {
    private Long id;
    private String sourceId;
    private String topicCode;
    private String title;
    private String canonicalUrl;
    private String lastReviewedDate;
    private String summary;
    private String keySymptoms;
    private String recommendedActions;
    private String redFlags;
    private String contentHash;
    private LocalDateTime createdAt;

    public MedicalKnowledgeTopic() {
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getSourceId() {
        return sourceId;
    }

    public void setSourceId(String sourceId) {
        this.sourceId = sourceId;
    }

    public String getTopicCode() {
        return topicCode;
    }

    public void setTopicCode(String topicCode) {
        this.topicCode = topicCode;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getCanonicalUrl() {
        return canonicalUrl;
    }

    public void setCanonicalUrl(String canonicalUrl) {
        this.canonicalUrl = canonicalUrl;
    }

    public String getLastReviewedDate() {
        return lastReviewedDate;
    }

    public void setLastReviewedDate(String lastReviewedDate) {
        this.lastReviewedDate = lastReviewedDate;
    }

    public String getSummary() {
        return summary;
    }

    public void setSummary(String summary) {
        this.summary = summary;
    }

    public String getKeySymptoms() {
        return keySymptoms;
    }

    public void setKeySymptoms(String keySymptoms) {
        this.keySymptoms = keySymptoms;
    }

    public String getRecommendedActions() {
        return recommendedActions;
    }

    public void setRecommendedActions(String recommendedActions) {
        this.recommendedActions = recommendedActions;
    }

    public String getRedFlags() {
        return redFlags;
    }

    public void setRedFlags(String redFlags) {
        this.redFlags = redFlags;
    }

    public String getContentHash() {
        return contentHash;
    }

    public void setContentHash(String contentHash) {
        this.contentHash = contentHash;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }
}
