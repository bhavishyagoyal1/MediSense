package com.medisense.service;

import com.medisense.dto.GuidanceItemDto;
import com.medisense.model.AssessmentSourceProvenance;
import com.medisense.model.MedicalKnowledgeTopic;
import com.medisense.model.MedicalSource;
import com.medisense.repository.MedicalKnowledgeRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class MedicalKnowledgeServiceTest {

    @Mock
    private MedicalKnowledgeRepository repository;

    private MedicalKnowledgeService service;

    @BeforeEach
    void setUp() {
        service = new MedicalKnowledgeService(repository);
    }

    @Test
    @DisplayName("Should retrieve evidence from repository and build prompt context with MedlinePlus source")
    void shouldRetrieveEvidenceFromRepository() {
        MedicalKnowledgeTopic topic = new MedicalKnowledgeTopic();
        topic.setId(1L);
        topic.setSourceId("MEDLINEPLUS");
        topic.setTopicCode("fever-adults");
        topic.setTitle("Fever in Adults");
        topic.setCanonicalUrl("https://medlineplus.gov/fever.html");
        topic.setLastReviewedDate("2023-09-12");
        topic.setSummary("A fever is a temporary increase in body temperature.");
        topic.setRecommendedActions("Stay hydrated; Rest in cool environment");
        topic.setRedFlags("Temp over 103 F; Stiff neck");

        MedicalSource source = new MedicalSource("MEDLINEPLUS", "MedlinePlus", "U.S. NLM", "https://medlineplus.gov/", "Public Domain");

        when(repository.findTopicsBySymptoms(anyList(), anyString())).thenReturn(List.of(topic));
        when(repository.getAllSources()).thenReturn(List.of(source));

        MedicalKnowledgeService.MedicalEvidence evidence = service.retrieveEvidenceForIntake(
                List.of("fever"), "I feel warm"
        );

        assertNotNull(evidence);
        assertEquals(1, evidence.getMatchedTopics().size());
        assertEquals(1, evidence.getSourceReferences().size());
        assertEquals("Fever in Adults", evidence.getSourceReferences().get(0).getTitle());
        assertEquals("https://medlineplus.gov/fever.html", evidence.getSourceReferences().get(0).getUrl());
        assertTrue(evidence.getEvidenceSummaryForPrompt().contains("https://medlineplus.gov/fever.html"));
    }

    @Test
    @DisplayName("Should build provenance links for assessment")
    void shouldBuildProvenanceLinks() {
        MedicalKnowledgeTopic topic = new MedicalKnowledgeTopic();
        topic.setId(10L);
        topic.setSourceId("NHS_UK");
        topic.setTitle("Shortness of breath");
        topic.setCanonicalUrl("https://www.nhs.uk/conditions/shortness-of-breath/");

        List<AssessmentSourceProvenance> links = service.buildProvenanceLinks(99L, List.of(topic));

        assertNotNull(links);
        assertEquals(1, links.size());
        assertEquals(99L, links.get(0).getAssessmentId());
        assertEquals("NHS_UK", links.get(0).getSourceId());
        assertEquals(10L, links.get(0).getTopicId());
        assertEquals("Shortness of breath", links.get(0).getTopicTitle());
    }

    @Test
    @DisplayName("Should generate source-grounded fallback guidance when AI is offline")
    void shouldGenerateSourceGroundedFallbackGuidance() {
        MedicalKnowledgeTopic topic = new MedicalKnowledgeTopic();
        topic.setId(1L);
        topic.setSourceId("MEDLINEPLUS");
        topic.setTopicCode("fever-adults");
        topic.setTitle("Fever in Adults");
        topic.setCanonicalUrl("https://medlineplus.gov/fever.html");
        topic.setLastReviewedDate("2023-09-12");
        topic.setRecommendedActions("Drink clear broths; Rest in bed");

        MedicalKnowledgeService.MedicalEvidence evidence = new MedicalKnowledgeService.MedicalEvidence(
                List.of(topic),
                Collections.emptyList(),
                "summary"
        );

        List<GuidanceItemDto> items = service.generateSourceGroundedFallbackGuidance(evidence);

        assertNotNull(items);
        assertEquals(2, items.size());
        assertEquals("Drink clear broths", items.get(0).getRecommendation());
        assertEquals("Rest in bed", items.get(1).getRecommendation());
        assertFalse(items.get(0).getSupportingSources().isEmpty());
        assertEquals("https://medlineplus.gov/fever.html", items.get(0).getSupportingSources().get(0).getUrl());
    }

    @Test
    @DisplayName("Should handle unmatched symptoms honestly with general directory without fabricating chest pain")
    void shouldHandleUnmatchedSymptomsHonestly() {
        when(repository.findTopicsBySymptoms(anyList(), anyString())).thenReturn(Collections.emptyList());
        when(repository.getAllSources()).thenReturn(Collections.emptyList());

        MedicalKnowledgeService.MedicalEvidence evidence = service.retrieveEvidenceForIntake(
                List.of("earache"), "Unusual pain in left ear"
        );

        assertNotNull(evidence);
        assertFalse(evidence.isSpecificMatchFound());
        assertTrue(evidence.getMatchedTopics().isEmpty());
        assertEquals(1, evidence.getSourceReferences().size());
        assertEquals("MedlinePlus: Health Topics Directory", evidence.getSourceReferences().get(0).getTitle());
        assertEquals("https://medlineplus.gov/all_healthtopics.html", evidence.getSourceReferences().get(0).getUrl());

        List<GuidanceItemDto> fallback = service.generateSourceGroundedFallbackGuidance(evidence);
        assertFalse(fallback.isEmpty());
        assertTrue(fallback.get(0).getRecommendation().contains("Schedule an evaluation"));
        assertEquals("https://medlineplus.gov/all_healthtopics.html", fallback.get(0).getSupportingSources().get(0).getUrl());
    }
}
