package com.medisense.integration;

import com.medisense.dto.HospitalDetailsDto;
import com.medisense.dto.HospitalDto;
import com.medisense.exception.InvalidRequestException;
import com.medisense.exception.ServiceUnavailableException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.ResponseEntity;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestTemplate;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class HospitalProviderServiceTest {

    @Mock
    private RestTemplate restTemplate;

    private GooglePlacesHospitalService placesService;

    @BeforeEach
    void setUp() {
        placesService = new GooglePlacesHospitalService(restTemplate);
    }

    @Test
    @DisplayName("Should throw ServiceUnavailableException when Google API key is missing or blank")
    void shouldThrowWhenApiKeyMissing() {
        ReflectionTestUtils.setField(placesService, "apiKey", "");

        ServiceUnavailableException ex = assertThrows(ServiceUnavailableException.class, () ->
                placesService.findNearbyHospitals(27.4924, 77.6737, 5000, null)
        );

        assertEquals("PLACES_API_KEY_NOT_CONFIGURED", ex.getErrorCode());
    }

    @Test
    @DisplayName("Should validate coordinates and throw InvalidRequestException for invalid lat/lng")
    void shouldValidateCoordinates() {
        ReflectionTestUtils.setField(placesService, "apiKey", "AIzaSyFakeValidKeyForTesting12345");

        assertThrows(InvalidRequestException.class, () ->
                placesService.findNearbyHospitals(150.0, 77.6737, 5000, null)
        );

        assertThrows(InvalidRequestException.class, () ->
                placesService.findNearbyHospitals(27.4924, -200.0, 5000, null)
        );
    }

    @Test
    @DisplayName("Should calculate Haversine distance accurately")
    void shouldCalculateDistanceAccurately() {
        // Distance between Mathura (27.4924, 77.6737) and Agra (27.1767, 78.0081) is approx 48-50 km
        double dist = GooglePlacesHospitalService.calculateHaversineDistanceKm(27.4924, 77.6737, 27.1767, 78.0081);
        assertTrue(dist > 45 && dist < 55, "Distance between Mathura and Agra should be ~50km, got: " + dist);
    }

    @Test
    @DisplayName("Should parse Google Places JSON response into structured HospitalDto list")
    void shouldParseGooglePlacesResponse() {
        ReflectionTestUtils.setField(placesService, "apiKey", "AIzaSyFakeValidKeyForTesting12345");

        String fakeGoogleJson = """
                {
                  "status": "OK",
                  "results": [
                    {
                      "place_id": "ChIJ_test_123",
                      "name": "District City Hospital",
                      "vicinity": "Station Road, Mathura",
                      "geometry": {
                        "location": {
                          "lat": 27.4950,
                          "lng": 77.6750
                        }
                      },
                      "rating": 4.5,
                      "user_ratings_total": 210,
                      "opening_hours": {
                        "open_now": true
                      },
                      "types": ["hospital", "health", "point_of_interest"]
                    }
                  ]
                }
                """;

        when(restTemplate.getForEntity(anyString(), eq(String.class)))
                .thenReturn(ResponseEntity.ok(fakeGoogleJson));

        List<HospitalDto> list = placesService.findNearbyHospitals(27.4924, 77.6737, 10000, null);

        assertNotNull(list);
        assertEquals(1, list.size());
        HospitalDto h = list.get(0);
        assertEquals("ChIJ_test_123", h.getPlaceId());
        assertEquals("District City Hospital", h.getName());
        assertEquals("Station Road, Mathura", h.getAddress());
        assertEquals(4.5, h.getRating());
        assertEquals(210, h.getUserRatingsTotal());
        assertTrue(h.getOpenNow());
        assertEquals("Open now", h.getStatusText());
        assertEquals("General Hospital", h.getBadge());
        assertNotNull(h.getDistanceMeters());
        assertNotNull(h.getDirectionsUrl());
    }

    @Test
    @DisplayName("Should handle provider timeouts and throw ServiceUnavailableException")
    void shouldHandleProviderTimeout() {
        ReflectionTestUtils.setField(placesService, "apiKey", "AIzaSyFakeValidKeyForTesting12345");

        when(restTemplate.getForEntity(anyString(), eq(String.class)))
                .thenThrow(new ResourceAccessException("Read timed out after 5000ms"));

        ServiceUnavailableException ex = assertThrows(ServiceUnavailableException.class, () ->
                placesService.findNearbyHospitals(27.4924, 77.6737, 10000, null)
        );

        assertEquals("PLACES_COMMUNICATION_FAILED", ex.getErrorCode());
        assertTrue(ex.getMessage().contains("Read timed out"));
    }

    @Test
    @DisplayName("Should handle OVER_QUERY_LIMIT or REQUEST_DENIED from Google Places")
    void shouldHandleGoogleQuotaOrDeniedError() {
        ReflectionTestUtils.setField(placesService, "apiKey", "AIzaSyFakeValidKeyForTesting12345");

        String errorJson = """
                {
                  "status": "REQUEST_DENIED",
                  "error_message": "The provided API key is invalid."
                }
                """;

        when(restTemplate.getForEntity(anyString(), eq(String.class)))
                .thenReturn(ResponseEntity.ok(errorJson));

        ServiceUnavailableException ex = assertThrows(ServiceUnavailableException.class, () ->
                placesService.findNearbyHospitals(27.4924, 77.6737, 10000, null)
        );

        assertEquals("PLACES_PROVIDER_ERROR", ex.getErrorCode());
        assertTrue(ex.getMessage().contains("REQUEST_DENIED"));
    }

    @Test
    @DisplayName("Should parse Place Details successfully")
    void shouldParsePlaceDetails() {
        ReflectionTestUtils.setField(placesService, "apiKey", "AIzaSyFakeValidKeyForTesting12345");

        String detailsJson = """
                {
                  "status": "OK",
                  "result": {
                    "place_id": "ChIJ_test_456",
                    "name": "St. Jude Memorial Hospital",
                    "formatted_address": "123 Medical Center Dr, Boston, MA",
                    "international_phone_number": "+1 617-555-0100",
                    "website": "https://www.stjudememorial.org",
                    "url": "https://maps.google.com/?cid=123456",
                    "rating": 4.8,
                    "user_ratings_total": 450,
                    "geometry": {
                      "location": {
                        "lat": 42.3601,
                        "lng": -71.0589
                      }
                    },
                    "opening_hours": {
                      "open_now": true,
                      "weekday_text": ["Monday: Open 24 hours", "Tuesday: Open 24 hours"]
                    }
                  }
                }
                """;

        when(restTemplate.getForEntity(contains("maps/api/place/details"), eq(String.class)))
                .thenReturn(ResponseEntity.ok(detailsJson));

        HospitalDetailsDto details = placesService.getHospitalDetails("ChIJ_test_456");

        assertNotNull(details);
        assertEquals("ChIJ_test_456", details.getPlaceId());
        assertEquals("St. Jude Memorial Hospital", details.getName());
        assertEquals("123 Medical Center Dr, Boston, MA", details.getFormattedAddress());
        assertEquals("+1 617-555-0100", details.getInternationalPhoneNumber());
        assertEquals("https://www.stjudememorial.org", details.getWebsite());
        assertTrue(details.getOpenNow());
        assertEquals(2, details.getWeekdayText().size());
    }
}
