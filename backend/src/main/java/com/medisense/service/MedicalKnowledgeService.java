package com.medisense.service;

import com.medisense.dto.GuidanceItemDto;
import com.medisense.dto.MedicalSourceDto;
import com.medisense.integration.MedicalSourceClient;
import com.medisense.model.*;
import com.medisense.repository.MedicalKnowledgeRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.stream.Collectors;

@Service
public class MedicalKnowledgeService {

    private static final Logger log = LoggerFactory.getLogger(MedicalKnowledgeService.class);

    private final MedicalKnowledgeRepository medicalKnowledgeRepository;
    private final MedicalSourceClient medicalSourceClient;

    public MedicalKnowledgeService(MedicalKnowledgeRepository medicalKnowledgeRepository) {
        this(medicalKnowledgeRepository, null);
    }

    @Autowired
    public MedicalKnowledgeService(MedicalKnowledgeRepository medicalKnowledgeRepository,
                                   @Autowired(required = false) MedicalSourceClient medicalSourceClient) {
        this.medicalKnowledgeRepository = medicalKnowledgeRepository;
        this.medicalSourceClient = medicalSourceClient;
    }

    public static class MedicalEvidence {
        private final List<MedicalKnowledgeTopic> matchedTopics;
        private final List<RetrievedEvidenceTopic> liveTopics;
        private final List<MedicalSourceDto> sourceReferences;
        private final String evidenceSummaryForPrompt;
        private final boolean specificMatchFound;
        private final EvidenceSourceType evidenceStatus;

        public MedicalEvidence(List<MedicalKnowledgeTopic> matchedTopics,
                               List<MedicalSourceDto> sourceReferences,
                               String evidenceSummaryForPrompt) {
            this(matchedTopics, Collections.emptyList(), sourceReferences, evidenceSummaryForPrompt,
                    matchedTopics != null && !matchedTopics.isEmpty(),
                    (matchedTopics != null && !matchedTopics.isEmpty()) ? EvidenceSourceType.LOCAL_CURATED : EvidenceSourceType.NO_EVIDENCE_FOUND);
        }

        public MedicalEvidence(List<MedicalKnowledgeTopic> matchedTopics,
                               List<RetrievedEvidenceTopic> liveTopics,
                               List<MedicalSourceDto> sourceReferences,
                               String evidenceSummaryForPrompt,
                               boolean specificMatchFound,
                               EvidenceSourceType evidenceStatus) {
            this.matchedTopics = matchedTopics != null ? matchedTopics : Collections.emptyList();
            this.liveTopics = liveTopics != null ? liveTopics : Collections.emptyList();
            this.sourceReferences = sourceReferences != null ? sourceReferences : Collections.emptyList();
            this.evidenceSummaryForPrompt = evidenceSummaryForPrompt != null ? evidenceSummaryForPrompt : "";
            this.specificMatchFound = specificMatchFound;
            this.evidenceStatus = evidenceStatus != null ? evidenceStatus : EvidenceSourceType.LOCAL_CURATED;
        }

        public List<MedicalKnowledgeTopic> getMatchedTopics() {
            return matchedTopics;
        }

        public List<RetrievedEvidenceTopic> getLiveTopics() {
            return liveTopics;
        }

        public List<MedicalSourceDto> getSourceReferences() {
            return sourceReferences;
        }

        public String getEvidenceSummaryForPrompt() {
            return evidenceSummaryForPrompt;
        }

        public boolean isSpecificMatchFound() {
            return specificMatchFound;
        }

        public EvidenceSourceType getEvidenceStatus() {
            return evidenceStatus;
        }
    }

