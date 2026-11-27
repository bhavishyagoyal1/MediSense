package com.medisense.service;

import com.medisense.dto.TriageDto;
import com.medisense.model.TriageLevel;
import org.springframework.stereotype.Component;

import java.util.*;

@Component
public class TriageEngine {

    // Physiological red-flag keywords and emergency warning signs
    private static final List<String> EMERGENCY_WARNING_SIGNS = List.of(
            // Cardiac & severe chest symptoms
            "chest pain", "chest discomfort", "pressure in chest", "tightness in chest",
            "chest pressure", "chest tightness", "crushing chest", "angina", "heart attack", "cardiac arrest",
            // Acute respiratory distress
            "shortness of breath", "difficulty breathing", "cannot breathe", "severe breath",
            "struggling to breathe", "gasping for air", "dyspnea", "respiratory distress", "asphyxiation", "choking",
            // Severe neurological & consciousness compromise
            "unconscious", "passed out", "loss of consciousness", "fainting", "syncope", "blackout",
            "seizure", "convulsions", "stroke", "sudden numbness", "facial droop", "paralysis",
            "slurred speech", "inability to speak", "weakness on one side",
            // Severe hemorrhage, cyanosis & anaphylaxis
            "coughing blood", "coughing up blood", "hemoptysis", "vomiting blood", "heavy bleeding", "severe bleeding",
            "hemorrhage", "uncontrolled bleeding", "anaphylaxis", "severe allergic",
            "throat swelling", "swelling of throat", "airway swelling",
            "cyanosis", "bluish lips", "blue skin", "bluish skin",
            // Psychiatric emergency
            "suicidal", "suicide", "harm myself", "want to die"
    );

    // Urgent clinical warning signs (warrants 24-hour evaluation)
    private static final List<String> URGENT_WARNING_SIGNS = List.of(
            "high fever", "stiff neck", "worst headache", "thunderclap headache",
            "confusion", "disoriented", "dehydrated", "inability to keep liquids",
            "persistent vomiting", "blood in stool", "severe abdominal pain", "appendicitis"
    );

    public TriageDto evaluate(String reportedText, List<String> symptoms, String onsetDuration, String severity) {
        return evaluate(reportedText, symptoms, onsetDuration, severity, null);
    }

