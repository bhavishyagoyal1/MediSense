package com.medisense.dto;

import java.util.ArrayList;
import java.util.List;

public class GuidanceItemDto {
    private String recommendation;
    private String purpose;
    private List<MedicalSourceDto> supportingSources = new ArrayList<>();
    private String warningOrLimitation;
    private String verificationStatus = "CURATED_LOCAL";

    public GuidanceItemDto() {
    }

    public GuidanceItemDto(String recommendation, String purpose, List<MedicalSourceDto> supportingSources, String warningOrLimitation) {
        this.recommendation = recommendation;
        this.purpose = purpose;
        this.supportingSources = supportingSources != null ? supportingSources : new ArrayList<>();
        this.warningOrLimitation = warningOrLimitation;
        this.verificationStatus = (supportingSources != null && !supportingSources.isEmpty()) ? "CURATED_LOCAL" : "UNVERIFIED";
    }

    public GuidanceItemDto(String recommendation, String purpose, List<MedicalSourceDto> supportingSources,
                           String warningOrLimitation, String verificationStatus) {
        this.recommendation = recommendation;
        this.purpose = purpose;
        this.supportingSources = supportingSources != null ? supportingSources : new ArrayList<>();
        this.warningOrLimitation = warningOrLimitation;
        this.verificationStatus = verificationStatus != null ? verificationStatus : "UNVERIFIED";
    }

    public String getRecommendation() {
        return recommendation;
    }

    public void setRecommendation(String recommendation) {
        this.recommendation = recommendation;
    }

    public String getPurpose() {
        return purpose;
    }

    public void setPurpose(String purpose) {
        this.purpose = purpose;
    }

    public List<MedicalSourceDto> getSupportingSources() {
        return supportingSources;
    }

    public void setSupportingSources(List<MedicalSourceDto> supportingSources) {
        this.supportingSources = supportingSources;
    }

    public String getWarningOrLimitation() {
        return warningOrLimitation;
    }

    public void setWarningOrLimitation(String warningOrLimitation) {
        this.warningOrLimitation = warningOrLimitation;
    }

    public String getVerificationStatus() {
        return verificationStatus;
    }

    public void setVerificationStatus(String verificationStatus) {
        this.verificationStatus = verificationStatus;
    }
}