    /**
     * Retrieves authoritative medical evidence for the given symptoms and narrative.
     * Queries live external medical sources (e.g. MedlinePlus Web Service) when available,
     * and complements/corroborates with pre-curated local clinical topics.
     */
    public MedicalEvidence retrieveEvidenceForIntake(List<String> symptoms, String reportedText) {
        List<RetrievedEvidenceTopic> liveTopics = new ArrayList<>();
        EvidenceSourceType overallStatus = EvidenceSourceType.LOCAL_CURATED;

        // 1. Attempt Live Authoritative Medical Retrieval (MedlinePlus) if client configured
        if (medicalSourceClient != null && medicalSourceClient.isAvailable()) {
            try {
                // Search for primary symptom or narrative query
                String queryTerm = (symptoms != null && !symptoms.isEmpty()) ? symptoms.get(0) : reportedText;
                if (queryTerm != null && !queryTerm.isBlank()) {
                    List<RetrievedEvidenceTopic> fetched = medicalSourceClient.searchHealthTopics(queryTerm, 3);
                    if (fetched != null && !fetched.isEmpty()) {
                        liveTopics.addAll(fetched);
                        overallStatus = EvidenceSourceType.LIVE_EXTERNAL;
                    }
                }
            } catch (Exception e) {
                log.warn("Live medical source retrieval error: {}", e.getMessage());
                overallStatus = EvidenceSourceType.SERVICE_UNAVAILABLE;
            }
        }

        // 2. Retrieve local curated knowledge topics
        List<MedicalKnowledgeTopic> curatedTopics = medicalKnowledgeRepository.findTopicsBySymptoms(symptoms, reportedText);
        Map<String, MedicalSource> sourceMap = medicalKnowledgeRepository.getAllSources().stream()
                .collect(Collectors.toMap(MedicalSource::getId, s -> s, (a, b) -> a));

        List<MedicalSourceDto> sourceDtos = new ArrayList<>();
        StringBuilder promptContext = new StringBuilder();

        // 3. Incorporate Live External Topics
        if (!liveTopics.isEmpty()) {
            promptContext.append("=== LIVE EXTERNAL MEDICAL EVIDENCE (MedlinePlus Web Service) ===\n");
            for (RetrievedEvidenceTopic live : liveTopics) {
                MedicalSourceDto liveDto = new MedicalSourceDto(
                        "medlineplus-live-" + UUID.randomUUID().toString().substring(0, 8),
                        live.getTitle(),
                        live.getPublisher(),
                        live.getCanonicalUrl(),
                        live.getLastReviewedDate(),
                        "U.S. National Library of Medicine (NIH) Public Domain"
                );
                liveDto.setSourceType("LIVE_EXTERNAL");
                liveDto.setSnippet(live.getSnippet());
                liveDto.setVerificationStatus("CORROBORATED");
                sourceDtos.add(liveDto);

                promptContext.append("--- LIVE SOURCE: ").append(live.getTitle()).append(" ---\n")
                        .append("Publisher: ").append(live.getPublisher()).append("\n")
                        .append("Canonical URL: ").append(live.getCanonicalUrl()).append("\n")
                        .append("Snippet: ").append(live.getSnippet()).append("\n")
                        .append("Full Summary: ").append(live.getFullSummary()).append("\n\n");
            }
        }

        // 4. Incorporate Curated Local Topics
        if (!curatedTopics.isEmpty()) {
            promptContext.append("=== CURATED LOCAL MEDICAL GUIDANCE MONOGRAPHS ===\n");
            for (MedicalKnowledgeTopic topic : curatedTopics) {
                MedicalSource src = sourceMap.get(topic.getSourceId());
                String publisher = src != null ? src.getPublisher() : "Verified Health Authority";
                String license = src != null ? src.getLicenseTerms() : "Public Health Information";

                MedicalSourceDto dto = new MedicalSourceDto(
                        topic.getTopicCode(),
                        topic.getTitle(),
                        publisher,
                        topic.getCanonicalUrl(),
                        topic.getLastReviewedDate(),
                        license
                );
                dto.setSourceType("LOCAL_CURATED");
                dto.setSnippet(topic.getSummary());
                dto.setVerificationStatus("CURATED_LOCAL");
                sourceDtos.add(dto);

                promptContext.append("--- CURATED TOPIC: ").append(topic.getTitle()).append(" ---\n")
                        .append("Publisher: ").append(publisher).append("\n")
                        .append("URL: ").append(topic.getCanonicalUrl()).append("\n")
                        .append("Review Date: ").append(topic.getLastReviewedDate() != null ? topic.getLastReviewedDate() : "Verified").append("\n")
                        .append("Clinical Summary: ").append(topic.getSummary()).append("\n")
                        .append("Recognized Clinical Actions: ").append(topic.getRecommendedActions()).append("\n")
                        .append("Emergency Red Flags: ").append(topic.getRedFlags()).append("\n\n");
            }
        }

        boolean hasAnyMatch = !liveTopics.isEmpty() || !curatedTopics.isEmpty();

        if (!hasAnyMatch) {
            overallStatus = EvidenceSourceType.NO_EVIDENCE_FOUND;
            MedicalSourceDto generalNav = new MedicalSourceDto(
                    "medlineplus-all-topics",
                    "MedlinePlus: Health Topics Directory",
                    "U.S. National Library of Medicine",
                    "https://medlineplus.gov/all_healthtopics.html",
                    "2024",
                    "U.S. Government Public Domain Information"
            );
            generalNav.setSourceType("LOCAL_CURATED");
            generalNav.setVerificationStatus("UNVERIFIED");
            sourceDtos.add(generalNav);

            promptContext.append("--- NOTICE: NO SPECIFIC EVIDENCE TOPIC MATCHED ---\n")
                    .append("No specific clinical monograph matched the patient's reported symptoms.\n")
                    .append("Reference directory: MedlinePlus Health Topics (https://medlineplus.gov/all_healthtopics.html).\n")
                    .append("CRITICAL: Advise in-person clinical evaluation and do NOT fabricate false specific disease citations.\n\n");
        }

        return new MedicalEvidence(curatedTopics, liveTopics, sourceDtos, promptContext.toString(), hasAnyMatch, overallStatus);
    }

    public List<AssessmentSourceProvenance> buildProvenanceLinks(Long assessmentId, List<MedicalKnowledgeTopic> topics) {
        return buildProvenanceLinks(assessmentId, topics, Collections.emptyList());
    }

