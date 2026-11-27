package com.medisense.model;

public class AssessmentSymptom {
    private Long id;
    private Long assessmentId;
    private String symptomCode;
    private String symptomName;

    public AssessmentSymptom() {
    }

    public AssessmentSymptom(Long assessmentId, String symptomCode, String symptomName) {
        this.assessmentId = assessmentId;
        this.symptomCode = symptomCode;
        this.symptomName = symptomName;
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

    public String getSymptomCode() {
        return symptomCode;
    }

    public void setSymptomCode(String symptomCode) {
        this.symptomCode = symptomCode;
    }

    public String getSymptomName() {
        return symptomName;
    }

    public void setSymptomName(String symptomName) {
        this.symptomName = symptomName;
    }
}