    public TriageDto evaluate(String reportedText, List<String> symptoms, String onsetDuration, String severity,
                              com.medisense.model.AssessmentPatientContext patientContext) {
        String narrative = reportedText != null ? reportedText.toLowerCase(Locale.ROOT) : "";
        
        // Normalize structured symptoms: lowercased, spaces replacing underscores and hyphens
        Set<String> normalizedSymptoms = new LinkedHashSet<>();
        if (symptoms != null) {
            for (String s : symptoms) {
                if (s != null && !s.trim().isEmpty()) {
                    String norm = s.trim().toLowerCase(Locale.ROOT).replace('_', ' ').replace('-', ' ');
                    normalizedSymptoms.add(norm);
                }
            }
        }

        // =========================================================================
        // RULE 1: CRITICAL PHYSIOLOGICAL EMERGENCY (UNCONDITIONAL OVERRIDE)
        // Evaluates BOTH free-text narrative AND structured symptoms list.
        // Emergency warning signs MUST unconditionally override any self-reported
        // "Mild" severity, short onset duration, or presence of non-critical symptoms.
        // =========================================================================
        List<String> detectedEmergencySigns = new ArrayList<>();

        for (String sign : EMERGENCY_WARNING_SIGNS) {
            boolean inNarrative = narrative.contains(sign) && !isNegated(narrative, sign);
            boolean inSymptoms = normalizedSymptoms.stream()
                    .anyMatch(s -> s.equals(sign) || s.contains(sign));

            if (inNarrative || inSymptoms) {
                detectedEmergencySigns.add(sign);
            }
        }

        // Physiological vital signs emergency check
        if (patientContext != null) {
            if (patientContext.getTemperatureCelsius() != null && patientContext.getTemperatureCelsius() >= 40.5) {
                detectedEmergencySigns.add("hyperpyrexia (temperature >= 40.5°C / 105°F)");
            }
            if ("MONTHS".equalsIgnoreCase(patientContext.getAgeUnit()) && patientContext.getAge() <= 3) {
                boolean hasFever = normalizedSymptoms.stream().anyMatch(s -> s.contains("fever")) || narrative.contains("fever");
                if (hasFever) {
                    detectedEmergencySigns.add("infant under 3 months with fever");
                }
            }
        }

        if (!detectedEmergencySigns.isEmpty()) {
            String combinedSigns = String.join(", ", detectedEmergencySigns);
            return new TriageDto(
                    TriageLevel.EMERGENCY,
                    "Immediate emergency medical attention required",
                    "Your reported symptoms include critical physiological warning signs (" + combinedSigns +
                            ") that require immediate clinical evaluation. Please call emergency services (112 / 911) " +
                            "or proceed to the nearest emergency department right away. Do not wait or drive yourself.",
                    true
            );
        }

        // =========================================================================
        // RULE 2: HIGH / URGENT CLINICAL THRESHOLD
        // Requires evaluation within 24 hours.
        // =========================================================================
        List<String> detectedUrgentSigns = new ArrayList<>();
        for (String sign : URGENT_WARNING_SIGNS) {
            boolean inNarrative = narrative.contains(sign);
            boolean inSymptoms = normalizedSymptoms.stream()
                    .anyMatch(s -> s.equals(sign) || s.contains(sign));

            if (inNarrative || inSymptoms) {
                detectedUrgentSigns.add(sign);
            }
        }

        if (!detectedUrgentSigns.isEmpty()) {
            String combinedSigns = String.join(", ", detectedUrgentSigns);
            return new TriageDto(
                    TriageLevel.HIGH_URGENT,
                    "Seek prompt professional medical care",
                    "Your symptom presentation notes concerning clinical markers (" + combinedSigns +
                            ") that warrant prompt evaluation by a physician within 24 hours. Do not delay if symptoms escalate.",
                    false
            );
        }

        boolean isSignificantSeverity = "Significant".equalsIgnoreCase(severity)
                || "High".equalsIgnoreCase(severity)
                || "Severe".equalsIgnoreCase(severity);

        boolean hasDizziness = normalizedSymptoms.contains("dizziness")
                || narrative.contains("dizziness")
                || narrative.contains("vertigo");

        boolean hasFever = normalizedSymptoms.contains("fever")
                || narrative.contains("fever");

        boolean hasChills = normalizedSymptoms.contains("chills")
                || narrative.contains("chills");

        boolean hasProlongedDuration = "More than a week".equalsIgnoreCase(onsetDuration)
                || "4–7 days".equalsIgnoreCase(onsetDuration);

        // High fever presentation or acute dizziness + fever
        if (isSignificantSeverity || (hasDizziness && hasFever) || (hasFever && hasChills && isSignificantSeverity)) {
            String urgentExplanation;
            if (!normalizedSymptoms.isEmpty()) {
                urgentExplanation = "Your reported symptom severity and presentation (" + String.join(", ", normalizedSymptoms) + ") indicate acute physical distress. We recommend scheduling an immediate in-person evaluation at an urgent care clinic or outpatient hospital.";
            } else {
                urgentExplanation = "Your symptom severity and presentation indicate acute physical distress. We recommend scheduling an immediate in-person evaluation at an urgent care clinic or outpatient hospital.";
            }
            return new TriageDto(
                    TriageLevel.HIGH_URGENT,
                    "Seek prompt professional medical care",
                    urgentExplanation,
                    false
            );
        }

        // =========================================================================
        // RULE 3: MODERATE THRESHOLD
        // =========================================================================
        boolean isModerate = "Moderate".equalsIgnoreCase(severity);
        boolean hasMultipleSymptoms = normalizedSymptoms.size() >= 3;
        boolean hasProlongedModerate = hasProlongedDuration && (isModerate || !normalizedSymptoms.isEmpty());

        if (isModerate || hasMultipleSymptoms || hasProlongedModerate) {
            String specificExplanation = buildModerateExplanation(normalizedSymptoms, narrative, hasFever);
            return new TriageDto(
                    TriageLevel.MODERATE,
                    "Consider professional medical advice",
                    specificExplanation,
                    false
            );
        }

        // =========================================================================
        // RULE 4: LOW / MILD BASELINE
        // =========================================================================
        String mildExplanation;
        if (!normalizedSymptoms.isEmpty()) {
            mildExplanation = "Your reported symptoms (" + String.join(", ", normalizedSymptoms) + ") suggest a mild, self-limiting presentation. Focus on rest and hydration. Seek medical care if new symptoms develop or if illness persists beyond several days.";
        } else {
            mildExplanation = "Your symptoms suggest a mild, self-limiting presentation. Focus on rest and hydration. Seek medical care if new symptoms develop or if illness persists beyond several days.";
        }

        return new TriageDto(
                TriageLevel.LOW,
                "General supportive self-care",
                mildExplanation,
                false
        );
    }