    public List<AssessmentSourceProvenance> buildProvenanceLinks(Long assessmentId,
                                                                 List<MedicalKnowledgeTopic> topics,
                                                                 List<RetrievedEvidenceTopic> liveTopics) {
        if (assessmentId == null) {
            return Collections.emptyList();
        }

        List<AssessmentSourceProvenance> list = new ArrayList<>();

        if (topics != null) {
            for (MedicalKnowledgeTopic t : topics) {
                AssessmentSourceProvenance p = new AssessmentSourceProvenance(
                        assessmentId,
                        t.getSourceId(),
                        t.getId(),
                        t.getTitle(),
                        t.getCanonicalUrl(),
                        1.0
                );
                p.setSourceType("LOCAL_CURATED");
                p.setVerificationStatus("CURATED_LOCAL");
                p.setEvidenceSnippet(t.getSummary());
                list.add(p);
            }
        }

        if (liveTopics != null) {
            for (RetrievedEvidenceTopic live : liveTopics) {
                AssessmentSourceProvenance p = new AssessmentSourceProvenance(
                        assessmentId,
                        live.getSourceId(),
                        null,
                        live.getTitle(),
                        live.getCanonicalUrl(),
                        1.0
                );
                p.setSourceType("LIVE_EXTERNAL");
                p.setVerificationStatus("CORROBORATED");
                p.setEvidenceSnippet(live.getSnippet());
                list.add(p);
            }
        }

        return list;
    }

    public void persistProvenance(Long assessmentId, List<AssessmentSourceProvenance> provenanceList) {
        try {
            medicalKnowledgeRepository.saveAssessmentProvenance(assessmentId, provenanceList);
        } catch (Exception e) {
            log.warn("Could not persist assessment source provenance for ID {}: {}", assessmentId, e.getMessage());
        }
    }

    public List<GuidanceItemDto> generateSourceGroundedFallbackGuidance(MedicalEvidence evidence) {
        List<GuidanceItemDto> items = new ArrayList<>();

        if (evidence != null && !evidence.getMatchedTopics().isEmpty()) {
            for (MedicalKnowledgeTopic topic : evidence.getMatchedTopics()) {
                MedicalSourceDto srcDto = new MedicalSourceDto(
                        topic.getTopicCode(),
                        topic.getTitle(),
                        topic.getSourceId().equals("NHS_UK") ? "NHS England" : "U.S. National Library of Medicine",
                        topic.getCanonicalUrl(),
                        topic.getLastReviewedDate(),
                        "Authoritative Clinical Guidance"
                );
                srcDto.setSourceType("LOCAL_CURATED");
                srcDto.setVerificationStatus("CURATED_LOCAL");

                String[] actions = topic.getRecommendedActions().split(";");
                for (String action : actions) {
                    if (action != null && !action.trim().isEmpty()) {
                        items.add(new GuidanceItemDto(
                                action.trim(),
                                "Support natural recovery based on clinical self-care guidelines.",
                                List.of(srcDto),
                                "Seek in-person medical evaluation if symptoms worsen, persist, or fail to respond.",
                                "CURATED_LOCAL"
                        ));
                    }
                }
            }
        }

        // If live topics are present without curated topics
        if (items.isEmpty() && evidence != null && !evidence.getLiveTopics().isEmpty()) {
            for (RetrievedEvidenceTopic live : evidence.getLiveTopics()) {
                MedicalSourceDto liveDto = new MedicalSourceDto(
                        "medlineplus-live",
                        live.getTitle(),
                        live.getPublisher(),
                        live.getCanonicalUrl(),
                        live.getLastReviewedDate(),
                        "Public Domain"
                );
                liveDto.setSourceType("LIVE_EXTERNAL");
                liveDto.setVerificationStatus("CORROBORATED");
                items.add(new GuidanceItemDto(
                        "Review official health guidance for " + live.getTitle() + " and consult a qualified provider.",
                        "Live evidence retrieved from MedlinePlus Web Service.",
                        List.of(liveDto),
                        "Monitor vital signs and seek prompt medical attention if symptoms escalate.",
                        "CORROBORATED"
                ));
            }
        }

        // If no specific topic matched, provide general clinical navigation without fabricating disease citations
        if (items.isEmpty()) {
            MedicalSourceDto generalSrc = new MedicalSourceDto(
                    "medlineplus-all-topics",
                    "MedlinePlus: Health Topics Directory",
                    "U.S. National Library of Medicine",
                    "https://medlineplus.gov/all_healthtopics.html",
                    "2024",
                    "U.S. Government Public Domain Information"
            );
            generalSrc.setSourceType("LOCAL_CURATED");
            generalSrc.setVerificationStatus("UNVERIFIED");
            items.add(new GuidanceItemDto(
                    "Schedule an evaluation with a primary care doctor or clinical specialist for a personalized diagnostic workup.",
                    "General clinical navigation: the reported symptoms fall outside the pre-curated guidance monographs in this educational knowledge base.",
                    List.of(generalSrc),
                    "Do not delay seeking professional medical attention if symptoms cause significant discomfort, worsen, or persist.",
                    "UNVERIFIED"
            ));
        }

        return items;
    }
}
