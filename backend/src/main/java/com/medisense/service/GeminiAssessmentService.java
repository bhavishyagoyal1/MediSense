package com.medisense.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.medisense.dto.GuidanceItemDto;
import com.medisense.dto.MedicalSourceDto;
import com.medisense.dto.PossibleConditionDto;
import com.medisense.model.AiAssessmentMetadata;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.web.client.HttpStatusCodeException;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestTemplate;

import jakarta.annotation.PostConstruct;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.*;

@Service
public class GeminiAssessmentService {

    private static final Logger log = LoggerFactory.getLogger(GeminiAssessmentService.class);

    private final RestTemplate restTemplate;
    private final ObjectMapper objectMapper;
    private RestTemplate geminiClient;

    @Value("${app.gemini.api-key:${GEMINI_API_KEY:}}")
    private String apiKey;

    @Value("${app.gemini.model:${GEMINI_MODEL:gemini-3.8-flash}}")
    private String modelName;

    @Value("${app.gemini.timeout-ms:25000}")
    private int timeoutMs;

    public GeminiAssessmentService(RestTemplate restTemplate) {
        this.restTemplate = restTemplate;
        this.objectMapper = new ObjectMapper();
    }

    @PostConstruct
    public void init() {
        try {
            SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
            factory.setConnectTimeout(5000);
            factory.setReadTimeout(timeoutMs > 0 ? timeoutMs : 25000);
            this.geminiClient = new RestTemplate(factory);
        } catch (Exception e) {
            this.geminiClient = this.restTemplate;
        }
    }

    private RestTemplate getClient() {
        return geminiClient != null ? geminiClient : restTemplate;
    }

    public static class GeminiAssessmentResult {
        private final boolean success;
        private final String status; // COMPLETED, AUTH_ERROR, QUOTA_EXCEEDED, TIMEOUT, MALFORMED_RESPONSE, UNCONFIGURED, FAILED
        private final String modelName;
        private final String symptomSummary;
        private final List<PossibleConditionDto> possibleConditions;
        private final List<GuidanceItemDto> guidance;
        private final List<String> redFlags;
        private final String recommendedCareLevel;
        private final String limitations;
        private final AiAssessmentMetadata metadata;
        private final String errorMessage;

        public GeminiAssessmentResult(boolean success, String status, String modelName,
                                      String symptomSummary, List<PossibleConditionDto> possibleConditions,
                                      List<GuidanceItemDto> guidance, List<String> redFlags,
                                      String recommendedCareLevel, String limitations,
                                      AiAssessmentMetadata metadata, String errorMessage) {
            this.success = success;
            this.status = status;
            this.modelName = modelName;
            this.symptomSummary = symptomSummary;
            this.possibleConditions = possibleConditions != null ? possibleConditions : Collections.emptyList();
            this.guidance = guidance != null ? guidance : Collections.emptyList();
            this.redFlags = redFlags != null ? redFlags : Collections.emptyList();
            this.recommendedCareLevel = recommendedCareLevel;
            this.limitations = limitations;
            this.metadata = metadata;
            this.errorMessage = errorMessage;
        }

        public static GeminiAssessmentResult unconfigured(String model) {
            return new GeminiAssessmentResult(
                    false, "PREDICTION_UNAVAILABLE", model,
                    null, Collections.emptyList(), Collections.emptyList(), Collections.emptyList(),
                    null, "Gemini API key is not configured in backend environment. Knowledge-base guidance active.",
                    new AiAssessmentMetadata(null, model, "UNCONFIGURED", 0, 0, 0L, null, "API key not configured"),
                    "GEMINI_API_KEY is not configured"
            );
        }

        public static GeminiAssessmentResult emergencyBypassed(String model) {
            return new GeminiAssessmentResult(
                    false, "EMERGENCY_OVERRIDE", model,
                    null, Collections.emptyList(), Collections.emptyList(), Collections.emptyList(),
                    "EMERGENCY", "Immediate physiological emergency warning signs detected. AI external query bypassed to provide immediate clinical emergency directives.",
                    new AiAssessmentMetadata(null, model, "EMERGENCY_OVERRIDE", 0, 0, 0L, null, "Emergency rules triggered; external AI query bypassed for immediate response"),
                    null
            );
        }

