package com.medisense.dto;

import com.medisense.model.PredictionStatus;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class AssessmentResponseDto {
    private Long id;
    private String referenceId;
    private String reportedText;
    private String onsetDuration;
    private String severity;
    private PredictionStatus predictionStatus;
    private String possibleCondition;
    private Double modelConfidence;
    private String modelVersion;
    private TriageDto triage;
    private List<String> symptoms = new ArrayList<>();
    private List<String> whatYouCanDo = new ArrayList<>();
    private List<String> whenToSeekCare = new ArrayList<>();
    private LocalDateTime createdAt;

    // AI & Source-Grounded Metadata Fields
    private String assessmentStatus = "COMPLETED";
    private List<PossibleConditionDto> possibleConditions = new ArrayList<>();
    private String symptomSummary;
    private List<GuidanceItemDto> guidance = new ArrayList<>();
    private List<String> redFlags = new ArrayList<>();
    private String recommendedCareLevel;
    private String limitations;
    private List<MedicalSourceDto> sources = new ArrayList<>();
    private String modelName;
    private String evidenceStatus = "LOCAL_CURATED";
    private PatientContextDto patientContext;
    private LocalDateTime generatedAt;

    public AssessmentResponseDto() {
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

    public TriageDto getTriage() {
        return triage;
    }

    public void setTriage(TriageDto triage) {
        this.triage = triage;
    }

    public List<String> getSymptoms() {
        return symptoms;
    }

    public void setSymptoms(List<String> symptoms) {
        this.symptoms = symptoms;
    }

    public List<String> getWhatYouCanDo() {
        return whatYouCanDo;
    }

    public void setWhatYouCanDo(List<String> whatYouCanDo) {
        this.whatYouCanDo = whatYouCanDo;
    }

    public List<String> getWhenToSeekCare() {
        return whenToSeekCare;
    }

    public void setWhenToSeekCare(List<String> whenToSeekCare) {
        this.whenToSeekCare = whenToSeekCare;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public String getAssessmentStatus() {
        return assessmentStatus;
    }

    public void setAssessmentStatus(String assessmentStatus) {
        this.assessmentStatus = assessmentStatus;
    }

    public List<PossibleConditionDto> getPossibleConditions() {
        return possibleConditions;
    }

    public void setPossibleConditions(List<PossibleConditionDto> possibleConditions) {
        this.possibleConditions = possibleConditions;
    }

    public String getSymptomSummary() {
        return symptomSummary;
    }

    public void setSymptomSummary(String symptomSummary) {
        this.symptomSummary = symptomSummary;
    }

    public List<GuidanceItemDto> getGuidance() {
        return guidance;
    }

    public void setGuidance(List<GuidanceItemDto> guidance) {
        this.guidance = guidance;
    }

    public List<String> getRedFlags() {
        return redFlags;
    }

    public void setRedFlags(List<String> redFlags) {
        this.redFlags = redFlags;
    }

    public String getRecommendedCareLevel() {
        return recommendedCareLevel;
    }

    public void setRecommendedCareLevel(String recommendedCareLevel) {
        this.recommendedCareLevel = recommendedCareLevel;
    }

    public String getLimitations() {
        return limitations;
    }

    public void setLimitations(String limitations) {
        this.limitations = limitations;
    }

    public List<MedicalSourceDto> getSources() {
        return sources;
    }

    public void setSources(List<MedicalSourceDto> sources) {
        this.sources = sources;
    }

    public String getModelName() {
        return modelName;
    }

    public void setModelName(String modelName) {
        this.modelName = modelName;
    }

    public LocalDateTime getGeneratedAt() {
        return generatedAt;
    }

    public void setGeneratedAt(LocalDateTime generatedAt) {
        this.generatedAt = generatedAt;
    }

    public String getEvidenceStatus() {
        return evidenceStatus;
    }

    public void setEvidenceStatus(String evidenceStatus) {
        this.evidenceStatus = evidenceStatus;
    }

    public PatientContextDto getPatientContext() {
        return patientContext;
    }

    public void setPatientContext(PatientContextDto patientContext) {
        this.patientContext = patientContext;
    }
}
