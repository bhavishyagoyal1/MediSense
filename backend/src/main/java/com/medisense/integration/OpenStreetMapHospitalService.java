package com.medisense.integration;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.medisense.dto.HospitalDetailsDto;
import com.medisense.dto.HospitalDto;
import com.medisense.exception.InvalidRequestException;
import com.medisense.exception.ServiceUnavailableException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Primary;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Hospital provider implementation using OpenStreetMap's Overpass API and Nominatim geocoder.
 * Completely free — no API key required.
 *
 * Data sources:
 * - Overpass API: Queries OpenStreetMap for amenity=hospital|clinic|doctors near coordinates
 * - Nominatim: Geocodes city/address text to latitude/longitude
 */
@Service
@Primary
public class OpenStreetMapHospitalService implements HospitalProviderService {

    private static final Logger log = LoggerFactory.getLogger(OpenStreetMapHospitalService.class);

    private static final String[] OVERPASS_API_URLS = {
            "https://overpass.kumi.systems/api/interpreter",
            "https://overpass-api.de/api/interpreter",
            "https://maps.mail.ru/osm/tools/overpass/api/interpreter"
    };
    private static final String NOMINATIM_SEARCH_URL = "https://nominatim.openstreetmap.org/search";

    private final RestTemplate osmClient;
    private final ObjectMapper objectMapper;

    public OpenStreetMapHospitalService(RestTemplate restTemplate) {
        // Create a dedicated client with longer timeouts for Overpass API
        org.springframework.http.client.SimpleClientHttpRequestFactory factory =
                new org.springframework.http.client.SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(10000);
        factory.setReadTimeout(30000);
        this.osmClient = new RestTemplate(factory);
        this.objectMapper = new ObjectMapper();
    }

    @Override
    public boolean isConfigured() {
        return true; // Always configured — no API key needed
    }

    @Override
    public String getProviderName() {
        return "OpenStreetMap (Free)";
    }

    @Override
    public List<HospitalDto> findNearbyHospitals(Double latitude, Double longitude, Integer radiusMeters, String query) {

        int radius = (radiusMeters != null && radiusMeters > 0)
                ? Math.min(radiusMeters, 50000)
                : 10000;

        Double searchLat = latitude;
        Double searchLng = longitude;

        // If no coordinates but a text query is provided, geocode via Nominatim
        if ((searchLat == null || searchLng == null) && query != null && !query.trim().isEmpty()) {
            double[] coords = geocodeWithNominatim(query.trim());
            searchLat = coords[0];
            searchLng = coords[1];
        }

        if (searchLat == null || searchLng == null) {
            throw new InvalidRequestException(
                    "Either valid coordinates (latitude, longitude) or a location query (city, address) must be provided."
            );
        }

        if (searchLat < -90.0 || searchLat > 90.0 || searchLng < -180.0 || searchLng > 180.0) {
            throw new InvalidRequestException("Latitude must be between -90 and 90, and longitude between -180 and 180.");
        }

        // Strategy: Try Nominatim search first (fast & reliable), fall back to Overpass if needed
        List<HospitalDto> hospitals = searchViaNominatim(searchLat, searchLng, radius);

        if (hospitals.isEmpty()) {
            log.info("Nominatim returned no results, trying Overpass API...");
            hospitals = searchViaOverpass(searchLat, searchLng, radius);
        }

        // Sort by distance
        hospitals.sort((a, b) -> {
            if (a.getDistanceMeters() == null && b.getDistanceMeters() == null) return 0;
            if (a.getDistanceMeters() == null) return 1;
            if (b.getDistanceMeters() == null) return -1;
            return Double.compare(a.getDistanceMeters(), b.getDistanceMeters());
        });

        log.info("OpenStreetMap returned {} healthcare facilities within {}m of ({}, {})",
                hospitals.size(), radius, searchLat, searchLng);

        return hospitals;
    }

    // --- Primary: Nominatim Search (fast, no timeout issues) ---

