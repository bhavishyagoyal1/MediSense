package com.medisense.service;

import com.medisense.dto.*;
import com.medisense.exception.InvalidRequestException;
import com.medisense.exception.ResourceNotFoundException;
import com.medisense.model.Assessment;
import com.medisense.model.AssessmentGuidance;
import com.medisense.model.PredictionStatus;
import com.medisense.model.TriageLevel;
import com.medisense.repository.AssessmentRepository;
import com.medisense.repository.MedicalKnowledgeRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Collections;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AssessmentServiceTest {

    @Mock
    private AssessmentRepository assessmentRepository;

    @Mock
    private TriageEngine triageEngine;

    @Mock
    private GuidanceService guidanceService;

    @Mock
    private MedicalKnowledgeService medicalKnowledgeService;

    @Mock
    private GeminiAssessmentService geminiAssessmentService;

    @Mock
    private MedicalKnowledgeRepository medicalKnowledgeRepository;

    @Mock
    private AuditService auditService;

    private AssessmentService assessmentService;

    @BeforeEach
    void setUp() {
        assessmentService = new AssessmentService(
                assessmentRepository,
                triageEngine,
                guidanceService,
                medicalKnowledgeService,
                geminiAssessmentService,
                medicalKnowledgeRepository,
                auditService
        );
    }

    @Test
    @DisplayName("Should reject empty assessment request without symptoms or narrative")
    void shouldRejectEmptyAssessment() {
        AssessmentRequestDto emptyRequest = new AssessmentRequestDto("", Collections.emptyList(), "1–3 days", "Moderate");

        assertThrows(InvalidRequestException.class, () ->
                assessmentService.createAssessment(emptyRequest, "127.0.0.1")
        );

        verifyNoInteractions(assessmentRepository);
    }

    @Test
    @DisplayName("Should unconditionally override Gemini with EMERGENCY_OVERRIDE when emergency triage detected")
    void shouldUnconditionallyOverrideGeminiOnEmergencyTriage() {
        AssessmentRequestDto emergencyRequest = new AssessmentRequestDto(
                "Sharp chest pain radiating to left arm",
                List.of("chest_pain", "shortness_of_breath"),
                "Less than 24 hours",
                "Significant"
        );

        TriageDto emergencyTriage = new TriageDto(
                TriageLevel.EMERGENCY,
                "Immediate emergency attention required",
                "Critical warning signs (chest pain, shortness of breath)",
                true
        );
        when(triageEngine.evaluate(any(), any(), any(), any(), any())).thenReturn(emergencyTriage);

        MedicalSourceDto medlineSource = new MedicalSourceDto(
                "chest-pain", "Chest Pain Overview", "U.S. National Library of Medicine",
                "https://medlineplus.gov/chestpain.html", "2023", "Public Domain"
        );
        MedicalKnowledgeService.MedicalEvidence mockEvidence = new MedicalKnowledgeService.MedicalEvidence(
                Collections.emptyList(),
                List.of(medlineSource),
                "Chest pain evidence"
        );
        when(medicalKnowledgeService.retrieveEvidenceForIntake(any(), any())).thenReturn(mockEvidence);

        when(geminiAssessmentService.getModelName()).thenReturn("gemini-2.5-flash");
        when(assessmentRepository.saveAssessment(any(Assessment.class))).thenReturn(101L);

        AssessmentResponseDto response = assessmentService.createAssessment(emergencyRequest, "127.0.0.1");

        assertNotNull(response);
        assertEquals(101L, response.getId());
        assertEquals("EMERGENCY_OVERRIDE", response.getAssessmentStatus());
        assertEquals("EMERGENCY", response.getRecommendedCareLevel());
        assertTrue(response.getTriage().isEmergency());
        assertFalse(response.getGuidance().isEmpty());
        assertTrue(response.getGuidance().get(0).getRecommendation().contains("112 / 911"));

        // CRITICAL: Verify that the external Gemini API was NEVER called on emergency
        verify(geminiAssessmentService, never()).evaluateAssessment(any(), any(), any(), any(), any(), any());

        verify(assessmentRepository).saveAssessment(any(Assessment.class));
        verify(assessmentRepository).saveGuidance(eq(101L), anyList());
        verify(medicalKnowledgeService).persistProvenance(eq(101L), any());
    }

    @Test
    @DisplayName("Should create grounded assessment when Gemini succeeds with source references")
    void shouldCreateAssessmentWithGeminiAndSources() {
        AssessmentRequestDto request = new AssessmentRequestDto(
                "Mild fever for 2 days",
                List.of("Fever"),
                "1–3 days",
                "Moderate"
        );

        TriageDto mockTriage = new TriageDto(TriageLevel.MODERATE, "Consider doctor", "Moderate presentation", false);
        when(triageEngine.evaluate(any(), any(), any(), any(), any())).thenReturn(mockTriage);

        MedicalSourceDto feverSource = new MedicalSourceDto(
                "fever-adults", "Fever in Adults", "U.S. National Library of Medicine",
                "https://medlineplus.gov/fever.html", "2023", "Public Domain"
        );
        MedicalKnowledgeService.MedicalEvidence mockEvidence = new MedicalKnowledgeService.MedicalEvidence(
                Collections.emptyList(),
                List.of(feverSource),
                "Fever evidence"
        );
        when(medicalKnowledgeService.retrieveEvidenceForIntake(any(), any())).thenReturn(mockEvidence);

        GeminiAssessmentService.GeminiAssessmentResult mockAiResult = new GeminiAssessmentService.GeminiAssessmentResult(
                true, "COMPLETED", "gemini-1.5-flash", "Patient has mild fever",
                List.of(new PossibleConditionDto("Viral Syndrome", "POSSIBLE", "Consistent with fever", List.of("MedlinePlus"))),
                List.of(new GuidanceItemDto("Drink plenty of water.", "Hydration", List.of(feverSource), "Monitor temp")),
                List.of("Temp over 103F"),
                "PRIMARY_CARE", "Educational guidance", null, null
        );
        when(geminiAssessmentService.evaluateAssessment(any(), any(), any(), any(), any(), any())).thenReturn(mockAiResult);

        when(assessmentRepository.saveAssessment(any(Assessment.class))).thenReturn(202L);

        AssessmentResponseDto response = assessmentService.createAssessment(request, "127.0.0.1");

        assertNotNull(response);
        assertEquals(202L, response.getId());
        assertEquals("COMPLETED", response.getAssessmentStatus());
        assertEquals("gemini-1.5-flash", response.getModelName());
        assertEquals("PRIMARY_CARE", response.getRecommendedCareLevel());
        assertEquals(1, response.getPossibleConditions().size());
        assertEquals("Viral Syndrome", response.getPossibleConditions().get(0).getName());
        assertEquals(1, response.getGuidance().size());
        assertEquals("Drink plenty of water.", response.getGuidance().get(0).getRecommendation());
        assertFalse(response.getGuidance().get(0).getSupportingSources().isEmpty());
        assertEquals("https://medlineplus.gov/fever.html", response.getGuidance().get(0).getSupportingSources().get(0).getUrl());
    }

    @Test
    @DisplayName("Should gracefully fallback to source-grounded knowledge base when Gemini is unconfigured")
    void shouldFallbackToKnowledgeBaseWhenGeminiUnconfigured() {
        AssessmentRequestDto request = new AssessmentRequestDto(
                "Sore throat",
                List.of("Sore throat"),
                "1–3 days",
                "Mild"
        );

        TriageDto mockTriage = new TriageDto(TriageLevel.LOW, "Supportive care", "Mild presentation", false);
        when(triageEngine.evaluate(any(), any(), any(), any(), any())).thenReturn(mockTriage);

        MedicalSourceDto nhsSource = new MedicalSourceDto(
                "sore-throat", "Sore Throat", "NHS England",
                "https://www.nhs.uk/conditions/sore-throat/", "2023", "OGL"
        );
        MedicalKnowledgeService.MedicalEvidence mockEvidence = new MedicalKnowledgeService.MedicalEvidence(
                Collections.emptyList(),
                List.of(nhsSource),
                "Sore throat evidence"
        );
        when(medicalKnowledgeService.retrieveEvidenceForIntake(any(), any())).thenReturn(mockEvidence);
        when(medicalKnowledgeService.generateSourceGroundedFallbackGuidance(any())).thenReturn(List.of(
                new GuidanceItemDto("Gargle with warm salt water.", "Reduces pharyngeal pain", List.of(nhsSource), "Do not swallow")
        ));

        when(geminiAssessmentService.evaluateAssessment(any(), any(), any(), any(), any(), any())).thenReturn(
                GeminiAssessmentService.GeminiAssessmentResult.unconfigured("gemini-1.5-flash")
        );

        when(assessmentRepository.saveAssessment(any(Assessment.class))).thenReturn(303L);

        AssessmentResponseDto response = assessmentService.createAssessment(request, "127.0.0.1");

        assertNotNull(response);
        assertEquals(303L, response.getId());
        assertEquals("PREDICTION_UNAVAILABLE", response.getAssessmentStatus());
        assertEquals("SELF_CARE", response.getRecommendedCareLevel());
        assertFalse(response.getGuidance().isEmpty());
        assertEquals("Gargle with warm salt water.", response.getGuidance().get(0).getRecommendation());
        assertEquals("https://www.nhs.uk/conditions/sore-throat/", response.getGuidance().get(0).getSupportingSources().get(0).getUrl());
    }

    @Test
    @DisplayName("Should bypass Gemini and use grounded knowledge when user declines AI consent")
    void shouldBypassGeminiWhenConsentDeclined() {
        AssessmentRequestDto request = new AssessmentRequestDto(
                "Headache and light sensitivity",
                List.of("Headache"),
                "1–3 days",
                "Moderate"
        );
        request.setConsentForAiProcessing(false); // User opts out of external AI

        TriageDto mockTriage = new TriageDto(TriageLevel.MODERATE, "Primary care review", "Moderate headache", false);
        when(triageEngine.evaluate(any(), any(), any(), any(), any())).thenReturn(mockTriage);

        MedicalSourceDto nhsSource = new MedicalSourceDto(
                "headache", "Headache Overview", "NHS England",
                "https://www.nhs.uk/conditions/headache/", "2024", "OGL"
        );
        MedicalKnowledgeService.MedicalEvidence mockEvidence = new MedicalKnowledgeService.MedicalEvidence(
                Collections.emptyList(),
                List.of(nhsSource),
                "Headache evidence"
        );
        when(medicalKnowledgeService.retrieveEvidenceForIntake(any(), any())).thenReturn(mockEvidence);
        when(medicalKnowledgeService.generateSourceGroundedFallbackGuidance(any())).thenReturn(List.of(
                new GuidanceItemDto("Rest in a quiet, dark room.", "Reduces photophobia", List.of(nhsSource), "Seek care if worsening")
        ));
        when(assessmentRepository.saveAssessment(any(Assessment.class))).thenReturn(404L);

        AssessmentResponseDto response = assessmentService.createAssessment(request, "127.0.0.1");

        assertNotNull(response);
        assertEquals(404L, response.getId());
        assertEquals("AI_CONSENT_DECLINED", response.getAssessmentStatus());
        // Verify Gemini was NEVER invoked because user declined consent
        verify(geminiAssessmentService, never()).evaluateAssessment(any(), any(), any(), any(), any(), any());
    }

    @Test
    @DisplayName("Should throw ResourceNotFoundException when assessment ID does not exist")
    void shouldThrowWhenNotFound() {
        when(assessmentRepository.findById(999L)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () ->
                assessmentService.getAssessmentById(999L)
        );
    }
}
