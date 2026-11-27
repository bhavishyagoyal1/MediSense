package com.medisense.model;

import java.time.Instant;

/**
 * Immutable historical clinical context snapshot preserved with every assessment.
 */
public class AssessmentPatientContext {
    private Long id;
    private Long assessmentId;
    private Long patientId;
    private int age;
    private String ageUnit = "YEARS";
    private String biologicalSex;
    private String pregnancyStatus;
    private String medicalConditions;
    private String currentMedications;
    private String allergies;
    private Boolean immuneCompromised = false;
    private Boolean previousEpisodes = false;
    private Double temperatureCelsius;
    private Integer heartRateBpm;
    private String bloodPressure;
    private String bodyArea;
    private String symptomTrend;
    private boolean aiConsentGiven = true;
    private Instant createdAt = Instant.now();

    public AssessmentPatientContext() {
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

    public Long getPatientId() {
        return patientId;
    }

    public void setPatientId(Long patientId) {
        this.patientId = patientId;
    }

    public int getAge() {
        return age;
    }

    public void setAge(int age) {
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

    public Double getTemperatureCelsius() {
        return temperatureCelsius;
    }

    public void setTemperatureCelsius(Double temperatureCelsius) {
        this.temperatureCelsius = temperatureCelsius;
    }

    public Integer getHeartRateBpm() {
        return heartRateBpm;
    }

    public void setHeartRateBpm(Integer heartRateBpm) {
        this.heartRateBpm = heartRateBpm;
    }

    public String getBloodPressure() {
        return bloodPressure;
    }

    public void setBloodPressure(String bloodPressure) {
        this.bloodPressure = bloodPressure;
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

    public boolean isAiConsentGiven() {
        return aiConsentGiven;
    }

    public void setAiConsentGiven(boolean aiConsentGiven) {
        this.aiConsentGiven = aiConsentGiven;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Instant createdAt) {
        this.createdAt = createdAt;
    }
}