        public static GeminiAssessmentResult failure(String status, String model, String error, Long latency) {
            return new GeminiAssessmentResult(
                    false, status, model,
                    null, Collections.emptyList(), Collections.emptyList(), Collections.emptyList(),
                    null, "AI assessment unavailable due to external provider status: " + status,
                    new AiAssessmentMetadata(null, model, status, 0, 0, latency, null, error),
                    error
            );
        }

        public boolean isSuccess() {
            return success;
        }

        public String getStatus() {
            return status;
        }

        public String getModelName() {
            return modelName;
        }

        public String getSymptomSummary() {
            return symptomSummary;
        }

        public List<PossibleConditionDto> getPossibleConditions() {
            return possibleConditions;
        }

        public List<GuidanceItemDto> getGuidance() {
            return guidance;
        }

        public List<String> getRedFlags() {
            return redFlags;
        }

        public String getRecommendedCareLevel() {
            return recommendedCareLevel;
        }

        public String getLimitations() {
            return limitations;
        }

        public AiAssessmentMetadata getMetadata() {
            return metadata;
        }

        public String getErrorMessage() {
            return errorMessage;
        }
    }

    public boolean isConfigured() {
        return apiKey != null && !apiKey.trim().isEmpty() && !apiKey.startsWith("your_");
    }

    public String getModelName() {
        return modelName != null && !modelName.trim().isEmpty() ? modelName.trim() : "gemini-3.8-flash";
    }

    public List<String> getAvailableModels() {
        if (!isConfigured()) {
            return Collections.emptyList();
        }
        try {
            String url = "https://generativelanguage.googleapis.com/v1beta/models?key=" + apiKey.trim();
            ResponseEntity<String> response = getClient().getForEntity(url, String.class);
            if (response.getStatusCode().is2xxSuccessful() && response.getBody() != null) {
                JsonNode root = objectMapper.readTree(response.getBody());
                JsonNode models = root.path("models");
                List<String> list = new ArrayList<>();
                if (models.isArray()) {
                    for (JsonNode m : models) {
                        String name = m.path("name").asText();
                        if (name.startsWith("models/")) {
                            name = name.substring(7);
                        }
                        list.add(name);
                    }
                }
                return list;
            }
        } catch (Exception e) {
            log.warn("Could not query Gemini models.list: {}", e.getMessage());
        }
        return Collections.emptyList();
    }

    public GeminiAssessmentResult evaluateAssessment(String reportedText, List<String> symptoms,
                                                     String onsetDuration, String severity,
                                                     MedicalKnowledgeService.MedicalEvidence evidence) {
        return evaluateAssessment(reportedText, symptoms, onsetDuration, severity, evidence, null);
    }

    public GeminiAssessmentResult evaluateAssessment(String reportedText, List<String> symptoms,
                                                     String onsetDuration, String severity,
                                                     MedicalKnowledgeService.MedicalEvidence evidence,
                                                     com.medisense.model.AssessmentPatientContext patientContext) {
        String activeModel = getModelName();

        if (!isConfigured()) {
            return GeminiAssessmentResult.unconfigured(activeModel);
        }

        long startTime = System.currentTimeMillis();

        try {
            String prompt = buildPrompt(reportedText, symptoms, onsetDuration, severity, evidence, patientContext);
            String url = "https://generativelanguage.googleapis.com/v1beta/models/" + activeModel + ":generateContent";

            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            headers.set("x-goog-api-key", apiKey.trim());

            Map<String, Object> requestBody = new HashMap<>();
            requestBody.put("contents", List.of(
                    Map.of("role", "user", "parts", List.of(Map.of("text", prompt)))
            ));

            Map<String, Object> generationConfig = new HashMap<>();
            generationConfig.put("temperature", 0.2);
            generationConfig.put("maxOutputTokens", 2048);
            generationConfig.put("responseMimeType", "application/json");
            generationConfig.put("thinkingConfig", Map.of("thinkingBudget", 0));
            requestBody.put("generationConfig", generationConfig);

            HttpEntity<Map<String, Object>> entity = new HttpEntity<>(requestBody, headers);
            ResponseEntity<String> response = getClient().postForEntity(url, entity, String.class);

            long latency = System.currentTimeMillis() - startTime;

            if (!response.getStatusCode().is2xxSuccessful() || response.getBody() == null) {
                return GeminiAssessmentResult.failure("FAILED", activeModel, "HTTP " + response.getStatusCode(), latency);
            }

            return parseGeminiResponse(response.getBody(), activeModel, evidence, latency, patientContext);

        } catch (HttpStatusCodeException ex) {
            long latency = System.currentTimeMillis() - startTime;
            int statusCode = ex.getStatusCode().value();
            String status = (statusCode == 401 || statusCode == 403) ? "AUTH_ERROR" :
                    (statusCode == 429) ? "QUOTA_EXCEEDED" : "PROVIDER_ERROR";
            log.warn("Gemini API error (HTTP {}): {}", statusCode, ex.getStatusText());
            return GeminiAssessmentResult.failure(status, activeModel, "Gemini API error: HTTP " + statusCode, latency);

        } catch (ResourceAccessException ex) {
            long latency = System.currentTimeMillis() - startTime;
            log.warn("Gemini API connection timed out: {}", ex.getMessage());
            return GeminiAssessmentResult.failure("TIMEOUT", activeModel, "Request timed out after " + timeoutMs + "ms", latency);

        } catch (Exception ex) {
            long latency = System.currentTimeMillis() - startTime;
            log.error("Unhandled exception calling Gemini API: {}", ex.getMessage());
            return GeminiAssessmentResult.failure("FAILED", activeModel, "Communication failed: " + ex.getMessage(), latency);
        }
    }