    private String buildModerateExplanation(Set<String> normalizedSymptoms, String narrative, boolean hasFever) {
        if (hasFever) {
            return "Your symptoms may benefit from a consultation with a primary care doctor, particularly if fever persists beyond 72 hours, body temperature exceeds 102°F (38.9°C), or symptoms worsen.";
        }

        if (normalizedSymptoms.contains("vomiting") || narrative.contains("vomiting")
                || normalizedSymptoms.contains("nausea") || narrative.contains("nausea")) {
            return "Your symptoms may benefit from a consultation with a primary care doctor, particularly if vomiting prevents keeping fluids down, signs of dehydration develop, or symptoms persist beyond 48 hours.";
        }

        if (normalizedSymptoms.contains("stomach pain") || normalizedSymptoms.contains("abdominal pain")
                || narrative.contains("stomach pain") || narrative.contains("abdominal pain")) {
            return "Your symptoms may benefit from a consultation with a primary care doctor, particularly if abdominal discomfort intensifies, localizes, or does not improve with supportive care.";
        }

        if (normalizedSymptoms.contains("diarrhea") || normalizedSymptoms.contains("diarrhoea")
                || narrative.contains("diarrhea") || narrative.contains("diarrhoea")) {
            return "Your symptoms may benefit from a consultation with a primary care doctor, particularly if frequent diarrhea persists beyond 48 hours, causes dehydration, or is accompanied by severe cramping.";
        }

        if (normalizedSymptoms.contains("headache") || narrative.contains("headache") || narrative.contains("migraine")) {
            return "Your symptoms may benefit from a consultation with a primary care doctor, particularly if your headache escalates in severity, persists beyond 48 hours, or is accompanied by visual changes.";
        }

        if (normalizedSymptoms.contains("cough") || narrative.contains("cough")) {
            return "Your symptoms may benefit from a consultation with a primary care doctor, particularly if your cough persists beyond 2–3 weeks, produces colored phlegm, or causes chest soreness.";
        }

        if (normalizedSymptoms.contains("sore throat") || narrative.contains("sore throat")) {
            return "Your symptoms may benefit from a consultation with a primary care doctor, particularly if throat pain makes swallowing difficult or symptoms persist beyond several days.";
        }

        if (normalizedSymptoms.contains("body pain") || narrative.contains("body pain")
                || normalizedSymptoms.contains("back pain") || narrative.contains("back pain")
                || normalizedSymptoms.contains("fatigue") || narrative.contains("fatigue")) {
            return "Your symptoms may benefit from a consultation with a primary care doctor, particularly if body or back pain restricts normal mobility, radiates, or fails to improve with rest.";
        }

        if (normalizedSymptoms.contains("rash") || narrative.contains("rash")
                || normalizedSymptoms.contains("itching") || narrative.contains("itching")
                || normalizedSymptoms.contains("allergies") || narrative.contains("allergies")) {
            return "Your symptoms may benefit from a consultation with a primary care doctor, particularly if skin irritation or rash spreads, becomes painful, or does not respond to gentle supportive care.";
        }

        if (normalizedSymptoms.contains("dizziness") || narrative.contains("dizziness") || narrative.contains("vertigo")) {
            return "Your symptoms may benefit from a consultation with a primary care doctor, particularly if dizziness or lightheadedness occurs repeatedly, affects balance, or is accompanied by nausea.";
        }

        if (!normalizedSymptoms.isEmpty()) {
            return "Your reported symptoms (" + String.join(", ", normalizedSymptoms) + ") may benefit from a consultation with a primary care doctor if they persist, interfere with daily activities, or do not improve over the next few days.";
        }

        return "Your symptoms may benefit from a consultation with a primary care doctor if they persist, interfere with daily activities, or worsen over time.";
    }

    private boolean isNegated(String text, String sign) {
        if (text == null || sign == null) return false;
        int idx = text.indexOf(sign);
        if (idx <= 0) return false;
        String prefix = text.substring(Math.max(0, idx - 25), idx).trim().toLowerCase(Locale.ROOT);
        return prefix.endsWith("no") || prefix.endsWith("not") || prefix.endsWith("without")
                || prefix.endsWith("denies") || prefix.endsWith("don't have") || prefix.endsWith("dont have")
                || prefix.endsWith("no signs of") || prefix.endsWith("rules out") || prefix.endsWith("free of");
    }
}
