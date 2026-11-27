package com.medisense.dto;

/**
 * DTO representing patient demographic and clinical background context in assessment responses.
 */
public class PatientContextDto {
    private String displayName;
    private boolean isAnonymous;
    private Integer age;
    private String ageUnit;
    private String biologicalSex;
    private String pregnancyStatus;
    private String medicalConditions;
    private String currentMedications;
    private String allergies;
    private Boolean immuneCompromised;
    private Boolean previousEpisodes;
    private Double temperatureCelsius;
    private Integer heartRateBpm;
    private String bloodPressure;
    private String bodyArea;
    private String symptomTrend;
    private boolean aiConsentGiven;

    public PatientContextDto() {
    }

    public String getDisplayName() {
        return displayName;
    }

    public void setDisplayName(String displayName) {
        this.displayName = displayName;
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
}

