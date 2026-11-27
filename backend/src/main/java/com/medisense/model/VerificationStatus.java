package com.medisense.model;

/**
 * Transparent medical verification status for clinical guidance and recommendations.
 */
public enum VerificationStatus {
    CORROBORATED("Corroborated by Authoritative Evidence"),
    CURATED_LOCAL("Backed by Curated Local Knowledge"),
    UNVERIFIED("Not Independently Corroborated"),
    CONTRADICTS_SAFETY_RULE("Flagged for Clinical Safety Rule Conflict");

    private final String label;

    VerificationStatus(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}