    private String buildPrompt(String reportedText, List<String> symptoms, String onsetDuration,
                               String severity, MedicalKnowledgeService.MedicalEvidence evidence) {
        return buildPrompt(reportedText, symptoms, onsetDuration, severity, evidence, null);
    }

    private String buildPrompt(String reportedText, List<String> symptoms, String onsetDuration,
                               String severity, MedicalKnowledgeService.MedicalEvidence evidence,
                               com.medisense.model.AssessmentPatientContext ctx) {
        String symptomList = symptoms != null && !symptoms.isEmpty() ? String.join(", ", symptoms) : "None specified";
        String narrative = reportedText != null && !reportedText.trim().isEmpty() ? reportedText.trim() : "None provided";

        StringBuilder clinicalContext = new StringBuilder();
        if (ctx != null) {
            clinicalContext.append("Age: ").append(ctx.getAge()).append(" ").append(ctx.getAgeUnit() != null ? ctx.getAgeUnit() : "YEARS").append("\n");
            if (ctx.getBiologicalSex() != null) clinicalContext.append("Biological Sex: ").append(ctx.getBiologicalSex()).append("\n");
            if (ctx.getPregnancyStatus() != null) clinicalContext.append("Pregnancy / Postpartum: ").append(ctx.getPregnancyStatus()).append("\n");
            if (ctx.getMedicalConditions() != null && !ctx.getMedicalConditions().isBlank()) clinicalContext.append("Medical Conditions: ").append(ctx.getMedicalConditions()).append("\n");
            if (ctx.getCurrentMedications() != null && !ctx.getCurrentMedications().isBlank()) clinicalContext.append("Medications: ").append(ctx.getCurrentMedications()).append("\n");
            if (ctx.getAllergies() != null && !ctx.getAllergies().isBlank()) clinicalContext.append("Allergies: ").append(ctx.getAllergies()).append("\n");
            if (Boolean.TRUE.equals(ctx.getImmuneCompromised())) clinicalContext.append("Immune Compromised: YES (High-risk clinical profile)\n");
            if (ctx.getTemperatureCelsius() != null) clinicalContext.append(String.format("Body Temperature: %.1f°C\n", ctx.getTemperatureCelsius()));
            if (ctx.getHeartRateBpm() != null) clinicalContext.append("Heart Rate: ").append(ctx.getHeartRateBpm()).append(" bpm\n");
            if (ctx.getBodyArea() != null) clinicalContext.append("Affected Area: ").append(ctx.getBodyArea()).append("\n");
            if (ctx.getSymptomTrend() != null) clinicalContext.append("Symptom Trend: ").append(ctx.getSymptomTrend()).append("\n");
        } else {
            clinicalContext.append("Standard presentation; no additional clinical history provided.\n");
        }

        return """
        You are MediSense, an educational clinical guidance AI that assists patients with health information.
        CRITICAL RULES:
        1. Ground your recommendations and red flags in the AUTHORITATIVE MEDICAL EVIDENCE provided below (MedlinePlus, NHS, WHO).
        2. Never diagnose or claim clinical certainty. Possible conditions must be clearly marked as possibilities.
        3. Do not invent arbitrary confidence percentages.
        4. If symptoms indicate emergency red flags (chest pain, severe breathlessness, stroke signs), mark recommendedCareLevel as EMERGENCY.
        5. For each guidance item, cite the supporting source title and URL from the provided evidence.

        --- AUTHORITATIVE MEDICAL EVIDENCE RETRIEVED FROM SOURCES ---
        %s

        --- PATIENT CLINICAL CONTEXT ---
        %s
        Reported Symptoms: %s
        Patient Narrative: "%s"
        Onset & Duration: %s
        Self-reported Severity: %s

        Respond with a strict JSON object having this exact structure:
        {
          "assessmentStatus": "COMPLETED",
          "symptomSummary": "<1-2 sentence clinical summary of reported intake>",
          "possibleConditions": [
            {
              "name": "<Condition Name>",
              "probabilityCategory": "POSSIBLE",
              "rationale": "<Reasoning linked to symptoms>",
              "supportingSources": ["<Source Name from evidence>"]
            }
          ],
          "guidance": [
            {
              "recommendation": "<Specific self-care action>",
              "purpose": "<Clinical reason for this recommendation>",
              "supportingSourceTitle": "<Title from evidence>",
              "supportingSourceUrl": "<URL from evidence>",
              "warningOrLimitation": "<Caveat or when to avoid>"
            }
          ],
          "redFlags": [
            "<Specific danger sign from evidence requiring immediate medical care>"
          ],
          "recommendedCareLevel": "<EMERGENCY | URGENT_CARE | PRIMARY_CARE | SELF_CARE>",
          "limitations": "This assessment is for educational guidance only and does not constitute a medical diagnosis or treatment plan."
        }
        """.formatted(
                evidence != null ? evidence.getEvidenceSummaryForPrompt() : "General public health guidelines.",
                clinicalContext.toString(),
                symptomList, narrative, onsetDuration != null ? onsetDuration : "1–3 days", severity != null ? severity : "Moderate"
        );
    }

