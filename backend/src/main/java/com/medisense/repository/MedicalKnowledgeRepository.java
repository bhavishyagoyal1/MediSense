package com.medisense.repository;

import com.medisense.model.AiAssessmentMetadata;
import com.medisense.model.AssessmentSourceProvenance;
import com.medisense.model.MedicalKnowledgeTopic;
import com.medisense.model.MedicalSource;

import java.util.List;
import java.util.Optional;

public interface MedicalKnowledgeRepository {
    List<MedicalKnowledgeTopic> findTopicsBySymptoms(List<String> symptoms, String narrative);
    List<MedicalKnowledgeTopic> getAllTopics();
    Optional<MedicalSource> findSourceById(String sourceId);
    List<MedicalSource> getAllSources();
    void saveAssessmentProvenance(Long assessmentId, List<AssessmentSourceProvenance> provenanceList);
    List<AssessmentSourceProvenance> getProvenanceByAssessmentId(Long assessmentId);
    void saveAiMetadata(AiAssessmentMetadata metadata);
    Optional<AiAssessmentMetadata> getAiMetadataByAssessmentId(Long assessmentId);
}
