package com.medisense.integration;

import com.medisense.model.EvidenceSourceType;
import com.medisense.model.RetrievedEvidenceTopic;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.ResponseEntity;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.NodeList;
import org.xml.sax.InputSource;

import jakarta.annotation.PostConstruct;
import javax.xml.XMLConstants;
import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;
import java.io.StringReader;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Client for the official U.S. National Library of Medicine (NLM) MedlinePlus Web Service.
 * Documentation: https://medlineplus.gov/about/developers/webservices/
 *
 * Implements XXE-safe XML parsing, approved domain validation, connection timeouts,
 * in-memory caching to respect NLM acceptable use guidelines, and graceful error handling.
 */
@Component
public class MedlinePlusSourceClient implements MedicalSourceClient {

    private static final Logger log = LoggerFactory.getLogger(MedlinePlusSourceClient.class);
    private static final String DEFAULT_BASE_URL = "https://wsearch.nlm.nih.gov/ws/query";
    private static final List<String> APPROVED_DOMAINS = List.of(
            "medlineplus.gov",
            "www.medlineplus.gov",
            "nlm.nih.gov",
            "www.nlm.nih.gov"
    );

    @Value("${app.medical-source.medlineplus.enabled:true}")
    private boolean enabled;

    @Value("${app.medical-source.medlineplus.base-url:https://wsearch.nlm.nih.gov/ws/query}")
    private String baseUrl;

    @Value("${app.medical-source.medlineplus.timeout-ms:5000}")
    private int timeoutMs;

    private RestTemplate restTemplate;

    // Cache entry for search queries to respect provider acceptable-use policy
    private static class CacheEntry {
        final List<RetrievedEvidenceTopic> topics;
        final long expiresAt;

        CacheEntry(List<RetrievedEvidenceTopic> topics, long ttlMillis) {
            this.topics = topics;
            this.expiresAt = System.currentTimeMillis() + ttlMillis;
        }

        boolean isExpired() {
            return System.currentTimeMillis() > expiresAt;
        }
    }

    private final Map<String, CacheEntry> queryCache = new ConcurrentHashMap<>();
    private static final long CACHE_TTL_MS = 3600_000L; // 1 hour TTL

    public MedlinePlusSourceClient() {
    }

    public MedlinePlusSourceClient(RestTemplate restTemplate, String baseUrl, int timeoutMs) {
        this.restTemplate = restTemplate;
        this.baseUrl = baseUrl != null ? baseUrl : DEFAULT_BASE_URL;
        this.timeoutMs = timeoutMs > 0 ? timeoutMs : 5000;
        this.enabled = true;
    }

    @PostConstruct
    public void init() {
        if (this.restTemplate == null) {
            SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
            factory.setConnectTimeout(Math.min(timeoutMs, 3000));
            factory.setReadTimeout(timeoutMs > 0 ? timeoutMs : 5000);
            this.restTemplate = new RestTemplate(factory);
        }
    }

    @Override
    public boolean isAvailable() {
        return enabled && baseUrl != null && !baseUrl.trim().isEmpty();
    }

    @Override
    public String getProviderName() {
        return "MedlinePlus Web Service (U.S. National Library of Medicine)";
    }

    @Override
    public List<RetrievedEvidenceTopic> searchHealthTopics(String query, int maxResults) {
        if (!isAvailable() || query == null || query.trim().isEmpty()) {
            return Collections.emptyList();
        }

        String normalizedQuery = query.trim().toLowerCase();
        int limit = Math.max(1, Math.min(maxResults, 10));

        // 1. Check cache
        String cacheKey = normalizedQuery + "::" + limit;
        CacheEntry cached = queryCache.get(cacheKey);
        if (cached != null && !cached.isExpired()) {
            log.debug("Returning cached MedlinePlus results for query: {}", normalizedQuery);
            return cached.topics;
        }

        // 2. Perform live HTTP retrieval
        try {
            String encodedTerm = URLEncoder.encode(normalizedQuery, StandardCharsets.UTF_8);
            String targetUrl = String.format("%s?db=healthTopics&term=%s&retmax=%d", baseUrl, encodedTerm, limit);

            HttpHeaders headers = new HttpHeaders();
            headers.set("User-Agent", "MediSense-HealthPlatform/1.0 (Educational Medical Guidance)");
            headers.set("Accept", "application/xml, text/xml");

            HttpEntity<Void> requestEntity = new HttpEntity<>(headers);
            ResponseEntity<String> response = restTemplate.exchange(
                    targetUrl, HttpMethod.GET, requestEntity, String.class
            );

            if (!response.getStatusCode().is2xxSuccessful() || response.getBody() == null) {
                log.warn("MedlinePlus query returned non-2xx status: {}", response.getStatusCode());
                return Collections.emptyList();
            }

            List<RetrievedEvidenceTopic> parsedTopics = parseXmlResponse(response.getBody(), limit);
            queryCache.put(cacheKey, new CacheEntry(parsedTopics, CACHE_TTL_MS));
            return parsedTopics;

        } catch (Exception e) {
            log.warn("Failed to retrieve live medical evidence from MedlinePlus for query '{}': {}",
                    normalizedQuery, e.getMessage());
            return Collections.emptyList();
        }
    }