    private List<HospitalDto> searchViaNominatim(double searchLat, double searchLng, int radius) {
        List<HospitalDto> hospitals = new ArrayList<>();
        // Nominatim can search for specific amenities near a point using viewbox + bounded
        double radiusDeg = radius / 111320.0; // rough meters-to-degrees conversion
        double minLat = searchLat - radiusDeg;
        double maxLat = searchLat + radiusDeg;
        double minLng = searchLng - radiusDeg;
        double maxLng = searchLng + radiusDeg;

        String[] searchTerms = {"hospital", "clinic", "medical centre", "healthcare"};

        for (String term : searchTerms) {
            try {
                String url = NOMINATIM_SEARCH_URL
                        + "?q=" + URLEncoder.encode(term, StandardCharsets.UTF_8)
                        + "&format=json&limit=20&addressdetails=1"
                        + "&viewbox=" + minLng + "," + maxLat + "," + maxLng + "," + minLat
                        + "&bounded=1";

                HttpHeaders headers = new HttpHeaders();
                headers.set("User-Agent", "MediSense-HealthAssistant/1.0 (educational-project)");
                HttpEntity<Void> entity = new HttpEntity<>(headers);

                ResponseEntity<String> response = osmClient.exchange(url, HttpMethod.GET, entity, String.class);

                if (response.getStatusCode().is2xxSuccessful() && response.getBody() != null) {
                    JsonNode results = objectMapper.readTree(response.getBody());
                    if (results.isArray()) {
                        for (JsonNode result : results) {
                            HospitalDto dto = parseNominatimResult(result, searchLat, searchLng);
                            if (dto != null && !isDuplicate(hospitals, dto)) {
                                hospitals.add(dto);
                            }
                        }
                    }
                }

                // Respect Nominatim rate limit (1 req/sec)
                Thread.sleep(1100);

            } catch (InterruptedException ie) {
                Thread.currentThread().interrupt();
                break;
            } catch (Exception e) {
                log.warn("Nominatim search for '{}' failed: {}", term, e.getMessage());
            }
        }

        log.info("Nominatim search returned {} facilities", hospitals.size());
        return hospitals;
    }

    private boolean isDuplicate(List<HospitalDto> existing, HospitalDto candidate) {
        for (HospitalDto h : existing) {
            if (h.getName() != null && h.getName().equalsIgnoreCase(candidate.getName())) return true;
            // Same location within ~50m
            if (h.getLatitude() != null && candidate.getLatitude() != null) {
                double dist = GooglePlacesHospitalService.calculateHaversineDistanceKm(
                        h.getLatitude(), h.getLongitude(), candidate.getLatitude(), candidate.getLongitude());
                if (dist < 0.05) return true;
            }
        }
        return false;
    }

    private HospitalDto parseNominatimResult(JsonNode result, double originLat, double originLng) {
        String name = result.path("name").asText(null);
        // Skip results without a proper name
        if (name == null || name.isEmpty() || name.length() < 2) return null;

        String type = result.path("type").asText("");
        String classField = result.path("class").asText("");

        // Filter: only healthcare-related results
        boolean isHealthcare = classField.equals("amenity") &&
                (type.equals("hospital") || type.equals("clinic") || type.equals("doctors"));
        isHealthcare = isHealthcare || classField.equals("healthcare");
        isHealthcare = isHealthcare || classField.equals("building") &&
                (type.contains("hospital") || type.contains("clinic"));
        // Also accept if the name contains hospital/clinic keywords
        String nameLower = name.toLowerCase();
        isHealthcare = isHealthcare || nameLower.contains("hospital") || nameLower.contains("clinic")
                || nameLower.contains("medical") || nameLower.contains("health")
                || nameLower.contains("dispensary") || nameLower.contains("nursing");

        if (!isHealthcare) return null;

        double lat = result.path("lat").asDouble(0);
        double lng = result.path("lon").asDouble(0);
        if (lat == 0 && lng == 0) return null;

        String osmType = result.path("osm_type").asText("node");
        // Nominatim returns "way", "node", "relation" — map to short form
        if ("way".equals(osmType)) osmType = "way";
        else if ("relation".equals(osmType)) osmType = "relation";
        else osmType = "node";

        long osmId = result.path("osm_id").asLong(0);
        String placeId = osmType + "/" + osmId;

        HospitalDto dto = new HospitalDto();
        dto.setPlaceId(placeId);
        dto.setName(name);

        // Build address from display_name or address details
        String displayName = result.path("display_name").asText("");
        JsonNode addr = result.path("address");
        StringBuilder address = new StringBuilder();
        if (addr.has("road")) address.append(addr.path("road").asText());
        if (addr.has("suburb")) {
            if (address.length() > 0) address.append(", ");
            address.append(addr.path("suburb").asText());
        }
        if (addr.has("city") || addr.has("town") || addr.has("village")) {
            if (address.length() > 0) address.append(", ");
            address.append(addr.has("city") ? addr.path("city").asText()
                    : addr.has("town") ? addr.path("town").asText()
                    : addr.path("village").asText());
        }
        if (addr.has("state")) {
            if (address.length() > 0) address.append(", ");
            address.append(addr.path("state").asText());
        }
        dto.setAddress(address.length() > 0 ? address.toString() : displayName.substring(0, Math.min(displayName.length(), 80)));

        dto.setLatitude(lat);
        dto.setLongitude(lng);

        // Calculate distance
        double distanceKm = GooglePlacesHospitalService.calculateHaversineDistanceKm(originLat, originLng, lat, lng);
        dto.setDistanceMeters(distanceKm * 1000.0);
        dto.setDistanceText(String.format("%.1f km away", distanceKm));

        // Directions URL
        dto.setDirectionsUrl("https://www.google.com/maps/dir/?api=1&destination=" + lat + "," + lng);

        // Badge based on type
        switch (type.toLowerCase()) {
            case "hospital" -> dto.setBadge("General Hospital");
            case "clinic" -> dto.setBadge("Medical Clinic");
            case "doctors" -> dto.setBadge("Doctor / GP");
            default -> dto.setBadge("Healthcare Facility");
        }

        dto.setStatusText("Via OpenStreetMap");
        return dto;
    }

