package com.medisense.integration;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.medisense.dto.HospitalDetailsDto;
import com.medisense.dto.HospitalDto;
import com.medisense.exception.InvalidRequestException;
import com.medisense.exception.ServiceUnavailableException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.util.UriComponentsBuilder;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

@Service
public class GooglePlacesHospitalService implements HospitalProviderService {

    private static final Logger log = LoggerFactory.getLogger(GooglePlacesHospitalService.class);

    private final RestTemplate restTemplate;
    private final ObjectMapper objectMapper;

    @Value("${app.google.places.api-key:}")
    private String apiKey;

    @Value("${app.google.places.default-radius-meters:10000}")
    private int defaultRadiusMeters;

    @Value("${app.google.places.max-radius-meters:50000}")
    private int maxRadiusMeters;

    public GooglePlacesHospitalService(RestTemplate restTemplate) {
        this.restTemplate = restTemplate;
        this.objectMapper = new ObjectMapper();
    }

    @Override
    public boolean isConfigured() {
        return apiKey != null && !apiKey.trim().isEmpty() && !apiKey.startsWith("your_");
    }

    @Override
    public String getProviderName() {
        return "Google Places API";
    }

    @Override
    public List<HospitalDto> findNearbyHospitals(Double latitude, Double longitude, Integer radiusMeters, String query) {
        if (!isConfigured()) {
            throw new ServiceUnavailableException(
                    "PLACES_API_KEY_NOT_CONFIGURED",
                    "Google Places API key is not configured on the backend. Please configure GOOGLE_PLACES_API_KEY in your environment to enable real hospital discovery."
            );
        }

        int radius = (radiusMeters != null && radiusMeters > 0)
                ? Math.min(radiusMeters, maxRadiusMeters)
                : defaultRadiusMeters;

        // If coordinates are missing but a location query (city, address) is provided, geocode first
        Double searchLat = latitude;
        Double searchLng = longitude;

        if ((searchLat == null || searchLng == null) && query != null && !query.trim().isEmpty()) {
            double[] coords = geocodeLocation(query.trim());
            searchLat = coords[0];
            searchLng = coords[1];
        }

        if (searchLat == null || searchLng == null) {
            throw new InvalidRequestException(
                    "Either valid coordinates (latitude, longitude) or a location query (city, address) must be provided."
            );
        }

        // Validate coordinate ranges
        if (searchLat < -90.0 || searchLat > 90.0 || searchLng < -180.0 || searchLng > 180.0) {
            throw new InvalidRequestException("Latitude must be between -90 and 90, and longitude between -180 and 180.");
        }

        try {
            String url = UriComponentsBuilder.fromHttpUrl("https://maps.googleapis.com/maps/api/place/nearbysearch/json")
                    .queryParam("location", searchLat + "," + searchLng)
                    .queryParam("radius", radius)
                    .queryParam("type", "hospital")
                    .queryParam("keyword", "hospital|clinic|emergency care")
                    .queryParam("key", apiKey.trim())
                    .toUriString();

            ResponseEntity<String> response = restTemplate.getForEntity(url, String.class);
            if (!response.getStatusCode().is2xxSuccessful() || response.getBody() == null) {
                throw new ServiceUnavailableException("PLACES_PROVIDER_ERROR", "Google Places service responded with HTTP status " + response.getStatusCode());
            }

            JsonNode root = objectMapper.readTree(response.getBody());
            String status = root.path("status").asText();

            if ("REQUEST_DENIED".equalsIgnoreCase(status) || "OVER_QUERY_LIMIT".equalsIgnoreCase(status)) {
                String errorMsg = root.path("error_message").asText("Request denied or quota exceeded");
                log.warn("Google Places API error: {} - {}", status, errorMsg);
                throw new ServiceUnavailableException("PLACES_PROVIDER_ERROR", "Google Places API error: " + status + " (" + errorMsg + ")");
            }

            if ("ZERO_RESULTS".equalsIgnoreCase(status)) {
                return Collections.emptyList();
            }

            JsonNode results = root.path("results");
            List<HospitalDto> hospitals = new ArrayList<>();

            if (results.isArray()) {
                for (JsonNode place : results) {
                    HospitalDto dto = parsePlaceNode(place, searchLat, searchLng);
                    if (dto != null) {
                        hospitals.add(dto);
                    }
                }
            }

            // Sort by straight-line distance if available
            hospitals.sort((a, b) -> {
                if (a.getDistanceMeters() == null && b.getDistanceMeters() == null) return 0;
                if (a.getDistanceMeters() == null) return 1;
                if (b.getDistanceMeters() == null) return -1;
                return Double.compare(a.getDistanceMeters(), b.getDistanceMeters());
            });

            return hospitals;

        } catch (ServiceUnavailableException | InvalidRequestException e) {
            throw e;
        } catch (Exception e) {
            log.error("Error communicating with Google Places API: {}", e.getMessage(), e);
            throw new ServiceUnavailableException("PLACES_COMMUNICATION_FAILED", "Failed to connect to Google Places API: " + e.getMessage());
        }
    }

