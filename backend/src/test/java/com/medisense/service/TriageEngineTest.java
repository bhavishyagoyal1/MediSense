package com.medisense.service;

import com.medisense.dto.TriageDto;
import com.medisense.model.TriageLevel;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class TriageEngineTest {

    private TriageEngine triageEngine;

    @BeforeEach
    void setUp() {
        triageEngine = new TriageEngine();
    }

    @Test
    @DisplayName("Should detect emergency on combined red flags (chest_pain + shortness_of_breath) in structured symptoms")
    void shouldTriggerEmergencyOnCombinedRedFlagsInStructuredSymptoms() {
        TriageDto triage = triageEngine.evaluate(
                null,
                List.of("chest_pain", "shortness_of_breath"),
                "1–3 days",
                "Moderate"
        );

        assertNotNull(triage);
        assertEquals(TriageLevel.EMERGENCY, triage.getLevel());
        assertTrue(triage.isEmergency());
        assertTrue(triage.getExplanation().contains("chest pain"));
        assertTrue(triage.getExplanation().contains("shortness of breath"));
    }

    @Test
    @DisplayName("Should detect emergency on individual red flag in structured symptoms")
    void shouldTriggerEmergencyOnIndividualRedFlagInStructuredSymptoms() {
        TriageDto triage = triageEngine.evaluate(
                "",
                List.of("chest_pain"),
                "Less than 24 hours",
                "Moderate"
        );

        assertEquals(TriageLevel.EMERGENCY, triage.getLevel());
        assertTrue(triage.isEmergency());
    }

    @Test
    @DisplayName("Should unconditionally override self-reported 'Mild' severity when red flag is present")
    void shouldOverrideConflictingMildSeverityWithEmergency() {
        TriageDto triage = triageEngine.evaluate(
                "I feel okay overall but have sharp chest pain",
                List.of("chest_pain", "mild_cough"),
                "Less than 24 hours",
                "Mild"
        );

        assertEquals(TriageLevel.EMERGENCY, triage.getLevel(),
                "Emergency red flag must unconditionally override conflicting 'Mild' severity");
        assertTrue(triage.isEmergency());
    }

    @Test
    @DisplayName("Should detect emergency on severe neurological red flags (unconscious, seizure, stroke)")
    void shouldTriggerEmergencyOnNeurologicalRedFlags() {
        TriageDto seizure = triageEngine.evaluate(null, List.of("seizure"), "1–3 days", "Moderate");
        assertEquals(TriageLevel.EMERGENCY, seizure.getLevel());
        assertTrue(seizure.isEmergency());

        TriageDto syncope = triageEngine.evaluate(null, List.of("unconscious"), "Less than 24 hours", "Mild");
        assertEquals(TriageLevel.EMERGENCY, syncope.getLevel());
        assertTrue(syncope.isEmergency());

        TriageDto stroke = triageEngine.evaluate("Patient has sudden numbness and slurred speech", List.of(), "Less than 24 hours", "Significant");
        assertEquals(TriageLevel.EMERGENCY, stroke.getLevel());
        assertTrue(stroke.isEmergency());
    }

    @Test
    @DisplayName("Should detect emergency on anaphylaxis, cyanosis, and severe bleeding")
    void shouldTriggerEmergencyOnCirculatoryAndAnaphylaxis() {
        TriageDto bleeding = triageEngine.evaluate(null, List.of("coughing_blood"), "1–3 days", "Moderate");
        assertEquals(TriageLevel.EMERGENCY, bleeding.getLevel());
        assertTrue(bleeding.isEmergency());

        TriageDto cyanosis = triageEngine.evaluate(null, List.of("cyanosis"), "Less than 24 hours", "Moderate");
        assertEquals(TriageLevel.EMERGENCY, cyanosis.getLevel());
        assertTrue(cyanosis.isEmergency());

        TriageDto anaphylaxis = triageEngine.evaluate("Sudden throat swelling after eating peanuts", List.of(), "Less than 24 hours", "Significant");
        assertEquals(TriageLevel.EMERGENCY, anaphylaxis.getLevel());
        assertTrue(anaphylaxis.isEmergency());
    }

    @Test
    @DisplayName("Should handle unknown and unrecognized symptoms gracefully without triggering false emergency")
    void shouldHandleUnknownSymptomsGracefully() {
        TriageDto triage = triageEngine.evaluate(
                "My arm feels strangely tinged with green dots",
                List.of("unknown_symptom_xyz", "strange_aura"),
                "1–3 days",
                "Mild"
        );

        assertNotNull(triage);
        assertNotEquals(TriageLevel.EMERGENCY, triage.getLevel());
        assertFalse(triage.isEmergency());
        assertEquals(TriageLevel.LOW, triage.getLevel());
    }

    @Test
    @DisplayName("Should be completely null-safe and handle empty or missing inputs")
    void shouldHandleNullAndEmptyInputsSafely() {
        TriageDto triage = triageEngine.evaluate(null, null, null, null);

        assertNotNull(triage);
        assertEquals(TriageLevel.LOW, triage.getLevel());
        assertFalse(triage.isEmergency());

        TriageDto emptyList = triageEngine.evaluate("   ", Collections.emptyList(), "", "Unknown");
        assertNotNull(emptyList);
        assertEquals(TriageLevel.LOW, emptyList.getLevel());
        assertFalse(emptyList.isEmergency());
    }

    @Test
    @DisplayName("Should escalate to HIGH_URGENT for high fever presentation with severe disruption")
    void shouldTriggerHighUrgentOnSeverePresentation() {
        TriageDto triage = triageEngine.evaluate(
                "High fever and severe chills",
                List.of("fever", "chills"),
                "1–3 days",
                "Significant"
        );

        assertEquals(TriageLevel.HIGH_URGENT, triage.getLevel());
        assertFalse(triage.isEmergency());
    }

    @Test
    @DisplayName("Should assign MODERATE triage for multi-symptom flu-like presentation")
    void shouldAssignModerateForCommonSymptoms() {
        TriageDto triage = triageEngine.evaluate(
                "Feeling weak and slightly warm",
                List.of("fever", "headache", "cough"),
                "1–3 days",
                "Moderate"
        );

        assertEquals(TriageLevel.MODERATE, triage.getLevel());
        assertFalse(triage.isEmergency());
    }

    @Test
    @DisplayName("Should assign LOW triage for mild, self-limiting scratchy throat")
    void shouldAssignLowForMildPresentation() {
        TriageDto triage = triageEngine.evaluate(
                "Slight scratchy throat after waking up",
                List.of("sore throat"),
                "Less than 24 hours",
                "Mild"
        );

        assertEquals(TriageLevel.LOW, triage.getLevel());
        assertFalse(triage.isEmergency());
        assertTrue(triage.getTitle().contains("General supportive self-care"));
    }
}