    // --- Fallback: Overpass API ---

    private List<HospitalDto> searchViaOverpass(double searchLat, double searchLng, int radius) {
        try {
            String overpassQuery = String.format(
                    "[out:json][timeout:15];" +
                    "(" +
                    "  node[\"amenity\"=\"hospital\"](around:%d,%f,%f);" +
                    "  way[\"amenity\"=\"hospital\"](around:%d,%f,%f);" +
                    "  node[\"amenity\"=\"clinic\"](around:%d,%f,%f);" +
                    "  way[\"amenity\"=\"clinic\"](around:%d,%f,%f);" +
                    "  node[\"amenity\"=\"doctors\"](around:%d,%f,%f);" +
                    "  way[\"amenity\"=\"doctors\"](around:%d,%f,%f);" +
                    "  node[\"healthcare\"=\"hospital\"](around:%d,%f,%f);" +
                    "  way[\"healthcare\"=\"hospital\"](around:%d,%f,%f);" +
                    ");" +
                    "out center body;",
                    radius, searchLat, searchLng,
                    radius, searchLat, searchLng,
                    radius, searchLat, searchLng,
                    radius, searchLat, searchLng,
                    radius, searchLat, searchLng,
                    radius, searchLat, searchLng,
                    radius, searchLat, searchLng,
                    radius, searchLat, searchLng
            );

            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_FORM_URLENCODED);
            headers.set("User-Agent", "MediSense-HealthAssistant/1.0 (educational-project)");

            String body = "data=" + URLEncoder.encode(overpassQuery, StandardCharsets.UTF_8);
            HttpEntity<String> entity = new HttpEntity<>(body, headers);

            ResponseEntity<String> response = callOverpassWithFallback(entity);

            if (!response.getStatusCode().is2xxSuccessful() || response.getBody() == null) {
                return Collections.emptyList();
            }

            JsonNode root = objectMapper.readTree(response.getBody());
            JsonNode elements = root.path("elements");

            List<HospitalDto> hospitals = new ArrayList<>();
            if (elements.isArray()) {
                for (JsonNode element : elements) {
                    HospitalDto dto = parseOverpassElement(element, searchLat, searchLng);
                    if (dto != null) {
                        hospitals.add(dto);
                    }
                }
            }
            return hospitals;

        } catch (Exception e) {
            log.warn("Overpass API fallback also failed: {}", e.getMessage());
            return Collections.emptyList();
        }
    }

    @Override
    public HospitalDetailsDto getHospitalDetails(String placeId) {
        if (placeId == null || placeId.trim().isEmpty()) {
            throw new InvalidRequestException("A valid facility ID is required.");
        }

        try {
            // placeId format: "node/12345" or "way/12345"
            String osmType;
            long osmId;

            if (placeId.contains("/")) {
                String[] parts = placeId.split("/");
                osmType = parts[0]; // "node" or "way"
                osmId = Long.parseLong(parts[1]);
            } else {
                // Fallback: assume it's a node ID
                osmType = "node";
                osmId = Long.parseLong(placeId);
            }

            String overpassQuery = String.format("[out:json];%s(%d);out center body;", osmType, osmId);

            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_FORM_URLENCODED);
            headers.set("User-Agent", "MediSense-HealthAssistant/1.0 (educational-project)");

            String body = "data=" + URLEncoder.encode(overpassQuery, StandardCharsets.UTF_8);
            HttpEntity<String> entity = new HttpEntity<>(body, headers);

            ResponseEntity<String> response = callOverpassWithFallback(entity);

            if (!response.getStatusCode().is2xxSuccessful() || response.getBody() == null) {
                throw new ServiceUnavailableException("OSM_PROVIDER_ERROR", "Could not retrieve facility details.");
            }

            JsonNode root = objectMapper.readTree(response.getBody());
            JsonNode elements = root.path("elements");

            if (!elements.isArray() || elements.isEmpty()) {
                throw new ServiceUnavailableException("OSM_PROVIDER_ERROR", "Facility not found in OpenStreetMap.");
            }

            JsonNode element = elements.get(0);
            JsonNode tags = element.path("tags");

            double lat = element.has("lat") ? element.path("lat").asDouble()
                    : element.path("center").path("lat").asDouble();
            double lng = element.has("lon") ? element.path("lon").asDouble()
                    : element.path("center").path("lon").asDouble();

            HospitalDetailsDto dto = new HospitalDetailsDto();
            dto.setPlaceId(placeId);
            dto.setName(tags.path("name").asText(tags.path("name:en").asText("Healthcare Facility")));
            dto.setLatitude(lat);
            dto.setLongitude(lng);

            // Build address from OSM address tags
            StringBuilder addr = new StringBuilder();
            if (tags.has("addr:street")) addr.append(tags.path("addr:street").asText());
            if (tags.has("addr:city")) {
                if (addr.length() > 0) addr.append(", ");
                addr.append(tags.path("addr:city").asText());
            }
            if (tags.has("addr:state")) {
                if (addr.length() > 0) addr.append(", ");
                addr.append(tags.path("addr:state").asText());
            }
            if (tags.has("addr:postcode")) {
                if (addr.length() > 0) addr.append(" ");
                addr.append(tags.path("addr:postcode").asText());
            }
            dto.setFormattedAddress(addr.length() > 0 ? addr.toString() : null);

            dto.setInternationalPhoneNumber(tags.path("phone").asText(
                    tags.path("contact:phone").asText(null)));
            dto.setWebsite(tags.path("website").asText(
                    tags.path("contact:website").asText(null)));

            String mapsUrl = String.format("https://www.openstreetmap.org/%s/%d", osmType, osmId);
            dto.setGoogleMapsUrl(mapsUrl);

            // Opening hours
            if (tags.has("opening_hours")) {
                String hours = tags.path("opening_hours").asText();
                if ("24/7".equalsIgnoreCase(hours)) {
                    dto.setOpenNow(true);
                    dto.setWeekdayText(List.of("Open 24 hours, 7 days a week"));
                } else {
                    dto.setWeekdayText(List.of(hours));
                }
            }

            return dto;

        } catch (ServiceUnavailableException | InvalidRequestException e) {
            throw e;
        } catch (Exception e) {
            log.error("Error retrieving OSM facility details: {}", e.getMessage(), e);
            throw new ServiceUnavailableException("OSM_COMMUNICATION_FAILED",
                    "Failed to retrieve facility details: " + e.getMessage());
        }
    }

    // --- Overpass Fallback ---

    /**
     * Try each Overpass mirror in turn until one responds successfully.
     */
    private ResponseEntity<String> callOverpassWithFallback(HttpEntity<String> entity) {
        Exception lastException = null;

        for (String url : OVERPASS_API_URLS) {
            try {
                log.debug("Trying Overpass mirror: {}", url);
                ResponseEntity<String> response = osmClient.postForEntity(url, entity, String.class);
                if (response.getStatusCode().is2xxSuccessful()) {
                    log.info("Overpass mirror {} responded OK", url);
                    return response;
                }
                log.warn("Overpass mirror {} returned HTTP {}", url, response.getStatusCode());
            } catch (Exception e) {
                log.warn("Overpass mirror {} failed: {}", url, e.getMessage());
                lastException = e;
            }
        }

        String msg = lastException != null
                ? "All Overpass API mirrors failed. Last error: " + lastException.getMessage()
                : "All Overpass API mirrors returned non-2xx responses.";
        throw new ServiceUnavailableException("OSM_ALL_MIRRORS_FAILED", msg);
    }

    // --- Nominatim Geocoding ---

    private double[] geocodeWithNominatim(String query) {
        try {
            String url = NOMINATIM_SEARCH_URL
                    + "?q=" + URLEncoder.encode(query, StandardCharsets.UTF_8)
                    + "&format=json&limit=1&addressdetails=0";

            HttpHeaders headers = new HttpHeaders();
            headers.set("User-Agent", "MediSense-HealthAssistant/1.0 (educational-project)");
            HttpEntity<Void> entity = new HttpEntity<>(headers);

            ResponseEntity<String> response = osmClient.exchange(url, HttpMethod.GET, entity, String.class);

            if (response.getStatusCode().is2xxSuccessful() && response.getBody() != null) {
                JsonNode results = objectMapper.readTree(response.getBody());
                if (results.isArray() && !results.isEmpty()) {
                    JsonNode first = results.get(0);
                    double lat = first.path("lat").asDouble();
                    double lon = first.path("lon").asDouble();
                    log.info("Nominatim geocoded '{}' to ({}, {})", query, lat, lon);
                    return new double[]{lat, lon};
                }
            }
        } catch (Exception e) {
            log.warn("Nominatim geocoding failed for '{}': {}", query, e.getMessage());
        }
        throw new InvalidRequestException(
                "Could not locate geographic coordinates for '" + query + "'. Please provide specific coordinates or a recognized city/address."
        );
    }

    // --- OSM Element Parsing ---

    private HospitalDto parseOverpassElement(JsonNode element, double originLat, double originLng) {
        JsonNode tags = element.path("tags");
        if (tags.isMissingNode()) return null;

        String name = tags.path("name").asText(tags.path("name:en").asText(null));
        if (name == null || name.isEmpty()) return null;

        double lat, lng;
        if (element.has("lat") && element.has("lon")) {
            lat = element.path("lat").asDouble();
            lng = element.path("lon").asDouble();
        } else if (element.has("center")) {
            lat = element.path("center").path("lat").asDouble();
            lng = element.path("center").path("lon").asDouble();
        } else {
            return null;
        }

        String osmType = element.path("type").asText("node");
        long osmId = element.path("id").asLong();
        String placeId = osmType + "/" + osmId;

        HospitalDto dto = new HospitalDto();
        dto.setPlaceId(placeId);
        dto.setName(name);

        // Build address
        StringBuilder addr = new StringBuilder();
        if (tags.has("addr:street")) addr.append(tags.path("addr:street").asText());
        if (tags.has("addr:city")) {
            if (addr.length() > 0) addr.append(", ");
            addr.append(tags.path("addr:city").asText());
        }
        if (tags.has("addr:state")) {
            if (addr.length() > 0) addr.append(", ");
            addr.append(tags.path("addr:state").asText());
        }
        dto.setAddress(addr.length() > 0 ? addr.toString() : "Address via OpenStreetMap");

        dto.setLatitude(lat);
        dto.setLongitude(lng);

        // Calculate Haversine distance
        double distanceKm = GooglePlacesHospitalService.calculateHaversineDistanceKm(originLat, originLng, lat, lng);
        dto.setDistanceMeters(distanceKm * 1000.0);
        dto.setDistanceText(String.format("%.1f km away", distanceKm));

        // Directions URL using OpenStreetMap
        String dest = lat + "," + lng;
        dto.setDirectionsUrl("https://www.google.com/maps/dir/?api=1&destination=" + dest);

        // Phone number
        String phone = tags.path("phone").asText(tags.path("contact:phone").asText(null));
        dto.setPhoneNumber(phone);

        // Website
        String website = tags.path("website").asText(tags.path("contact:website").asText(null));
        dto.setWebsiteUrl(website);

        // Opening hours
        if (tags.has("opening_hours")) {
            String hours = tags.path("opening_hours").asText();
            if ("24/7".equalsIgnoreCase(hours)) {
                dto.setOpenNow(true);
                dto.setStatusText("Open 24/7");
            } else {
                dto.setStatusText(hours.length() > 30 ? hours.substring(0, 30) + "…" : hours);
            }
        } else {
            dto.setStatusText("Hours unlisted");
        }

        // Badge from amenity type
        String amenity = tags.path("amenity").asText(tags.path("healthcare").asText(""));
        switch (amenity.toLowerCase()) {
            case "hospital" -> dto.setBadge("General Hospital");
            case "clinic" -> dto.setBadge("Medical Clinic");
            case "doctors" -> dto.setBadge("Doctor / GP");
            default -> dto.setBadge("Healthcare Facility");
        }

        return dto;
    }
}