    @Override
    public HospitalDetailsDto getHospitalDetails(String placeId) {
        if (!isConfigured()) {
            throw new ServiceUnavailableException(
                    "PLACES_API_KEY_NOT_CONFIGURED",
                    "Google Places API key is not configured on the backend. Please configure GOOGLE_PLACES_API_KEY to retrieve facility details."
            );
        }

        if (placeId == null || placeId.trim().isEmpty()) {
            throw new InvalidRequestException("A valid placeId is required.");
        }

        try {
            String url = UriComponentsBuilder.fromHttpUrl("https://maps.googleapis.com/maps/api/place/details/json")
                    .queryParam("place_id", placeId.trim())
                    .queryParam("fields", "place_id,name,formatted_address,international_phone_number,rating,user_ratings_total,website,geometry,opening_hours,url")
                    .queryParam("key", apiKey.trim())
                    .toUriString();

            ResponseEntity<String> response = restTemplate.getForEntity(url, String.class);
            if (!response.getStatusCode().is2xxSuccessful() || response.getBody() == null) {
                throw new ServiceUnavailableException("PLACES_PROVIDER_ERROR", "Google Places details request failed.");
            }

            JsonNode root = objectMapper.readTree(response.getBody());
            String status = root.path("status").asText();

            if (!"OK".equalsIgnoreCase(status)) {
                String errorMsg = root.path("error_message").asText("Status: " + status);
                throw new ServiceUnavailableException("PLACES_PROVIDER_ERROR", "Google Places details error: " + errorMsg);
            }

            JsonNode result = root.path("result");
            HospitalDetailsDto dto = new HospitalDetailsDto();
            dto.setPlaceId(result.path("place_id").asText());
            dto.setName(result.path("name").asText());
            dto.setFormattedAddress(result.path("formatted_address").asText(null));
            dto.setInternationalPhoneNumber(result.path("international_phone_number").asText(null));
            dto.setWebsite(result.path("website").asText(null));
            dto.setGoogleMapsUrl(result.path("url").asText(null));

            if (result.has("rating")) {
                dto.setRating(result.path("rating").asDouble());
            }
            if (result.has("user_ratings_total")) {
                dto.setUserRatingsTotal(result.path("user_ratings_total").asInt());
            }

            JsonNode location = result.path("geometry").path("location");
            if (!location.isMissingNode()) {
                dto.setLatitude(location.path("lat").asDouble());
                dto.setLongitude(location.path("lng").asDouble());
            }

            JsonNode openingHours = result.path("opening_hours");
            if (!openingHours.isMissingNode()) {
                if (openingHours.has("open_now")) {
                    dto.setOpenNow(openingHours.path("open_now").asBoolean());
                }
                JsonNode weekdayText = openingHours.path("weekday_text");
                if (weekdayText.isArray()) {
                    List<String> list = new ArrayList<>();
                    for (JsonNode day : weekdayText) {
                        list.add(day.asText());
                    }
                    dto.setWeekdayText(list);
                }
            }

            return dto;

        } catch (ServiceUnavailableException | InvalidRequestException e) {
            throw e;
        } catch (Exception e) {
            log.error("Error retrieving Google Places details: {}", e.getMessage(), e);
            throw new ServiceUnavailableException("PLACES_COMMUNICATION_FAILED", "Failed to retrieve hospital details: " + e.getMessage());
        }
    }

