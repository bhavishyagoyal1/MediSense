package com.medisense.integration;

import com.medisense.model.RetrievedEvidenceTopic;
import java.util.List;

/**
 * Abstraction for authoritative external medical knowledge sources (e.g. MedlinePlus Web Service).
 */
public interface MedicalSourceClient {

    /**
     * Search authoritative health topics for matching clinical concepts.
     *
     * @param query the clinical symptom or condition term
     * @param maxResults maximum number of topic items to retrieve
     * @return list of retrieved authoritative evidence topics
     */
    List<RetrievedEvidenceTopic> searchHealthTopics(String query, int maxResults);

    /**
     * Checks if this source client is currently configured and operational.
     */
    boolean isAvailable();

    /**
     * Gets the human-readable provider name (e.g. "MedlinePlus Web Service").
     */
    String getProviderName();
}

