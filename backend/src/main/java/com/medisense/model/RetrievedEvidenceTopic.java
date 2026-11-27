package com.medisense.model;

import java.time.Instant;

/**
 * Model representing medical evidence retrieved from an authoritative provider (e.g. MedlinePlus)
 * or local curated knowledge repository.
 */
public class RetrievedEvidenceTopic {
    private String sourceId;
    private String title;
    private String canonicalUrl;
    private String publisher;
    private String snippet;
    private String fullSummary;
    private String lastReviewedDate;
    private EvidenceSourceType sourceType;
    private Instant retrievedAt;

    public RetrievedEvidenceTopic() {
        this.retrievedAt = Instant.now();
        this.sourceType = EvidenceSourceType.LOCAL_CURATED;
    }

    public RetrievedEvidenceTopic(String sourceId, String title, String canonicalUrl, String publisher,
                                  String snippet, String fullSummary, String lastReviewedDate,
                                  EvidenceSourceType sourceType) {
        this.sourceId = sourceId;
        this.title = title;
        this.canonicalUrl = canonicalUrl;
        this.publisher = publisher;
        this.snippet = snippet;
        this.fullSummary = fullSummary;
        this.lastReviewedDate = lastReviewedDate;
        this.sourceType = sourceType != null ? sourceType : EvidenceSourceType.LOCAL_CURATED;
        this.retrievedAt = Instant.now();
    }

    public String getSourceId() {
        return sourceId;
    }

    public void setSourceId(String sourceId) {
        this.sourceId = sourceId;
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

    public String getPublisher() {
        return publisher;
    }

    public void setPublisher(String publisher) {
        this.publisher = publisher;
    }

    public String getSnippet() {
        return snippet;
    }

    public void setSnippet(String snippet) {
        this.snippet = snippet;
    }

    public String getFullSummary() {
        return fullSummary;
    }

    public void setFullSummary(String fullSummary) {
        this.fullSummary = fullSummary;
    }

    public String getLastReviewedDate() {
        return lastReviewedDate;
    }

    public void setLastReviewedDate(String lastReviewedDate) {
        this.lastReviewedDate = lastReviewedDate;
    }

    public EvidenceSourceType getSourceType() {
        return sourceType;
    }

    public void setSourceType(EvidenceSourceType sourceType) {
        this.sourceType = sourceType;
    }

    public Instant getRetrievedAt() {
        return retrievedAt;
    }

    public void setRetrievedAt(Instant retrievedAt) {
        this.retrievedAt = retrievedAt;
    }
}

