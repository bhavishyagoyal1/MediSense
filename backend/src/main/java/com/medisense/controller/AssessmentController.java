package com.medisense.controller;

import com.medisense.dto.ApiResponse;
import com.medisense.dto.AssessmentRequestDto;
import com.medisense.dto.AssessmentResponseDto;
import com.medisense.service.AssessmentService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/assessments")
public class AssessmentController {

    private final AssessmentService assessmentService;

    public AssessmentController(AssessmentService assessmentService) {
        this.assessmentService = assessmentService;
    }

    @PostMapping
    public ResponseEntity<ApiResponse<AssessmentResponseDto>> createAssessment(
            @Valid @RequestBody AssessmentRequestDto request,
            HttpServletRequest servletRequest) {

        String clientIp = servletRequest.getRemoteAddr();
        AssessmentResponseDto response = assessmentService.createAssessment(request, clientIp);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.success(response));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<AssessmentResponseDto>> getAssessmentById(@PathVariable Long id) {
        AssessmentResponseDto response = assessmentService.getAssessmentById(id);
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    @GetMapping("/reference/{referenceId}")
    public ResponseEntity<ApiResponse<AssessmentResponseDto>> getAssessmentByReferenceId(@PathVariable String referenceId) {
        AssessmentResponseDto response = assessmentService.getAssessmentByReferenceId(referenceId);
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    @GetMapping
    public ResponseEntity<ApiResponse<List<AssessmentResponseDto>>> getAssessments(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        List<AssessmentResponseDto> response = assessmentService.getAssessments(page, size);
        return ResponseEntity.ok(ApiResponse.success(response));
    }
}
