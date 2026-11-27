package com.medisense.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;
import java.util.ArrayList;
import java.util.List;

/**
 * Data Transfer Object for clinical symptom assessment and structured patient intake.
 */
public class AssessmentRequestDto {

    // --- Patient Details ---
    @Size(max = 150, message = "Patient name must not exceed 150 characters")
    private String patientName;

    private boolean isAnonymous = false;

    @Min(value = 0, message = "Age must be zero or positive")
    @Max(value = 130, message = "Age must be realistic (at most 130)")
    private Integer age;

    @Size(max = 16, message = "Age unit must be YEARS or MONTHS")
    private String ageUnit = "YEARS";

    @Size(max = 32, message = "Biological sex must not exceed 32 characters")
    private String biologicalSex;

    @Size(max = 64, message = "Pregnancy status must not exceed 64 characters")
    private String pregnancyStatus;

    // --- Health Background ---
    @Size(max = 1000, message = "Medical conditions must not exceed 1000 characters")
    private String medicalConditions;

    @Size(max = 1000, message = "Current medications must not exceed 1000 characters")
    private String currentMedications;

    @Size(max = 500, message = "Allergies must not exceed 500 characters")
    private String allergies;

    private Boolean immuneCompromised = false;
    private Boolean previousEpisodes = false;

    // --- Symptoms & Clinical Context ---
    @Size(max = 2000, message = "Reported symptom narrative must not exceed 2000 characters")
    private String reportedText;

    @Size(max = 50, message = "Symptoms list must not exceed 50 items")
    private List<@Size(max = 100, message = "Individual symptom name must not exceed 100 characters") String> symptoms = new ArrayList<>();

    @Size(max = 50, message = "Onset duration must not exceed 50 characters")
    private String onsetDuration = "1–3 days";

    @Size(max = 30, message = "Severity must not exceed 30 characters")
    private String severity = "Moderate";

    @Size(max = 64, message = "Body area must not exceed 64 characters")
    private String bodyArea;

    @Size(max = 32, message = "Symptom trend must not exceed 32 characters")
    private String symptomTrend;

    // --- Vital Signs (Optional) ---
    private Double temperature;
    private String temperatureUnit = "C";
    private Integer heartRate;
    private String bloodPressure;

    // --- Consent ---
    private boolean consentForAiProcessing = true;

    public AssessmentRequestDto() {
    }

    public AssessmentRequestDto(String reportedText, List<String> symptoms, String onsetDuration, String severity) {
        this.reportedText = reportedText;
        this.symptoms = symptoms != null ? symptoms : new ArrayList<>();
        this.onsetDuration = onsetDuration != null ? onsetDuration : "1–3 days";
        this.severity = severity != null ? severity : "Moderate";
    }

    public String getPatientName() {
        return patientName;
    }

    public void setPatientName(String patientName) {
        this.patientName = patientName;
    }

    public boolean isAnonymous() {
        return isAnonymous;
    }

    public void setAnonymous(boolean anonymous) {
        isAnonymous = anonymous;
    }

    public Integer getAge() {
        return age;
    }

    public void setAge(Integer age) {
        this.age = age;
    }

    public String getAgeUnit() {
        return ageUnit;
    }

    public void setAgeUnit(String ageUnit) {
        this.ageUnit = ageUnit;
    }

    public String getBiologicalSex() {
        return biologicalSex;
    }

    public void setBiologicalSex(String biologicalSex) {
        this.biologicalSex = biologicalSex;
    }

    public String getPregnancyStatus() {
        return pregnancyStatus;
    }

    public void setPregnancyStatus(String pregnancyStatus) {
        this.pregnancyStatus = pregnancyStatus;
    }

    public String getMedicalConditions() {
        return medicalConditions;
    }

    public void setMedicalConditions(String medicalConditions) {
        this.medicalConditions = medicalConditions;
    }

    public String getCurrentMedications() {
        return currentMedications;
    }

    public void setCurrentMedications(String currentMedications) {
        this.currentMedications = currentMedications;
    }

    public String getAllergies() {
        return allergies;
    }

    public void setAllergies(String allergies) {
        this.allergies = allergies;
    }

    public Boolean getImmuneCompromised() {
        return immuneCompromised;
    }

    public void setImmuneCompromised(Boolean immuneCompromised) {
        this.immuneCompromised = immuneCompromised;
    }

    public Boolean getPreviousEpisodes() {
        return previousEpisodes;
    }

    public void setPreviousEpisodes(Boolean previousEpisodes) {
        this.previousEpisodes = previousEpisodes;
    }

    public String getReportedText() {
        return reportedText;
    }

    public void setReportedText(String reportedText) {
        this.reportedText = reportedText;
    }

    public List<String> getSymptoms() {
        return symptoms;
    }

    public void setSymptoms(List<String> symptoms) {
        this.symptoms = symptoms != null ? symptoms : new ArrayList<>();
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

    public String getBodyArea() {
        return bodyArea;
    }

    public void setBodyArea(String bodyArea) {
        this.bodyArea = bodyArea;
    }

    public String getSymptomTrend() {
        return symptomTrend;
    }

    public void setSymptomTrend(String symptomTrend) {
        this.symptomTrend = symptomTrend;
    }

    public Double getTemperature() {
        return temperature;
    }

    public void setTemperature(Double temperature) {
        this.temperature = temperature;
    }

    public String getTemperatureUnit() {
        return temperatureUnit;
    }

    public void setTemperatureUnit(String temperatureUnit) {
        this.temperatureUnit = temperatureUnit;
    }

    public Integer getHeartRate() {
        return heartRate;
    }

    public void setHeartRate(Integer heartRate) {
        this.heartRate = heartRate;
    }

    public String getBloodPressure() {
        return bloodPressure;
    }

    public void setBloodPressure(String bloodPressure) {
        this.bloodPressure = bloodPressure;
    }

    public boolean isConsentForAiProcessing() {
        return consentForAiProcessing;
    }

    public void setConsentForAiProcessing(boolean consentForAiProcessing) {
        this.consentForAiProcessing = consentForAiProcessing;
    }

    public boolean hasAnyInput() {
        boolean hasText = reportedText != null && !reportedText.trim().isEmpty();
        boolean hasSymptoms = symptoms != null && !symptoms.isEmpty();
        return hasText || hasSymptoms;
    }

    /**
     * Helper to compute temperature in standard Celsius.
     */
    public Double getTemperatureInCelsius() {
        if (temperature == null) return null;
        if ("F".equalsIgnoreCase(temperatureUnit)) {
            return (temperature - 32.0) * (5.0 / 9.0);
        }
        return temperature;
    }
}