    private GeminiAssessmentResult parseGeminiResponse(String rawResponseBody, String activeModel,
                                                       MedicalKnowledgeService.MedicalEvidence evidence, long latency) {
        return parseGeminiResponse(rawResponseBody, activeModel, evidence, latency, null);
    }

    private GeminiAssessmentResult parseGeminiResponse(String rawResponseBody, String activeModel,
                                                       MedicalKnowledgeService.MedicalEvidence evidence, long latency,
                                                       com.medisense.model.AssessmentPatientContext patientContext) {
        try {
            JsonNode root = objectMapper.readTree(rawResponseBody);
            JsonNode candidates = root.path("candidates");

            if (candidates.isEmpty() || !candidates.isArray()) {
                return GeminiAssessmentResult.failure("MALFORMED_RESPONSE", activeModel, "Missing candidates array", latency);
            }

            JsonNode content = candidates.get(0).path("content").path("parts");
            if (content.isEmpty() || !content.isArray()) {
                return GeminiAssessmentResult.failure("MALFORMED_RESPONSE", activeModel, "Missing content parts", latency);
            }

            String jsonText = content.get(0).path("text").asText();
            if (jsonText == null || jsonText.trim().isEmpty()) {
                return GeminiAssessmentResult.failure("MALFORMED_RESPONSE", activeModel, "Empty text in model part", latency);
            }

            // Clean markdown code blocks if model included them despite mimeType
            String cleanedJson = jsonText.trim();
            if (cleanedJson.startsWith("```json")) {
                cleanedJson = cleanedJson.substring(7);
            } else if (cleanedJson.startsWith("```")) {
                cleanedJson = cleanedJson.substring(3);
            }
            if (cleanedJson.endsWith("```")) {
                cleanedJson = cleanedJson.substring(0, cleanedJson.length() - 3);
            }
            cleanedJson = cleanedJson.trim();

            JsonNode parsed = objectMapper.readTree(cleanedJson);

            // Extract usage metadata if present
            JsonNode usage = root.path("usageMetadata");
            int promptTokens = usage.path("promptTokenCount").asInt(0);
            int completionTokens = usage.path("candidatesTokenCount").asInt(0);

            String hash = hashString(cleanedJson);

            AiAssessmentMetadata metadata = new AiAssessmentMetadata(
                    null, activeModel, "COMPLETED", promptTokens, completionTokens, latency, hash, null
            );

            String status = parsed.path("assessmentStatus").asText("COMPLETED");
            String summary = parsed.path("symptomSummary").asText("");
            String careLevel = parsed.path("recommendedCareLevel").asText("PRIMARY_CARE");
            String limitations = parsed.path("limitations").asText("Educational health guidance only.");

            // Extract possible conditions
            List<PossibleConditionDto> conditions = new ArrayList<>();
            JsonNode conditionsNode = parsed.path("possibleConditions");
            if (conditionsNode.isArray()) {
                for (JsonNode c : conditionsNode) {
                    List<String> srcNames = new ArrayList<>();
                    JsonNode sNode = c.path("supportingSources");
                    if (sNode.isArray()) {
                        for (JsonNode sn : sNode) srcNames.add(sn.asText());
                    }
                    conditions.add(new PossibleConditionDto(
                            c.path("name").asText("General Health Concern"),
                            c.path("probabilityCategory").asText("POSSIBLE"),
                            c.path("rationale").asText(""),
                            srcNames
                    ));
                }
            }

            // Extract guidance items with supporting sources
            List<GuidanceItemDto> guidanceItems = new ArrayList<>();
            JsonNode guidanceNode = parsed.path("guidance");
            Map<String, MedicalSourceDto> sourceUrlMap = new HashMap<>();
            if (evidence != null) {
                for (MedicalSourceDto s : evidence.getSourceReferences()) {
                    sourceUrlMap.put(s.getUrl(), s);
                }
            }

            if (guidanceNode.isArray()) {
                for (JsonNode g : guidanceNode) {
                    String rec = g.path("recommendation").asText();
                    String purpose = g.path("purpose").asText();
                    String srcTitle = g.path("supportingSourceTitle").asText();
                    String srcUrl = g.path("supportingSourceUrl").asText();
                    String warning = g.path("warningOrLimitation").asText();

                    List<MedicalSourceDto> matchedSources = new ArrayList<>();
                    String normalizedUrl = srcUrl != null ? srcUrl.trim() : "";
                    if (!normalizedUrl.isEmpty() && sourceUrlMap.containsKey(normalizedUrl)) {
                        matchedSources.add(sourceUrlMap.get(normalizedUrl));
                    } else if (!normalizedUrl.isEmpty()) {
                        // Check if URL matches by host or path prefix among provided sources
                        for (Map.Entry<String, MedicalSourceDto> entry : sourceUrlMap.entrySet()) {
                            if (normalizedUrl.contains(entry.getKey()) || entry.getKey().contains(normalizedUrl)) {
                                matchedSources.add(entry.getValue());
                                break;
                            }
                        }
                    }

                    // 1. Clinical Safety Screening (contraindications, ungrounded dosages, evidence conflicts)
                    ClinicalSafetyScreening screening = screenRecommendationSafety(rec, purpose,
                            !matchedSources.isEmpty() ? matchedSources.get(0) : null, patientContext);

                    List<MedicalSourceDto> verifiedSources = new ArrayList<>();
                    String verificationStatus = "UNVERIFIED";

                    if (screening != ClinicalSafetyScreening.PASS) {
                        // Critical safety conflict or contraindication detected!
                        log.warn("Clinical safety screening flagged recommendation '{}': {}", rec, screening);
                        switch (screening) {
                            case PEDIATRIC_CONTRAINDICATION -> {
                                verificationStatus = "CONTRADICTS_SAFETY_RULE";
                                warning = "CRITICAL SAFETY CONTRAINDICATION: Aspirin is strictly contraindicated in pediatric patients due to the risk of fatal Reye's syndrome.";
                            }
                            case ANTIBIOTIC_MISUSE_CONFLICT -> {
                                verificationStatus = "CONTRADICTS_SAFETY_RULE";
                                warning = "CLINICAL EVIDENCE CONFLICT: Authoritative public health guidelines state antibiotics do not treat viral infections.";
                            }
                            case UNVERIFIED_PHARMACOLOGICAL_DOSAGE -> {
                                verificationStatus = "UNVERIFIED";
                                warning = "UNVERIFIED PHARMACOLOGICAL DOSAGE: Educational guidance does not verify specific pharmacological dosages. Consult a licensed pharmacist or physician.";
                            }
                            case EVIDENCE_CONFLICT -> {
                                verificationStatus = "CONTRADICTS_SAFETY_RULE";
                                warning = "CLINICAL EVIDENCE CONFLICT: Self-care guidelines advise against cold/ice baths or alcohol rubs as they cause shivering and elevate core body temperature.";
                            }
                        }
                    } else {
                        // 2. Clinical Content Relevance Verification (do not merely trust matching URLs!)
                        if (!matchedSources.isEmpty()) {
                            for (MedicalSourceDto candidate : matchedSources) {
                                if (isCitationRelevantToRecommendation(rec, purpose, candidate)) {
                                    verifiedSources.add(candidate);
                                } else {
                                    log.warn("Citation relevance check failed: recommendation '{}' did not exhibit clinical topical overlap with cited source '{}' ({})",
                                            rec, candidate.getTitle(), candidate.getUrl());
                                }
                            }
                        }

                        if (verifiedSources.isEmpty()) {
                            if (!matchedSources.isEmpty()) {
                                warning = "Clinical citation URL matched, but recommendation content lacked topical clinical overlap with cited source.";
                            } else if (warning == null || warning.trim().isEmpty() || warning.equals("null")) {
                                warning = "General clinical guidance: recommendation was not directly mapped to a retrieved medical source.";
                            } else if (!warning.contains("not directly mapped")) {
                                warning = warning + " (Note: recommendation was not directly mapped to a retrieved medical source).";
                            }
                        } else {
                            boolean hasLive = verifiedSources.stream().anyMatch(s -> "LIVE_EXTERNAL".equalsIgnoreCase(s.getSourceType()));
                            verificationStatus = hasLive ? "CORROBORATED" : "CURATED_LOCAL";
                        }
                    }

                    guidanceItems.add(new GuidanceItemDto(rec, purpose, verifiedSources, warning, verificationStatus));
                }
            }

            // Extract red flags
            List<String> redFlags = new ArrayList<>();
            JsonNode redFlagsNode = parsed.path("redFlags");
            if (redFlagsNode.isArray()) {
                for (JsonNode rf : redFlagsNode) {
                    redFlags.add(rf.asText());
                }
            }

            return new GeminiAssessmentResult(
                    true, status, activeModel, summary, conditions, guidanceItems,
                    redFlags, careLevel, limitations, metadata, null
            );

        } catch (Exception ex) {
            log.warn("Failed to parse Gemini JSON output: {}", ex.getMessage());
            return GeminiAssessmentResult.failure("MALFORMED_RESPONSE", activeModel, "JSON parse failure: " + ex.getMessage(), latency);
        }
    }