    private double[] geocodeLocation(String query) {
        try {
            String url = UriComponentsBuilder.fromHttpUrl("https://maps.googleapis.com/maps/api/geocode/json")
                    .queryParam("address", query)
                    .queryParam("key", apiKey.trim())
                    .toUriString();

            ResponseEntity<String> response = restTemplate.getForEntity(url, String.class);
            if (response.getStatusCode().is2xxSuccessful() && response.getBody() != null) {
                JsonNode root = objectMapper.readTree(response.getBody());
                String status = root.path("status").asText();
                if ("OK".equalsIgnoreCase(status)) {
                    JsonNode location = root.path("results").get(0).path("geometry").path("location");
                    return new double[]{location.path("lat").asDouble(), location.path("lng").asDouble()};
                }
            }
        } catch (Exception e) {
            log.warn("Geocoding failed for query '{}': {}", query, e.getMessage());
        }
        throw new InvalidRequestException("Could not locate geographic coordinates for '" + query + "'. Please provide specific coordinates or a recognized city.");
    }

    private HospitalDto parsePlaceNode(JsonNode place, double originLat, double originLng) {
        String placeId = place.path("place_id").asText();
        String name = place.path("name").asText();
        if (name == null || name.isEmpty()) return null;

        HospitalDto dto = new HospitalDto();
        dto.setPlaceId(placeId);
        dto.setName(name);

        String address = place.path("vicinity").asText(place.path("formatted_address").asText(""));
        dto.setAddress(address);

        JsonNode location = place.path("geometry").path("location");
        if (!location.isMissingNode()) {
            double lat = location.path("lat").asDouble();
            double lng = location.path("lng").asDouble();
            dto.setLatitude(lat);
            dto.setLongitude(lng);

            double distanceKm = calculateHaversineDistanceKm(originLat, originLng, lat, lng);
            dto.setDistanceMeters(distanceKm * 1000.0);
            dto.setDistanceText(String.format("%.1f km away", distanceKm));

            String dest = lat + "," + lng;
            dto.setDirectionsUrl("https://www.google.com/maps/dir/?api=1&destination=" + dest);
        } else {
            String queryEnc = URLEncoder.encode(name + ", " + address, StandardCharsets.UTF_8);
            dto.setDirectionsUrl("https://www.google.com/maps/search/?api=1&query=" + queryEnc);
        }

        if (place.has("rating")) {
            dto.setRating(place.path("rating").asDouble());
        }
        if (place.has("user_ratings_total")) {
            dto.setUserRatingsTotal(place.path("user_ratings_total").asInt());
        }

        JsonNode openingHours = place.path("opening_hours");
        if (!openingHours.isMissingNode() && openingHours.has("open_now")) {
            boolean isOpen = openingHours.path("open_now").asBoolean();
            dto.setOpenNow(isOpen);
            dto.setStatusText(isOpen ? "Open now" : "Closed");
        } else {
            dto.setStatusText("Hours unlisted");
        }

        // Conservative badge mapping from actual Google place types
        dto.setBadge(deriveConservativeBadge(place.path("types")));

        return dto;
    }

    private String deriveConservativeBadge(JsonNode types) {
        if (types.isArray()) {
            for (JsonNode t : types) {
                String typeStr = t.asText();
                if ("hospital".equalsIgnoreCase(typeStr)) return "General Hospital";
                if ("doctor".equalsIgnoreCase(typeStr)) return "Medical Clinic";
                if ("health".equalsIgnoreCase(typeStr)) return "Healthcare Facility";
            }
        }
        return "Healthcare Facility";
    }

    public static double calculateHaversineDistanceKm(double lat1, double lon1, double lat2, double lon2) {
        final int R = 6371; // Earth's radius in kilometers
        double dLat = Math.toRadians(lat2 - lat1);
        double dLon = Math.toRadians(lon2 - lon1);
        double a = Math.sin(dLat / 2) * Math.sin(dLat / 2)
                + Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2))
                * Math.sin(dLon / 2) * Math.sin(dLon / 2);
        double c = 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
        return R * c;
    }
}
