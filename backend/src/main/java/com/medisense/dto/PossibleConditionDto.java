package com.medisense.dto;

import java.util.ArrayList;
import java.util.List;

public class PossibleConditionDto {
    private String name;
    private String probabilityCategory; // e.g. "POSSIBLE", "UNLIKELY", "REQUIRES_EVALUATION"
    private String rationale;
    private List<String> supportingSources = new ArrayList<>();

    public PossibleConditionDto() {
    }

    public PossibleConditionDto(String name, String probabilityCategory, String rationale, List<String> supportingSources) {
        this.name = name;
        this.probabilityCategory = probabilityCategory != null ? probabilityCategory : "POSSIBLE";
        this.rationale = rationale;
        this.supportingSources = supportingSources != null ? supportingSources : new ArrayList<>();
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getProbabilityCategory() {
        return probabilityCategory;
    }

    public void setProbabilityCategory(String probabilityCategory) {
        this.probabilityCategory = probabilityCategory;
    }

    public String getRationale() {
        return rationale;
    }

    public void setRationale(String rationale) {
        this.rationale = rationale;
    }

    public List<String> getSupportingSources() {
        return supportingSources;
    }

    public void setSupportingSources(List<String> supportingSources) {
        this.supportingSources = supportingSources;
    }
}
