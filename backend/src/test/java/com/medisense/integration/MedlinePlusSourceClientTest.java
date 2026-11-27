package com.medisense.integration;

import com.medisense.model.EvidenceSourceType;
import com.medisense.model.RetrievedEvidenceTopic;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestTemplate;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class MedlinePlusSourceClientTest {

    @Mock
    private RestTemplate restTemplate;

    private MedlinePlusSourceClient client;

    private static final String VALID_NLM_XML = """
            <?xml version="1.0" encoding="UTF-8"?>
            <nlmSearchResult>
              <list count="1">
                <document url="https://medlineplus.gov/fever.html">
                  <content name="title">Fever Overview</content>
                  <content name="snippet">A fever is a body temperature that is higher than normal.</content>
                  <content name="FullSummary">A fever is a temporary increase in body temperature, often due to an illness.</content>
                  <content name="date_created">2024-02-15</content>
                </document>
              </list>
            </nlmSearchResult>
            """;

    private static final String UNAPPROVED_DOMAIN_XML = """
            <?xml version="1.0" encoding="UTF-8"?>
            <nlmSearchResult>
              <list count="1">
                <document url="https://unverified-health-blog.com/fever.html">
                  <content name="title">Fever Tips</content>
                  <content name="snippet">Drink special tea.</content>
                </document>
              </list>
            </nlmSearchResult>
            """;

    private static final String XXE_ATTACK_XML = """
            <?xml version="1.0" encoding="UTF-8"?>
            <!DOCTYPE test [
              <!ENTITY xxe SYSTEM "file:///etc/passwd">
            ]>
            <nlmSearchResult>
              <list count="1">
                <document url="https://medlineplus.gov/fever.html">
                  <content name="title">&xxe;</content>
                  <content name="snippet">Safe snippet</content>
                </document>
              </list>
            </nlmSearchResult>
            """;

    @BeforeEach
    void setUp() {
        client = new MedlinePlusSourceClient(restTemplate, "https://wsearch.nlm.nih.gov/ws/query", 3000);
    }

    @Test
    @DisplayName("Should successfully parse valid NLM search XML and map fields")
    void shouldParseValidNlmXml() {
        List<RetrievedEvidenceTopic> topics = client.parseXmlResponse(VALID_NLM_XML, 5);

        assertNotNull(topics);
        assertEquals(1, topics.size());
        RetrievedEvidenceTopic topic = topics.get(0);
        assertEquals("Fever Overview", topic.getTitle());
        assertEquals("https://medlineplus.gov/fever.html", topic.getCanonicalUrl());
        assertEquals("A fever is a body temperature that is higher than normal.", topic.getSnippet());
        assertEquals("2024-02-15", topic.getLastReviewedDate());
        assertEquals(EvidenceSourceType.LIVE_EXTERNAL, topic.getSourceType());
    }

    @Test
    @DisplayName("Should reject and exclude search results pointing to unapproved domains")
    void shouldExcludeUnapprovedDomains() {
        List<RetrievedEvidenceTopic> topics = client.parseXmlResponse(UNAPPROVED_DOMAIN_XML, 5);

        assertNotNull(topics);
        assertTrue(topics.isEmpty(), "Unapproved domain URL must be filtered out for safety");
    }

    @Test
    @DisplayName("Should safely reject XML containing DOCTYPE declarations to prevent XXE attacks")
    void shouldPreventXxeAttacks() {
        // XXE-safe parser with disallow-doctype-decl should prevent entity expansion and return empty
        List<RetrievedEvidenceTopic> topics = client.parseXmlResponse(XXE_ATTACK_XML, 5);

        assertNotNull(topics);
        assertTrue(topics.isEmpty(), "DOCTYPE with entity declarations must be rejected by XXE controls");
    }

    @Test
    @DisplayName("Should handle network timeout gracefully by returning empty list without throwing")
    void shouldHandleNetworkTimeoutGracefully() {
        when(restTemplate.exchange(anyString(), eq(HttpMethod.GET), any(), eq(String.class)))
                .thenThrow(new ResourceAccessException("Connection timed out"));

        List<RetrievedEvidenceTopic> results = client.searchHealthTopics("fever", 3);

        assertNotNull(results);
        assertTrue(results.isEmpty());
    }

    @Test
    @DisplayName("Should cache query results to avoid redundant network calls")
    void shouldCacheQueryResults() {
        ResponseEntity<String> response = new ResponseEntity<>(VALID_NLM_XML, HttpStatus.OK);
        when(restTemplate.exchange(anyString(), eq(HttpMethod.GET), any(), eq(String.class)))
                .thenReturn(response);

        // First call - triggers HTTP exchange
        List<RetrievedEvidenceTopic> firstCall = client.searchHealthTopics("fever", 5);
        assertEquals(1, firstCall.size());

        // Second call with same parameters - should serve from cache
        List<RetrievedEvidenceTopic> secondCall = client.searchHealthTopics("fever", 5);
        assertEquals(1, secondCall.size());

        // Verify HTTP exchange was called only ONCE
        verify(restTemplate, times(1)).exchange(anyString(), eq(HttpMethod.GET), any(), eq(String.class));
    }
}

