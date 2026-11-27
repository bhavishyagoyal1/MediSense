package com.medisense.model;

import java.time.Instant;

/**
 * Domain entity representing a patient profile.
 */
public class Patient {
    private Long id;
    private String externalId;
    private String displayName;
    private boolean anonymous;
    private Instant createdAt;
    private Instant updatedAt;

    public Patient() {
        this.createdAt = Instant.now();
        this.updatedAt = Instant.now();
    }

    public Patient(Long id, String externalId, String displayName, boolean anonymous) {
        this.id = id;
        this.externalId = externalId;
        this.displayName = displayName;
        this.anonymous = anonymous;
        this.createdAt = Instant.now();
        this.updatedAt = Instant.now();
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getExternalId() {
        return externalId;
    }

    public void setExternalId(String externalId) {
        this.externalId = externalId;
    }

    public String getDisplayName() {
        return displayName;
    }

    public void setDisplayName(String displayName) {
        this.displayName = displayName;
    }

    public boolean isAnonymous() {
        return anonymous;
    }

    public void setAnonymous(boolean anonymous) {
        this.anonymous = anonymous;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Instant createdAt) {
        this.createdAt = createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(Instant updatedAt) {
        this.updatedAt = updatedAt;
    }
}

