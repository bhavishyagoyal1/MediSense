package com.medisense.controller;

import com.medisense.dto.ApiResponse;
import com.medisense.dto.HospitalDetailsDto;
import com.medisense.dto.HospitalDto;
import com.medisense.integration.HospitalProviderService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/hospitals")
public class HospitalController {

    private final HospitalProviderService hospitalProviderService;

    public HospitalController(HospitalProviderService hospitalProviderService) {
        this.hospitalProviderService = hospitalProviderService;
    }

    @GetMapping("/nearby")
    public ResponseEntity<ApiResponse<List<HospitalDto>>> getNearbyHospitals(
            @RequestParam(required = false) Double latitude,
            @RequestParam(name = "lat", required = false) Double lat,
            @RequestParam(required = false) Double longitude,
            @RequestParam(name = "lng", required = false) Double lng,
            @RequestParam(required = false) Integer radius,
            @RequestParam(name = "radiusMeters", required = false) Integer radiusMeters,
            @RequestParam(required = false) String query) {

        Double resolvedLat = latitude != null ? latitude : lat;
        Double resolvedLng = longitude != null ? longitude : lng;
        Integer resolvedRadius = radius != null ? radius : radiusMeters;

        List<HospitalDto> hospitals = hospitalProviderService.findNearbyHospitals(
                resolvedLat, resolvedLng, resolvedRadius, query
        );
        return ResponseEntity.ok(ApiResponse.success(hospitals));
    }

    @GetMapping("/{placeId}")
    public ResponseEntity<ApiResponse<HospitalDetailsDto>> getHospitalDetails(@PathVariable String placeId) {
        HospitalDetailsDto details = hospitalProviderService.getHospitalDetails(placeId);
        return ResponseEntity.ok(ApiResponse.success(details));
    }

    @GetMapping("/health")
    public ResponseEntity<ApiResponse<Map<String, Object>>> getHospitalServiceHealth() {
        Map<String, Object> status = new HashMap<>();
        status.put("provider", hospitalProviderService.getProviderName());
        status.put("configured", hospitalProviderService.isConfigured());
        status.put("status", hospitalProviderService.isConfigured() ? "ACTIVE" : "UNCONFIGURED");
        return ResponseEntity.ok(ApiResponse.success(status));
    }
}