    /**
     * Parses the XML response from the NLM search service with strict XXE prevention controls.
     */
    public List<RetrievedEvidenceTopic> parseXmlResponse(String xmlContent, int limit) {
        List<RetrievedEvidenceTopic> results = new ArrayList<>();
        if (xmlContent == null || xmlContent.trim().isEmpty()) {
            return results;
        }

        try {
            DocumentBuilderFactory dbf = DocumentBuilderFactory.newInstance();
            // Critical XXE defenses: Disable external entities and doctype declarations
            dbf.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
            dbf.setFeature("http://xml.org/sax/features/external-general-entities", false);
            dbf.setFeature("http://xml.org/sax/features/external-parameter-entities", false);
            dbf.setFeature(XMLConstants.FEATURE_SECURE_PROCESSING, true);
            dbf.setXIncludeAware(false);
            dbf.setExpandEntityReferences(false);

            DocumentBuilder builder = dbf.newDocumentBuilder();
            Document doc = builder.parse(new InputSource(new StringReader(xmlContent)));
            doc.getDocumentElement().normalize();

            NodeList documentNodes = doc.getElementsByTagName("document");
            for (int i = 0; i < documentNodes.getLength() && results.size() < limit; i++) {
                if (documentNodes.item(i) instanceof Element docElem) {
                    String canonicalUrl = docElem.getAttribute("url");

                    // Validate approved domain
                    if (!isApprovedUrl(canonicalUrl)) {
                        log.warn("Skipping MedlinePlus document with unapproved URL domain: {}", canonicalUrl);
                        continue;
                    }

                    String title = null;
                    String snippet = null;
                    String fullSummary = null;
                    String dateCreated = null;

                    NodeList contentNodes = docElem.getElementsByTagName("content");
                    for (int j = 0; j < contentNodes.getLength(); j++) {
                        if (contentNodes.item(j) instanceof Element contentElem) {
                            String name = contentElem.getAttribute("name");
                            String text = contentElem.getTextContent();
                            if (text != null) {
                                text = sanitizeXmlText(text);
                            }

                            if ("title".equalsIgnoreCase(name)) {
                                title = text;
                            } else if ("snippet".equalsIgnoreCase(name)) {
                                snippet = text;
                            } else if ("FullSummary".equalsIgnoreCase(name)) {
                                fullSummary = text;
                            } else if ("date_created".equalsIgnoreCase(name)) {
                                dateCreated = text;
                            }
                        }
                    }

                    if (title != null && !title.trim().isEmpty()) {
                        RetrievedEvidenceTopic topic = new RetrievedEvidenceTopic(
                                "MEDLINEPLUS",
                                title.trim(),
                                canonicalUrl,
                                "U.S. National Library of Medicine (NIH)",
                                snippet != null ? snippet.trim() : "",
                                fullSummary != null ? fullSummary.trim() : "",
                                dateCreated != null && !dateCreated.isBlank() ? dateCreated : "Documented NLM Topic",
                                EvidenceSourceType.LIVE_EXTERNAL
                        );
                        results.add(topic);
                    }
                }
            }
        } catch (Exception e) {
            log.error("XML parse error on MedlinePlus response: {}", e.getMessage());
        }

        return results;
    }

    private boolean isApprovedUrl(String url) {
        if (url == null || url.trim().isEmpty()) {
            return false;
        }
        try {
            java.net.URI uri = java.net.URI.create(url);
            String host = uri.getHost();
            if (host == null) {
                return false;
            }
            String lowerHost = host.toLowerCase();
            return APPROVED_DOMAINS.stream().anyMatch(d -> lowerHost.equals(d) || lowerHost.endsWith("." + d));
        } catch (Exception e) {
            return false;
        }
    }

    private String sanitizeXmlText(String input) {
        if (input == null) return null;
        // Strip HTML tags sometimes embedded in snippets (e.g. <span class="highlight">)
        return input.replaceAll("<[^>]*>", "").trim();
    }
}
