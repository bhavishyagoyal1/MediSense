package com.medisense.repository;

import com.medisense.model.Assessment;
import com.medisense.model.AssessmentGuidance;
import com.medisense.model.AssessmentPatientContext;
import com.medisense.model.AssessmentSymptom;
import com.medisense.model.Patient;

import java.util.List;
import java.util.Optional;

public interface AssessmentRepository {
    Long saveAssessment(Assessment assessment);

    void saveSymptoms(Long assessmentId, List<AssessmentSymptom> symptoms);

    void saveGuidance(Long assessmentId, List<AssessmentGuidance> guidanceList);

    Long savePatient(Patient patient);

    Optional<Patient> findPatientById(Long id);

    void savePatientContext(AssessmentPatientContext context);

    Optional<AssessmentPatientContext> findPatientContextByAssessmentId(Long assessmentId);

    Optional<Assessment> findById(Long id);

    Optional<Assessment> findByReferenceId(String referenceId);

    List<Assessment> findAll(int offset, int limit);

    List<AssessmentSymptom> findSymptomsByAssessmentId(Long assessmentId);

    List<AssessmentGuidance> findGuidanceByAssessmentId(Long assessmentId);
}
