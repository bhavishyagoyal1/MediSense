package com.medisense.model;

/**
 * Transparent status indicating the origin and nature of medical evidence.
 */
public enum EvidenceSourceType {
    LIVE_EXTERNAL("Live External Service"),
    LOCAL_CURATED("Locally Curated Knowledge Base"),
    UNVERIFIED_AI("Unverified AI Generated"),
    NO_EVIDENCE_FOUND("No Authoritative Evidence Found"),
    SERVICE_UNAVAILABLE("Medical Source Retrieval Unavailable");

    private final String description;

    EvidenceSourceType(String description) {
        this.description = description;
    }

    public String getDescription() {
        return description;
    }
}

