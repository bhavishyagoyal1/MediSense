package com.medisense.integration;

import com.medisense.dto.AssessmentRequestDto;
import com.medisense.model.PredictionStatus;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;

import java.util.Map;

@Component
public class MlPredictionClient {

    private static final Logger log = LoggerFactory.getLogger(MlPredictionClient.class);

    private final RestTemplate restTemplate;

    @Value("${app.assessment.service-url:}")
    private String serviceUrl;

    public MlPredictionClient(RestTemplate restTemplate) {
        this.restTemplate = restTemplate;
    }

    public static class PredictionResult {
        private final PredictionStatus status;
        private final String possibleCondition;
        private final Double confidence;
        private final String modelVersion;
        private final String message;

        public PredictionResult(PredictionStatus status, String possibleCondition, Double confidence, String modelVersion, String message) {
            this.status = status;
            this.possibleCondition = possibleCondition;
            this.confidence = confidence;
            this.modelVersion = modelVersion;
            this.message = message;
        }

        public static PredictionResult unavailable(String reason) {
            return new PredictionResult(PredictionStatus.PREDICTION_UNAVAILABLE, null, null, null, reason);
        }

        public PredictionStatus getStatus() {
            return status;
        }

        public String getPossibleCondition() {
            return possibleCondition;
        }

        public Double getConfidence() {
            return confidence;
        }

        public String getModelVersion() {
            return modelVersion;
        }

        public String getMessage() {
            return message;
        }
    }

    public PredictionResult predict(AssessmentRequestDto request) {
        if (serviceUrl == null || serviceUrl.trim().isEmpty()) {
            return PredictionResult.unavailable(
                    "Predictive machine learning service is not configured. Urgency triage and safety guidance active."
            );
        }

        try {
            String url = serviceUrl.trim() + "/predict";
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            HttpEntity<AssessmentRequestDto> entity = new HttpEntity<>(request, headers);

            ResponseEntity<Map> response = restTemplate.postForEntity(url, entity, Map.class);
            if (response.getStatusCode().is2xxSuccessful() && response.getBody() != null) {
                Map body = response.getBody();
                String condition = (String) body.get("possibleCondition");
                Double conf = null;
                if (body.get("confidence") instanceof Number) {
                    conf = ((Number) body.get("confidence")).doubleValue();
                }
                String version = (String) body.getOrDefault("modelVersion", "v1.0");
                return new PredictionResult(PredictionStatus.PREDICTED, condition, conf, version, "Model prediction completed.");
            }
        } catch (Exception ex) {
            log.warn("Failed to communicate with ML assessment service at {}: {}", serviceUrl, ex.getMessage());
        }

        return PredictionResult.unavailable(
                "Assessment service was unreachable or did not return a valid condition. Relying on safety triage."
        );
    }

    public boolean isConfigured() {
        return serviceUrl != null && !serviceUrl.trim().isEmpty();
    }
}