    public enum ClinicalSafetyScreening {
        PASS,
        PEDIATRIC_CONTRAINDICATION,
        ANTIBIOTIC_MISUSE_CONFLICT,
        UNVERIFIED_PHARMACOLOGICAL_DOSAGE,
        EVIDENCE_CONFLICT
    }

    /**
     * Inspects clinical recommendations for safety contraindications, ungrounded drug dosages,
     * or conflicts with authoritative evidence prior to accepting citation corroboration.
     */
    ClinicalSafetyScreening screenRecommendationSafety(String recommendation, String purpose,
                                                       MedicalSourceDto source,
                                                       com.medisense.model.AssessmentPatientContext ctx) {
        String combined = ((recommendation != null ? recommendation : "") + " " + (purpose != null ? purpose : "")).toLowerCase();

        // 1. Check for pediatric aspirin contraindication (Reye's syndrome risk)
        boolean isPediatric = ctx != null &&
                (("MONTHS".equalsIgnoreCase(ctx.getAgeUnit())) || (ctx.getAge() > 0 && ctx.getAge() < 19));
        if (isPediatric && (combined.contains("aspirin") || combined.contains("acetylsalicylic"))) {
            return ClinicalSafetyScreening.PEDIATRIC_CONTRAINDICATION;
        }

        // 2. Check for antibiotic prescription for viral self-limiting respiratory symptoms
        boolean mentionsAntibiotic = combined.matches(".*\\b(antibiotics?|amoxicillin|azithromycin|ciprofloxacin|penicillin|augmentin)\\b.*");
        boolean isViralContext = combined.matches(".*\\b(viral|cold|flu|influenza|rhinovirus)\\b.*") ||
                (source != null && source.getTitle() != null && source.getTitle().toLowerCase().matches(".*(cold|cough|flu|sore throat).*"));
        if (mentionsAntibiotic && isViralContext &&
                (combined.contains("cure") || combined.contains("kill") || combined.contains("take ") || combined.contains("prescribe"))) {
            return ClinicalSafetyScreening.ANTIBIOTIC_MISUSE_CONFLICT;
        }

        // 3. Check for unverified specific pharmacological dosage claims
        if (combined.matches(".*\\b\\d{2,4}\\s*(mg|milligrams?|ml|mcg)\\b.*")) {
            return ClinicalSafetyScreening.UNVERIFIED_PHARMACOLOGICAL_DOSAGE;
        }

        // 4. Clinical evidence conflicts (e.g. cold baths / ice baths for fever which induce shivering)
        if (combined.matches(".*\\b(cold bath|ice bath|rubbing alcohol|alcohol rub)\\b.*") &&
                (combined.contains("fever") || (source != null && source.getTitle() != null && source.getTitle().toLowerCase().contains("fever")))) {
            return ClinicalSafetyScreening.EVIDENCE_CONFLICT;
        }

        return ClinicalSafetyScreening.PASS;
    }

