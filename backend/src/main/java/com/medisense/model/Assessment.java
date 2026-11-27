package com.medisense.model;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class Assessment {
    private Long id;
    private String referenceId;
    private String reportedText;
    private String onsetDuration;
    private String severity;
    private TriageLevel triageLevel;
    private String triageExplanation;
    private PredictionStatus predictionStatus;
    private String possibleCondition;
    private Double modelConfidence;
    private String modelVersion;
    private String aiStatus;
    private String aiModelName;
    private String recommendedCareLevel;
    private String aiLimitations;
    private Long patientId;
    private String evidenceStatus;
    private AssessmentPatientContext patientContext;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private List<AssessmentSymptom> symptoms = new ArrayList<>();
    private List<AssessmentGuidance> guidance = new ArrayList<>();

    public Assessment() {
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getReferenceId() {
        return referenceId;
    }

    public void setReferenceId(String referenceId) {
        this.referenceId = referenceId;
    }

    public String getReportedText() {
        return reportedText;
    }

    public void setReportedText(String reportedText) {
        this.reportedText = reportedText;
    }

    public String getOnsetDuration() {
        return onsetDuration;
    }

    public void setOnsetDuration(String onsetDuration) {
        this.onsetDuration = onsetDuration;
    }

    public String getSeverity() {
        return severity;
    }

    public void setSeverity(String severity) {
        this.severity = severity;
    }

    public TriageLevel getTriageLevel() {
        return triageLevel;
    }

    public void setTriageLevel(TriageLevel triageLevel) {
        this.triageLevel = triageLevel;
    }

    public String getTriageExplanation() {
        return triageExplanation;
    }

    public void setTriageExplanation(String triageExplanation) {
        this.triageExplanation = triageExplanation;
    }

    public PredictionStatus getPredictionStatus() {
        return predictionStatus;
    }

    public void setPredictionStatus(PredictionStatus predictionStatus) {
        this.predictionStatus = predictionStatus;
    }

    public String getPossibleCondition() {
        return possibleCondition;
    }

    public void setPossibleCondition(String possibleCondition) {
        this.possibleCondition = possibleCondition;
    }

    public Double getModelConfidence() {
        return modelConfidence;
    }

    public void setModelConfidence(Double modelConfidence) {
        this.modelConfidence = modelConfidence;
    }

    public String getModelVersion() {
        return modelVersion;
    }

    public void setModelVersion(String modelVersion) {
        this.modelVersion = modelVersion;
    }

    public String getAiStatus() {
        return aiStatus;
    }

    public void setAiStatus(String aiStatus) {
        this.aiStatus = aiStatus;
    }

    public String getAiModelName() {
        return aiModelName;
    }

    public void setAiModelName(String aiModelName) {
        this.aiModelName = aiModelName;
    }

    public String getRecommendedCareLevel() {
        return recommendedCareLevel;
    }

    public void setRecommendedCareLevel(String recommendedCareLevel) {
        this.recommendedCareLevel = recommendedCareLevel;
    }

    public String getAiLimitations() {
        return aiLimitations;
    }

    public void setAiLimitations(String aiLimitations) {
        this.aiLimitations = aiLimitations;
    }

    public Long getPatientId() {
        return patientId;
    }

    public void setPatientId(Long patientId) {
        this.patientId = patientId;
    }

    public String getEvidenceStatus() {
        return evidenceStatus;
    }

    public void setEvidenceStatus(String evidenceStatus) {
        this.evidenceStatus = evidenceStatus;
    }

    public AssessmentPatientContext getPatientContext() {
        return patientContext;
    }

    public void setPatientContext(AssessmentPatientContext patientContext) {
        this.patientContext = patientContext;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(LocalDateTime updatedAt) {
        this.updatedAt = updatedAt;
    }

    public List<AssessmentSymptom> getSymptoms() {
        return symptoms;
    }

    public void setSymptoms(List<AssessmentSymptom> symptoms) {
        this.symptoms = symptoms;
    }

    public List<AssessmentGuidance> getGuidance() {
        return guidance;
    }

    public void setGuidance(List<AssessmentGuidance> guidance) {
        this.guidance = guidance;
    }
}
