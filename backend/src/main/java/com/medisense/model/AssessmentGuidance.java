package com.medisense.model;

public class AssessmentGuidance {
    private Long id;
    private Long assessmentId;
    private String guidanceType; // e.g. "WHAT_YOU_CAN_DO", "WHEN_TO_SEEK_CARE", "EMERGENCY_DIRECTIVE"
    private String guidanceText;
    private int displayOrder;
    private String supportingSourceTitle;
    private String supportingSourceUrl;
    private String purpose;
    private String warningOrLimitation;
    private String verificationStatus;

    public AssessmentGuidance() {
    }

    public AssessmentGuidance(Long assessmentId, String guidanceType, String guidanceText, int displayOrder) {
        this.assessmentId = assessmentId;
        this.guidanceType = guidanceType;
        this.guidanceText = guidanceText;
        this.displayOrder = displayOrder;
    }

    public AssessmentGuidance(Long assessmentId, String guidanceType, String guidanceText, int displayOrder,
                              String supportingSourceTitle, String supportingSourceUrl, String purpose, String warningOrLimitation) {
        this.assessmentId = assessmentId;
        this.guidanceType = guidanceType;
        this.guidanceText = guidanceText;
        this.displayOrder = displayOrder;
        this.supportingSourceTitle = supportingSourceTitle;
        this.supportingSourceUrl = supportingSourceUrl;
        this.purpose = purpose;
        this.warningOrLimitation = warningOrLimitation;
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

    public String getGuidanceType() {
        return guidanceType;
    }

    public void setGuidanceType(String guidanceType) {
        this.guidanceType = guidanceType;
    }

    public String getGuidanceText() {
        return guidanceText;
    }

    public void setGuidanceText(String guidanceText) {
        this.guidanceText = guidanceText;
    }

    public int getDisplayOrder() {
        return displayOrder;
    }

    public void setDisplayOrder(int displayOrder) {
        this.displayOrder = displayOrder;
    }

    public String getSupportingSourceTitle() {
        return supportingSourceTitle;
    }

    public void setSupportingSourceTitle(String supportingSourceTitle) {
        this.supportingSourceTitle = supportingSourceTitle;
    }

    public String getSupportingSourceUrl() {
        return supportingSourceUrl;
    }

    public void setSupportingSourceUrl(String supportingSourceUrl) {
        this.supportingSourceUrl = supportingSourceUrl;
    }

    public String getPurpose() {
        return purpose;
    }

    public void setPurpose(String purpose) {
        this.purpose = purpose;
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
