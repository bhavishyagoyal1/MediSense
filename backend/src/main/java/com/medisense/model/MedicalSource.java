package com.medisense.model;

import java.time.LocalDateTime;

public class MedicalSource {
    private String id;
    private String name;
    private String publisher;
    private String baseUrl;
    private String licenseTerms;
    private LocalDateTime createdAt;

    public MedicalSource() {
    }

    public MedicalSource(String id, String name, String publisher, String baseUrl, String licenseTerms) {
        this.id = id;
        this.name = name;
        this.publisher = publisher;
        this.baseUrl = baseUrl;
        this.licenseTerms = licenseTerms;
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getPublisher() {
        return publisher;
    }

    public void setPublisher(String publisher) {
        this.publisher = publisher;
    }

    public String getBaseUrl() {
        return baseUrl;
    }

    public void setBaseUrl(String baseUrl) {
        this.baseUrl = baseUrl;
    }

    public String getLicenseTerms() {
        return licenseTerms;
    }

    public void setLicenseTerms(String licenseTerms) {
        this.licenseTerms = licenseTerms;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }
}
