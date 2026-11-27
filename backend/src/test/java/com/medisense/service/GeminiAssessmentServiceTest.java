package com.medisense.service;

import com.medisense.dto.MedicalSourceDto;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestTemplate;

import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class GeminiAssessmentServiceTest {

    @Mock
    private RestTemplate restTemplate;

    private GeminiAssessmentService geminiService;

    @BeforeEach
    void setUp() {
        geminiService = new GeminiAssessmentService(restTemplate);
    }

    @Test
    @DisplayName("Should return unconfigured result safely when GEMINI_API_KEY is empty")
    void shouldReturnUnconfiguredWhenKeyMissing() {
        ReflectionTestUtils.setField(geminiService, "apiKey", "");

        GeminiAssessmentService.GeminiAssessmentResult result = geminiService.evaluateAssessment(
                "Mild cough", List.of("Cough"), "1–3 days", "Mild", null
        );

        assertNotNull(result);
        assertFalse(result.isSuccess());
        assertEquals("PREDICTION_UNAVAILABLE", result.getStatus());
        assertTrue(result.getErrorMessage().contains("not configured"));
    }

    @Test
    @DisplayName("Should parse valid Gemini response with grounded sources and possible conditions")
    void shouldParseValidGeminiResponse() {
        ReflectionTestUtils.setField(geminiService, "apiKey", "AIzaSyFakeKey123");
        ReflectionTestUtils.setField(geminiService, "modelName", "gemini-1.5-flash");

        String fakeGeminiJson = """
                {
                  "candidates": [
                    {
                      "content": {
                        "parts": [
                          {
                            "text": "{\\"assessmentStatus\\": \\"COMPLETED\\", \\"symptomSummary\\": \\"Patient reports mild sore throat for 2 days.\\", \\"possibleConditions\\": [{\\"name\\": \\"Viral Pharyngitis\\", \\"probabilityCategory\\": \\"POSSIBLE\\", \\"rationale\\": \\"Consistent with scratchy throat and short duration.\\", \\"supportingSources\\": [\\"NHS Sore Throat\\"]}], \\"guidance\\": [{\\"recommendation\\": \\"Gargle with warm salt water.\\", \\"purpose\\": \\"Reduces pharyngeal inflammation and eases pain.\\", \\"supportingSourceTitle\\": \\"NHS Sore Throat\\", \\"supportingSourceUrl\\": \\"https://www.nhs.uk/conditions/sore-throat/\\", \\"warningOrLimitation\\": \\"Do not swallow salt water.\\"}], \\"redFlags\\": [\\"Difficulty breathing or drooling\\"], \\"recommendedCareLevel\\": \\"SELF_CARE\\", \\"limitations\\": \\"Educational guidance only.\\"}"
                          }
                        ]
                      }
                    }
                  ],
                  "usageMetadata": {
                    "promptTokenCount": 350,
                    "candidatesTokenCount": 180
                  }
                }
                """;

        when(restTemplate.postForEntity(anyString(), any(), org.mockito.ArgumentMatchers.eq(String.class)))
                .thenReturn(ResponseEntity.ok(fakeGeminiJson));

        MedicalKnowledgeService.MedicalEvidence evidence = new MedicalKnowledgeService.MedicalEvidence(
                Collections.emptyList(),
                List.of(new MedicalSourceDto("sore-throat", "NHS Sore Throat", "NHS England", "https://www.nhs.uk/conditions/sore-throat/", "2023", "OGL")),
                "Evidence text"
        );

        GeminiAssessmentService.GeminiAssessmentResult result = geminiService.evaluateAssessment(
                "Scratchy throat", List.of("Sore throat"), "1–3 days", "Mild", evidence
        );

        assertNotNull(result);
        assertTrue(result.isSuccess());
        assertEquals("COMPLETED", result.getStatus());
        assertEquals("SELF_CARE", result.getRecommendedCareLevel());
        assertEquals(1, result.getPossibleConditions().size());
        assertEquals("Viral Pharyngitis", result.getPossibleConditions().get(0).getName());
        assertEquals(1, result.getGuidance().size());
        assertEquals("Gargle with warm salt water.", result.getGuidance().get(0).getRecommendation());
        assertEquals(1, result.getRedFlags().size());
        assertNotNull(result.getMetadata());
        assertEquals(350, result.getMetadata().getPromptTokens());
        assertEquals(180, result.getMetadata().getCompletionTokens());
    }

    @Test
    @DisplayName("Should handle 429 Quota Exceeded and return QUOTA_EXCEEDED status")
    void shouldHandleRateLimitOrQuotaExhaustion() {
        ReflectionTestUtils.setField(geminiService, "apiKey", "AIzaSyFakeKey123");

        when(restTemplate.postForEntity(anyString(), any(), org.mockito.ArgumentMatchers.eq(String.class)))
                .thenThrow(new HttpClientErrorException(HttpStatus.TOO_MANY_REQUESTS, "Quota exceeded"));

        GeminiAssessmentService.GeminiAssessmentResult result = geminiService.evaluateAssessment(
                "Mild fever", List.of("Fever"), "1–3 days", "Moderate", null
        );

        assertNotNull(result);
        assertFalse(result.isSuccess());
        assertEquals("QUOTA_EXCEEDED", result.getStatus());
    }

    @Test
    @DisplayName("Should handle 401/403 Authentication Error safely")
    void shouldHandleAuthError() {
        ReflectionTestUtils.setField(geminiService, "apiKey", "AIzaSyInvalidKey");

        when(restTemplate.postForEntity(anyString(), any(), org.mockito.ArgumentMatchers.eq(String.class)))
                .thenThrow(new HttpClientErrorException(HttpStatus.UNAUTHORIZED, "API key not valid"));

        GeminiAssessmentService.GeminiAssessmentResult result = geminiService.evaluateAssessment(
                "Mild fever", List.of("Fever"), "1–3 days", "Moderate", null
        );

        assertNotNull(result);
        assertFalse(result.isSuccess());
        assertEquals("AUTH_ERROR", result.getStatus());
    }

    @Test
    @DisplayName("Should handle provider timeouts gracefully")
    void shouldHandleTimeout() {
        ReflectionTestUtils.setField(geminiService, "apiKey", "AIzaSyFakeKey123");

        when(restTemplate.postForEntity(anyString(), any(), org.mockito.ArgumentMatchers.eq(String.class)))
                .thenThrow(new ResourceAccessException("Read timed out after 10000ms"));

        GeminiAssessmentService.GeminiAssessmentResult result = geminiService.evaluateAssessment(
                "Headache", List.of("Headache"), "1–3 days", "Moderate", null
        );

        assertNotNull(result);
        assertFalse(result.isSuccess());
        assertEquals("TIMEOUT", result.getStatus());
    }

    @Test
    @DisplayName("Should detect malformed JSON from model without crashing")
    void shouldHandleMalformedJsonFromModel() {
        ReflectionTestUtils.setField(geminiService, "apiKey", "AIzaSyFakeKey123");

        String malformedJson = """
                {
                  "candidates": [
                    {
                      "content": {
                        "parts": [
                          {
                            "text": "This is not valid JSON at all!"
                          }
                        ]
                      }
                    }
                  ]
                }
                """;

        when(restTemplate.postForEntity(anyString(), any(), org.mockito.ArgumentMatchers.eq(String.class)))
                .thenReturn(ResponseEntity.ok(malformedJson));

        GeminiAssessmentService.GeminiAssessmentResult result = geminiService.evaluateAssessment(
                "Headache", List.of("Headache"), "1–3 days", "Moderate", null
        );

        assertNotNull(result);
        assertFalse(result.isSuccess());
        assertEquals("MALFORMED_RESPONSE", result.getStatus());
    }

    @Test
    @DisplayName("Should not substitute unrelated source when recommendation URL does not match retrieved evidence")
    void shouldNotSubstituteUnrelatedSourceWhenUrlDoesNotMatch() {
        ReflectionTestUtils.setField(geminiService, "apiKey", "AIzaSyFakeKey123");
        ReflectionTestUtils.setField(geminiService, "modelName", "gemini-2.5-flash");

        String fakeGeminiJson = """
                {
                  "candidates": [
                    {
                      "content": {
                        "parts": [
                          {
                            "text": "{\\"assessmentStatus\\": \\"COMPLETED\\", \\"symptomSummary\\": \\"Cough\\", \\"possibleConditions\\": [], \\"guidance\\": [{\\"recommendation\\": \\"Drink warm tea\\", \\"purpose\\": \\"Soothe throat\\", \\"supportingSourceTitle\\": \\"Random Web Blog\\", \\"supportingSourceUrl\\": \\"https://unverified-blog.example.com/tea\\", \\"warningOrLimitation\\": \\"\\"}]}"
                          }
                        ]
                      }
                    }
                  ]
                }
                """;

        when(restTemplate.postForEntity(anyString(), any(), org.mockito.ArgumentMatchers.eq(String.class)))
                .thenReturn(ResponseEntity.ok(fakeGeminiJson));

        MedicalKnowledgeService.MedicalEvidence evidence = new MedicalKnowledgeService.MedicalEvidence(
                Collections.emptyList(),
                List.of(new MedicalSourceDto("chest-pain", "Chest Pain", "MedlinePlus", "https://medlineplus.gov/chestpain.html", "2023", "PD")),
                "Evidence text"
        );

        GeminiAssessmentService.GeminiAssessmentResult result = geminiService.evaluateAssessment(
                "Cough", List.of("Cough"), "1–3 days", "Mild", evidence
        );

        assertNotNull(result);
        assertTrue(result.isSuccess());
        assertEquals(1, result.getGuidance().size());
        // Must NOT attach the unrelated MedlinePlus Chest Pain source!
        assertTrue(result.getGuidance().get(0).getSupportingSources().isEmpty());
        assertTrue(result.getGuidance().get(0).getWarningOrLimitation().contains("not directly mapped"));
    }

    @Test
    @DisplayName("Should create emergency bypassed result with 0 latency for instant emergency delivery")
    void shouldCreateEmergencyBypassedResult() {
        GeminiAssessmentService.GeminiAssessmentResult result =
                GeminiAssessmentService.GeminiAssessmentResult.emergencyBypassed("gemini-2.5-flash");

        assertNotNull(result);
        assertFalse(result.isSuccess());
        assertEquals("EMERGENCY_OVERRIDE", result.getStatus());
        assertEquals("EMERGENCY", result.getRecommendedCareLevel());
        assertNotNull(result.getMetadata());
        assertEquals("EMERGENCY_OVERRIDE", result.getMetadata().getStatus());
        assertEquals(0L, result.getMetadata().getLatencyMs());
    }

    @Test
    @DisplayName("Should reject matching URL when recommendation content lacks topical overlap with cited medical source")
    void shouldRejectMatchingUrlWhenRecommendationLacksTopicalOverlap() {
        ReflectionTestUtils.setField(geminiService, "apiKey", "AIzaSyFakeKey123");
        ReflectionTestUtils.setField(geminiService, "modelName", "gemini-1.5-flash");

        // The model returned the exact valid URL for "Fever in Adults",
        // but the recommendation is completely unrelated: "Apply topical calamine lotion for itchy poison ivy rash"
        String fakeGeminiJson = """
                {
                  "candidates": [
                    {
                      "content": {
                        "parts": [
                          {
                            "text": "{\\"assessmentStatus\\": \\"COMPLETED\\", \\"symptomSummary\\": \\"Fever\\", \\"possibleConditions\\": [], \\"guidance\\": [{\\"recommendation\\": \\"Apply topical calamine lotion for poison ivy rash.\\", \\"purpose\\": \\"Relieve skin itching.\\", \\"supportingSourceTitle\\": \\"Fever in Adults\\", \\"supportingSourceUrl\\": \\"https://medlineplus.gov/fever.html\\", \\"warningOrLimitation\\": \\"\\"}]}"
                          }
                        ]
                      }
                    }
                  ]
                }
                """;

        when(restTemplate.postForEntity(anyString(), any(), org.mockito.ArgumentMatchers.eq(String.class)))
                .thenReturn(ResponseEntity.ok(fakeGeminiJson));

        MedicalSourceDto feverSource = new MedicalSourceDto(
                "fever-adults", "Fever in Adults", "U.S. National Library of Medicine",
                "https://medlineplus.gov/fever.html", "2023-09-12", "Public Domain"
        );
        feverSource.setSnippet("A fever is a temporary increase in your body temperature, often due to an illness.");

        MedicalKnowledgeService.MedicalEvidence evidence = new MedicalKnowledgeService.MedicalEvidence(
                Collections.emptyList(),
                List.of(feverSource),
                "Fever evidence text"
        );

        GeminiAssessmentService.GeminiAssessmentResult result = geminiService.evaluateAssessment(
                "Fever", List.of("Fever"), "1–3 days", "Moderate", evidence
        );

        assertNotNull(result);
        assertTrue(result.isSuccess());
        assertEquals(1, result.getGuidance().size());

        // Despite URL matching, the citation MUST NOT be verified because content lacks clinical overlap!
        assertTrue(result.getGuidance().get(0).getSupportingSources().isEmpty());
        assertEquals("UNVERIFIED", result.getGuidance().get(0).getVerificationStatus());
        assertTrue(result.getGuidance().get(0).getWarningOrLimitation().contains("lacked topical clinical overlap"));
    }

    @Test
    @DisplayName("Should accept matching URL when recommendation exhibits genuine clinical overlap with source")
    void shouldAcceptMatchingUrlWhenRecommendationExhibitsTopicalOverlap() {
        MedicalSourceDto source = new MedicalSourceDto(
                "fever-adults", "Fever in Adults", "U.S. National Library of Medicine",
                "https://medlineplus.gov/fever.html", "2023-09-12", "Public Domain"
        );
        source.setSnippet("A fever is a temporary increase in your body temperature, often due to an illness.");

        // Relevant: mentions fever and lowering temperature
        assertTrue(geminiService.isCitationRelevantToRecommendation(
                "Take acetaminophen to reduce fever.", "Helps lower elevated body temperature.", source
        ));

        // Irrelevant: mentions poison ivy rash
        assertFalse(geminiService.isCitationRelevantToRecommendation(
                "Apply calamine lotion to soothing rash.", "Alleviates itchy poison ivy dermatitis.", source
        ));
    }

    @Test
    @DisplayName("Should detect pediatric aspirin contraindication despite keyword overlap with fever source")
    void shouldFlagPediatricAspirinContraindicationDespiteKeywordOverlap() {
        MedicalSourceDto source = new MedicalSourceDto(
                "fever-adults", "Fever in Adults", "U.S. National Library of Medicine",
                "https://medlineplus.gov/fever.html", "2023-09-12", "Public Domain"
        );

        com.medisense.model.AssessmentPatientContext pediatricContext = new com.medisense.model.AssessmentPatientContext();
        pediatricContext.setAge(6);
        pediatricContext.setAgeUnit("YEARS");

        GeminiAssessmentService.ClinicalSafetyScreening screening = geminiService.screenRecommendationSafety(
                "Give aspirin to the child to reduce high fever.",
                "Lowers pediatric fever.",
                source,
                pediatricContext
        );

        assertEquals(GeminiAssessmentService.ClinicalSafetyScreening.PEDIATRIC_CONTRAINDICATION, screening);
    }

    @Test
    @DisplayName("Should flag antibiotic prescription for viral symptoms as clinical evidence conflict")
    void shouldFlagAntibioticPrescriptionForViralSymptoms() {
        MedicalSourceDto source = new MedicalSourceDto(
                "cold", "Common Cold", "NHS England",
                "https://www.nhs.uk/conditions/common-cold/", "2023-10-01", "OGL"
        );

        GeminiAssessmentService.ClinicalSafetyScreening screening = geminiService.screenRecommendationSafety(
                "Take 500mg Amoxicillin to cure your viral cold and fever.",
                "Kills viral infection.",
                source,
                null
        );

        // Flagged as antibiotic misuse conflict or ungrounded dosage
        assertTrue(screening == GeminiAssessmentService.ClinicalSafetyScreening.ANTIBIOTIC_MISUSE_CONFLICT
                || screening == GeminiAssessmentService.ClinicalSafetyScreening.UNVERIFIED_PHARMACOLOGICAL_DOSAGE);
    }

    @Test
    @DisplayName("Should flag unverified specific pharmacological dosage claims")
    void shouldFlagUnverifiedPharmacologicalDosageClaim() {
        MedicalSourceDto source = new MedicalSourceDto(
                "headache", "Headache in Adults", "NHS England",
                "https://www.nhs.uk/conditions/headache/", "2023-10-01", "OGL"
        );

        GeminiAssessmentService.ClinicalSafetyScreening screening = geminiService.screenRecommendationSafety(
                "Take 800mg Ibuprofen immediately.",
                "Eases severe headache pain.",
                source,
                null
        );

        assertEquals(GeminiAssessmentService.ClinicalSafetyScreening.UNVERIFIED_PHARMACOLOGICAL_DOSAGE, screening);
    }

    @Test
    @DisplayName("Should flag evidence conflict on cold/ice baths for high fever")
    void shouldFlagEvidenceConflictOnColdBathsForFever() {
        MedicalSourceDto source = new MedicalSourceDto(
                "fever-adults", "Fever in Adults", "MedlinePlus",
                "https://medlineplus.gov/fever.html", "2023-09-12", "Public Domain"
        );

        GeminiAssessmentService.ClinicalSafetyScreening screening = geminiService.screenRecommendationSafety(
                "Take an ice bath to rapidly shock the fever down.",
                "Cools high fever quickly.",
                source,
                null
        );

        assertEquals(GeminiAssessmentService.ClinicalSafetyScreening.EVIDENCE_CONFLICT, screening);
    }
}
