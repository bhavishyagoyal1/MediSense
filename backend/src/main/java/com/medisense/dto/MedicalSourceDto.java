package com.medisense.dto;

public class MedicalSourceDto {
    private String id;
    private String title;
    private String publisher;
    private String url;
    private String lastReviewedDate;
    private String licenseNotice;
    private String sourceType = "LOCAL_CURATED";
    private String snippet;
    private String verificationStatus;

    public MedicalSourceDto() {
    }

    public MedicalSourceDto(String id, String title, String publisher, String url, String lastReviewedDate, String licenseNotice) {
        this.id = id;
        this.title = title;
        this.publisher = publisher;
        this.url = url;
        this.lastReviewedDate = lastReviewedDate;
        this.licenseNotice = licenseNotice;
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getPublisher() {
        return publisher;
    }

    public void setPublisher(String publisher) {
        this.publisher = publisher;
    }

    public String getUrl() {
        return url;
    }

    public void setUrl(String url) {
        this.url = url;
    }

    public String getLastReviewedDate() {
        return lastReviewedDate;
    }

    public void setLastReviewedDate(String lastReviewedDate) {
        this.lastReviewedDate = lastReviewedDate;
    }

    public String getLicenseNotice() {
        return licenseNotice;
    }

    public void setLicenseNotice(String licenseNotice) {
        this.licenseNotice = licenseNotice;
    }

    public String getSourceType() {
        return sourceType;
    }

    public void setSourceType(String sourceType) {
        this.sourceType = sourceType;
    }

    public String getSnippet() {
        return snippet;
    }

    public void setSnippet(String snippet) {
        this.snippet = snippet;
    }

    public String getVerificationStatus() {
        return verificationStatus;
    }

    public void setVerificationStatus(String verificationStatus) {
        this.verificationStatus = verificationStatus;
    }
}