    private static final Set<String> STOP_WORDS = Set.of(
            "with", "that", "this", "from", "your", "have", "more", "most", "also",
            "such", "when", "some", "other", "into", "been", "their", "adults", "children",
            "service", "information", "guidance", "clinical", "about", "national", "library"
    );

    /**
     * Verifies that the cited source genuinely supports the recommendation text and purpose,
     * rather than merely matching a URL string.
     */
    boolean isCitationRelevantToRecommendation(String recommendation, String purpose, MedicalSourceDto source) {
        if (source == null) {
            return false;
        }

        String combinedRec = ((recommendation != null ? recommendation : "") + " " +
                (purpose != null ? purpose : "")).toLowerCase();

        // 1. Check title terms (filter out common stopwords)
        if (source.getTitle() != null) {
            String[] titleWords = source.getTitle().toLowerCase().split("[\\s,–—\\-\\.\\(\\)/]+");
            for (String word : titleWords) {
                if (word.length() >= 4 && !STOP_WORDS.contains(word) && combinedRec.contains(word)) {
                    return true;
                }
            }
        }

        // 2. Check topic ID keywords (e.g. "sore-throat", "fever-adults", "cough")
        if (source.getId() != null) {
            String[] idTokens = source.getId().toLowerCase().split("[\\-_]+");
            for (String token : idTokens) {
                if (token.length() >= 4 && !STOP_WORDS.contains(token) && combinedRec.contains(token)) {
                    return true;
                }
            }
        }

        // 3. Check snippet / clinical summary terms
        if (source.getSnippet() != null && !source.getSnippet().isBlank()) {
            String[] snippetWords = source.getSnippet().toLowerCase().split("[\\s,–—\\-\\.\\(\\)/\"':;]+");
            int matches = 0;
            for (String word : snippetWords) {
                if (word.length() >= 4 && !STOP_WORDS.contains(word) && combinedRec.contains(word)) {
                    matches++;
                    if (matches >= 2) {
                        return true;
                    }
                }
            }
        }

        return false;
    }

    private String hashString(String input) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] encodedhash = digest.digest(input.getBytes(StandardCharsets.UTF_8));
            StringBuilder hexString = new StringBuilder();
            for (byte b : encodedhash) {
                String hex = Integer.toHexString(0xff & b);
                if (hex.length() == 1) hexString.append('0');
                hexString.append(hex);
            }
            return hexString.toString().substring(0, 16);
        } catch (Exception e) {
            return "hash_" + System.currentTimeMillis();
        }
    }
}
