package com.medisense.controller;

import com.medisense.dto.ApiResponse;
import com.medisense.dto.HealthResponseDto;
import com.medisense.integration.HospitalProviderService;
import com.medisense.repository.MedicalKnowledgeRepository;
import com.medisense.service.GeminiAssessmentService;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/health")
public class HealthController {

    private final JdbcTemplate jdbcTemplate;
    private final HospitalProviderService hospitalProviderService;
    private final GeminiAssessmentService geminiAssessmentService;
    private final MedicalKnowledgeRepository medicalKnowledgeRepository;

    public HealthController(JdbcTemplate jdbcTemplate,
                            HospitalProviderService hospitalProviderService,
                            GeminiAssessmentService geminiAssessmentService,
                            MedicalKnowledgeRepository medicalKnowledgeRepository) {
        this.jdbcTemplate = jdbcTemplate;
        this.hospitalProviderService = hospitalProviderService;
        this.geminiAssessmentService = geminiAssessmentService;
        this.medicalKnowledgeRepository = medicalKnowledgeRepository;
    }

    @GetMapping
    public ResponseEntity<ApiResponse<HealthResponseDto>> checkHealth() {
        String dbStatus = "HEALTHY";
        try {
            Integer result = jdbcTemplate.queryForObject("SELECT 1", Integer.class);
            if (result == null || result != 1) {
                dbStatus = "DEGRADED";
            }
        } catch (Exception e) {
            dbStatus = "UNREACHABLE";
        }

        String placesStatus = hospitalProviderService.isConfigured() ? "CONFIGURED" : "NOT_CONFIGURED";
        String modelStatus = geminiAssessmentService.isConfigured()
                ? "CONFIGURED (" + geminiAssessmentService.getModelName() + ")"
                : "NOT_CONFIGURED";

        String kbStatus = "ACTIVE (MedlinePlus, NHS, WHO)";
        try {
            int count = medicalKnowledgeRepository.getAllTopics().size();
            kbStatus = "ACTIVE (" + count + " Curated Topics)";
        } catch (Exception e) {
            kbStatus = "UNAVAILABLE";
        }

        String overallStatus = "UP";
        if ("UNREACHABLE".equals(dbStatus)) {
            overallStatus = "DOWN";
        }

        HealthResponseDto health = new HealthResponseDto(overallStatus, dbStatus, placesStatus, modelStatus, kbStatus);
        return ResponseEntity.ok(ApiResponse.success(health));
    }
}
