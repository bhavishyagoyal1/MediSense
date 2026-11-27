package com.medisense.integration;

import com.medisense.dto.HospitalDetailsDto;
import com.medisense.dto.HospitalDto;

import java.util.List;

public interface HospitalProviderService {
    List<HospitalDto> findNearbyHospitals(Double latitude, Double longitude, Integer radiusMeters, String query);

    HospitalDetailsDto getHospitalDetails(String placeId);

    boolean isConfigured();

    String getProviderName();
}
