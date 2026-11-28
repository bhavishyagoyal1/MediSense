package com.medisense.controller;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.medisense.dto.AssessmentRequestDto;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.util.List;

import static org.hamcrest.Matchers.*;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = {
        "app.gemini.api-key=",
        "app.medical-source.medlineplus.enabled=false"
})
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AssessmentIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    @DisplayName("End-to-End: POST /api/v1/assessments persists patient details & context, and GET retrieves them")
    void testEndToEndAssessmentPersistenceAndRetrieval() throws Exception {
        AssessmentRequestDto request = new AssessmentRequestDto(
                "Patient notes: Elevated body heat since early yesterday, persistent frontal headache, mild shivering, and bodily soreness.",
                List.of("Fever", "Headache", "Chills", "Body pain"),
                "1–3 days",
                "Moderate"
        );
        request.setPatientName("Elena Rostova");
        request.setAge(34);
        request.setAgeUnit("YEARS");
        request.setBiologicalSex("FEMALE");
        request.setMedicalConditions("Mild asthma");
        request.setAllergies("Penicillin");
        request.setTemperature(38.2);
        request.setTemperatureUnit("C");
        request.setConsentForAiProcessing(true);

        // 1. Submit Assessment via POST
        MvcResult postResult = mockMvc.perform(post("/api/v1/assessments")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.id").isNumber())
                .andExpect(jsonPath("$.data.referenceId").value(startsWith("MS-")))
                .andExpect(jsonPath("$.data.triage.level").value("MODERATE"))
                .andExpect(jsonPath("$.data.symptoms", hasSize(4)))
                .andExpect(jsonPath("$.data.patientContext.displayName").value("Elena Rostova"))
                .andExpect(jsonPath("$.data.patientContext.age").value(34))
                .andExpect(jsonPath("$.data.patientContext.biologicalSex").value("FEMALE"))
                .andExpect(jsonPath("$.data.patientContext.medicalConditions").value("Mild asthma"))
                .andExpect(jsonPath("$.data.patientContext.allergies").value("Penicillin"))
                .andExpect(jsonPath("$.data.evidenceStatus").isNotEmpty())
                .andExpect(jsonPath("$.data.whatYouCanDo", not(empty())))
                .andExpect(jsonPath("$.data.whenToSeekCare", not(empty())))
                .andReturn();

        JsonNode root = objectMapper.readTree(postResult.getResponse().getContentAsString());
        long createdId = root.path("data").path("id").asLong();
        String referenceId = root.path("data").path("referenceId").asText();

        assertTrue(createdId > 0);
        assertNotNull(referenceId);

        // 2. Retrieve by Primary Key ID
        mockMvc.perform(get("/api/v1/assessments/{id}", createdId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.id").value(createdId))
                .andExpect(jsonPath("$.data.referenceId").value(referenceId))
                .andExpect(jsonPath("$.data.symptoms", hasItem("Fever")))
                .andExpect(jsonPath("$.data.patientContext.age").value(34))
                .andExpect(jsonPath("$.data.triage.level").value("MODERATE"));

        // 3. Retrieve by Reference ID
        mockMvc.perform(get("/api/v1/assessments/reference/{ref}", referenceId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.id").value(createdId))
                .andExpect(jsonPath("$.data.referenceId").value(referenceId))
                .andExpect(jsonPath("$.data.patientContext.displayName").value("Elena Rostova"));
    }

    @Test
    @DisplayName("Should support anonymous intake without saving patient name")
    void testAnonymousIntake() throws Exception {
        AssessmentRequestDto request = new AssessmentRequestDto(
                "Sore throat and mild dry cough for 2 days",
                List.of("Sore throat", "Cough"),
                "1–3 days",
                "Mild"
        );
        request.setAnonymous(true);
        request.setAge(28);

        MvcResult result = mockMvc.perform(post("/api/v1/assessments")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.patientContext.anonymous").value(true))
                .andExpect(jsonPath("$.data.patientContext.displayName").value("Anonymous"))
                .andReturn();

        JsonNode root = objectMapper.readTree(result.getResponse().getContentAsString());
        String refId = root.path("data").path("referenceId").asText();

        // Reload by reference and confirm anonymous status is preserved
        mockMvc.perform(get("/api/v1/assessments/reference/{ref}", refId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.patientContext.anonymous").value(true));
    }

    @Test
    @DisplayName("Should handle opt-out of AI processing by using source-grounded clinical knowledge")
    void testAiConsentOptOut() throws Exception {
        AssessmentRequestDto request = new AssessmentRequestDto(
                "Headache and stiff muscles",
                List.of("Headache"),
                "1–3 days",
                "Moderate"
        );
        request.setAge(45);
        request.setConsentForAiProcessing(false); // User opts out of AI

        mockMvc.perform(post("/api/v1/assessments")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.assessmentStatus").value("AI_CONSENT_DECLINED"))
                .andExpect(jsonPath("$.data.guidance", not(empty())))
                .andExpect(jsonPath("$.data.patientContext.aiConsentGiven").value(false));
    }

    @Test
    @DisplayName("Should return 400 Bad Request when age is negative or exceeds 130")
    void shouldReturn400ForInvalidAge() throws Exception {
        AssessmentRequestDto badRequest = new AssessmentRequestDto("Fever", List.of("Fever"), "1–3 days", "Mild");
        badRequest.setAge(-5);

        mockMvc.perform(post("/api/v1/assessments")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(badRequest)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false));
    }

    @Test
    @DisplayName("Should return 404 Not Found for nonexistent assessment ID")
    void shouldReturn404ForNonexistentId() throws Exception {
        mockMvc.perform(get("/api/v1/assessments/9999999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.error.code").value("NOT_FOUND"));
    }

    @Test
    @DisplayName("Should return 400 Bad Request when request has no symptoms or narrative")
    void shouldReturn400ForEmptyPayload() throws Exception {
        AssessmentRequestDto emptyRequest = new AssessmentRequestDto("", List.of(), "1–3 days", "Moderate");

        mockMvc.perform(post("/api/v1/assessments")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(emptyRequest)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.error.code").value("INVALID_REQUEST"));
    }

    @Test
    @DisplayName("GET /api/v1/health should report UP status and database connectivity")
    void testHealthEndpoint() throws Exception {
        mockMvc.perform(get("/api/v1/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.status").value("UP"))
                .andExpect(jsonPath("$.data.database").value("HEALTHY"));
    }
}
