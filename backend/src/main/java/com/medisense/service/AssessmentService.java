package com.medisense.service;

import com.medisense.dto.*;
import com.medisense.exception.InvalidRequestException;
import com.medisense.exception.ResourceNotFoundException;
import com.medisense.model.*;
import com.medisense.repository.AssessmentRepository;
import com.medisense.repository.MedicalKnowledgeRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class AssessmentService {

    private static final Logger log = LoggerFactory.getLogger(AssessmentService.class);

    private final AssessmentRepository assessmentRepository;
    private final TriageEngine triageEngine;
    private final GuidanceService guidanceService;
    private final MedicalKnowledgeService medicalKnowledgeService;
    private final GeminiAssessmentService geminiAssessmentService;
    private final MedicalKnowledgeRepository medicalKnowledgeRepository;
    private final AuditService auditService;
    private final SecureRandom random = new SecureRandom();

    public AssessmentService(AssessmentRepository assessmentRepository,
                             TriageEngine triageEngine,
                             GuidanceService guidanceService,
                             MedicalKnowledgeService medicalKnowledgeService,
                             GeminiAssessmentService geminiAssessmentService,
                             MedicalKnowledgeRepository medicalKnowledgeRepository,
                             AuditService auditService) {
        this.assessmentRepository = assessmentRepository;
        this.triageEngine = triageEngine;
        this.guidanceService = guidanceService;
        this.medicalKnowledgeService = medicalKnowledgeService;
        this.geminiAssessmentService = geminiAssessmentService;
        this.medicalKnowledgeRepository = medicalKnowledgeRepository;
        this.auditService = auditService;
    }

    @Transactional
    public AssessmentResponseDto createAssessment(AssessmentRequestDto request, String clientIp) {
        long startTime = System.currentTimeMillis();

        if (!request.hasAnyInput()) {
            throw new InvalidRequestException("Please describe how you are feeling or select at least one symptom to continue.");
        }

        // 1. Persist Normalized Patient Record
        Patient patient = new Patient();
        patient.setExternalId("PT-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase());
        boolean isAnon = request.isAnonymous() || request.getPatientName() == null || request.getPatientName().trim().isEmpty();
        patient.setAnonymous(isAnon);
        patient.setDisplayName(isAnon ? null : request.getPatientName().trim());
        Long patientId = assessmentRepository.savePatient(patient);

        // 2. Build Patient Context Snapshot
        AssessmentPatientContext patientContext = new AssessmentPatientContext();
        patientContext.setPatientId(patientId);
        patientContext.setAge(request.getAge() != null ? request.getAge() : 30);
        patientContext.setAgeUnit(request.getAgeUnit() != null ? request.getAgeUnit() : "YEARS");
        patientContext.setBiologicalSex(request.getBiologicalSex());
        patientContext.setPregnancyStatus(request.getPregnancyStatus());
        patientContext.setMedicalConditions(request.getMedicalConditions());
        patientContext.setCurrentMedications(request.getCurrentMedications());
        patientContext.getAllergies();
        patientContext.setAllergies(request.getAllergies());
        patientContext.setImmuneCompromised(request.getImmuneCompromised());
        patientContext.setPreviousEpisodes(request.getPreviousEpisodes());
        patientContext.setTemperatureCelsius(request.getTemperatureInCelsius());
        patientContext.setHeartRateBpm(request.getHeartRate());
        patientContext.setBloodPressure(request.getBloodPressure());
        patientContext.setBodyArea(request.getBodyArea());
        patientContext.setSymptomTrend(request.getSymptomTrend());
        patientContext.setAiConsentGiven(request.isConsentForAiProcessing());

        // 3. Generate unique server reference ID
        String dateStr = LocalDate.now().format(DateTimeFormatter.BASIC_ISO_DATE);
        String refCode = generateRandomAlphaNumeric(5);
        String referenceId = "MS-" + dateStr + "-" + refCode;

        // 4. Evaluate clinical triage rules FIRST and INDEPENDENTLY of AI
        // Physiological emergency warning signs unconditionally override AI outputs
        TriageDto triage = triageEngine.evaluate(
                request.getReportedText(),
                request.getSymptoms(),
                request.getOnsetDuration(),
                request.getSeverity(),
                patientContext
        );

        // 5. Retrieve authoritative evidence (Live MedlinePlus + Curated Local KB)
        MedicalKnowledgeService.MedicalEvidence evidence = medicalKnowledgeService.retrieveEvidenceForIntake(
                request.getSymptoms(), request.getReportedText()
        );

        // 6. Determine emergency status FIRST
        boolean isEmergency = triage.isEmergency();

        // 7. Invoke Gemini API with retrieved medical evidence
        // CRITICAL SAFETY INVARIANT: If emergency detected, bypass external AI with 0ms delay.
        // Also: If patient declined AI consent, bypass external AI and use source-grounded clinical knowledge.
        GeminiAssessmentService.GeminiAssessmentResult aiResult;
        if (isEmergency) {
            aiResult = GeminiAssessmentService.GeminiAssessmentResult.emergencyBypassed(geminiAssessmentService.getModelName());
        } else if (!request.isConsentForAiProcessing()) {
            aiResult = new GeminiAssessmentService.GeminiAssessmentResult(
                    false, "AI_CONSENT_DECLINED", "curated-knowledge-engine",
                    "Patient elected not to send clinical data to external AI. Curated medical knowledge active.",
                    Collections.emptyList(), Collections.emptyList(), Collections.emptyList(),
                    triage.getLevel() == TriageLevel.HIGH_URGENT ? "URGENT_CARE" :
                            triage.getLevel() == TriageLevel.MODERATE ? "PRIMARY_CARE" : "SELF_CARE",
                    "Patient declined optional third-party AI processing. Clinical guidance grounded in authoritative sources.",
                    new AiAssessmentMetadata(null, "curated-knowledge-engine", "CONSENT_DECLINED", 0, 0, 0L, null, "User opted out of AI processing"),
                    "Patient declined AI consent"
            );
        } else {
            aiResult = geminiAssessmentService.evaluateAssessment(
                    request.getReportedText(),
                    request.getSymptoms(),
                    request.getOnsetDuration(),
                    request.getSeverity(),
                    evidence,
                    patientContext
            );
        }

        // 8. Synthesize Assessment State & Guidance
        String finalAssessmentStatus;
        String recommendedCareLevel;
        List<PossibleConditionDto> possibleConditions = new ArrayList<>();
        List<GuidanceItemDto> guidanceItems = new ArrayList<>();
        List<String> redFlags = new ArrayList<>();
        String limitations;

        if (isEmergency) {
            finalAssessmentStatus = "EMERGENCY_OVERRIDE";
            recommendedCareLevel = "EMERGENCY";
            limitations = "Immediate physiological emergency warning signs detected. Emergency clinical guidance prioritised.";

            MedicalSourceDto emergencySource = evidence.getSourceReferences().stream()
                    .filter(s -> s.getUrl().contains("chestpain") || s.getUrl().contains("shortness-of-breath") || s.getUrl().contains("fever"))
                    .findFirst()
                    .orElse(evidence.getSourceReferences().isEmpty() ? null : evidence.getSourceReferences().get(0));

            guidanceItems.add(new GuidanceItemDto(
                    "Seek immediate emergency medical care: dial 112 / 911 or proceed to the nearest emergency department right away.",
                    "Immediate life-saving clinical evaluation for acute physiological warning signs.",
                    emergencySource != null ? List.of(emergencySource) : Collections.emptyList(),
                    "Do not wait to see if symptoms improve. Do not drive yourself; request emergency ambulance transport.",
                    "CORROBORATED"
            ));
            guidanceItems.add(new GuidanceItemDto(
                    "Rest in a comfortable, upright seated position to ease airway strain while emergency help is on the way.",
                    "Reduces myocardial oxygen demand and optimizes respiratory mechanics.",
                    emergencySource != null ? List.of(emergencySource) : Collections.emptyList(),
                    "Avoid any physical exertion or sudden movement.",
                    "CORROBORATED"
            ));

            redFlags.add("Immediate emergency red flag detected (" + triage.getExplanation() + ")");

        } else if (aiResult.isSuccess()) {
            finalAssessmentStatus = "COMPLETED";
            recommendedCareLevel = aiResult.getRecommendedCareLevel() != null ? aiResult.getRecommendedCareLevel() : "PRIMARY_CARE";
            possibleConditions.addAll(aiResult.getPossibleConditions());
            guidanceItems.addAll(aiResult.getGuidance());
            redFlags.addAll(aiResult.getRedFlags());
            limitations = aiResult.getLimitations();

        } else {
            finalAssessmentStatus = aiResult.getStatus(); // PREDICTION_UNAVAILABLE, AI_CONSENT_DECLINED, TIMEOUT, etc.
            recommendedCareLevel = triage.getLevel() == TriageLevel.HIGH_URGENT ? "URGENT_CARE" :
                    triage.getLevel() == TriageLevel.MODERATE ? "PRIMARY_CARE" : "SELF_CARE";
            limitations = "AI processing unavailable (" + aiResult.getStatus() + "). Curated medical knowledge active.";

            guidanceItems.addAll(medicalKnowledgeService.generateSourceGroundedFallbackGuidance(evidence));

            for (MedicalKnowledgeTopic topic : evidence.getMatchedTopics()) {
                if (topic.getRedFlags() != null && !topic.getRedFlags().isEmpty()) {
                    for (String rf : topic.getRedFlags().split(";")) {
                        if (!rf.trim().isEmpty()) {
                            redFlags.add(rf.trim() + " (" + topic.getTitle() + ")");
                        }
                    }
                }
            }
        }

        // 9. Build and persist assessment entity
        Assessment assessment = new Assessment();
        assessment.setReferenceId(referenceId);
        assessment.setReportedText(request.getReportedText());
        assessment.setOnsetDuration(request.getOnsetDuration() != null ? request.getOnsetDuration() : "1–3 days");
        assessment.setSeverity(request.getSeverity() != null ? request.getSeverity() : "Moderate");
        assessment.setTriageLevel(triage.getLevel());
        assessment.setTriageExplanation(triage.getExplanation());
        assessment.setPredictionStatus(aiResult.isSuccess() ? PredictionStatus.PREDICTED : PredictionStatus.PREDICTION_UNAVAILABLE);

        if (!possibleConditions.isEmpty()) {
            assessment.setPossibleCondition(possibleConditions.get(0).getName());
        }
        assessment.setModelConfidence(null); // No fabricated percentages
        assessment.setModelVersion(aiResult.getModelName());
        assessment.setAiStatus(finalAssessmentStatus);
        assessment.setAiModelName(aiResult.getModelName());
        assessment.setRecommendedCareLevel(recommendedCareLevel);
        assessment.setAiLimitations(limitations);
        assessment.setPatientId(patientId);
        assessment.setEvidenceStatus(evidence.getEvidenceStatus().name());

        Long savedId = assessmentRepository.saveAssessment(assessment);
        assessment.setId(savedId);

        // 10. Persist immutable patient context snapshot
        patientContext.setAssessmentId(savedId);
        assessmentRepository.savePatientContext(patientContext);
        assessment.setPatientContext(patientContext);

        // 11. Persist structured symptoms
        List<AssessmentSymptom> symptoms = new ArrayList<>();
        if (request.getSymptoms() != null) {
            for (String s : request.getSymptoms()) {
                if (s != null && !s.trim().isEmpty()) {
                    symptoms.add(new AssessmentSymptom(savedId, null, s.trim()));
                }
            }
        }
        assessmentRepository.saveSymptoms(savedId, symptoms);

        // 12. Persist structured guidance with source links and verification status
        List<AssessmentGuidance> guidanceEntities = new ArrayList<>();
        int order = 1;
        for (GuidanceItemDto item : guidanceItems) {
            String srcTitle = !item.getSupportingSources().isEmpty() ? item.getSupportingSources().get(0).getTitle() : null;
            String srcUrl = !item.getSupportingSources().isEmpty() ? item.getSupportingSources().get(0).getUrl() : null;
            AssessmentGuidance g = new AssessmentGuidance(
                    savedId,
                    isEmergency ? "WHEN_TO_SEEK_CARE" : "WHAT_YOU_CAN_DO",
                    item.getRecommendation(),
                    order++,
                    srcTitle,
                    srcUrl,
                    item.getPurpose(),
                    item.getWarningOrLimitation()
            );
            g.setVerificationStatus(item.getVerificationStatus());
            guidanceEntities.add(g);
        }
        assessmentRepository.saveGuidance(savedId, guidanceEntities);

        // 13. Persist source provenance links
        List<AssessmentSourceProvenance> provenanceLinks = medicalKnowledgeService.buildProvenanceLinks(
                savedId, evidence.getMatchedTopics(), evidence.getLiveTopics()
        );
        medicalKnowledgeService.persistProvenance(savedId, provenanceLinks);

        // 14. Persist AI telemetry metadata
        if (aiResult.getMetadata() != null) {
            aiResult.getMetadata().setAssessmentId(savedId);
            try {
                medicalKnowledgeRepository.saveAiMetadata(aiResult.getMetadata());
            } catch (Exception e) {
                log.warn("Could not save AI metadata for assessment ID {}: {}", savedId, e.getMessage());
            }
        }

        // 15. Record privacy-safe audit event
        long duration = System.currentTimeMillis() - startTime;
        auditService.logEvent(referenceId, "ASSESSMENT_CREATED", "SUCCESS", duration, null, clientIp);

        // 16. Build and return typed response DTO
        return buildResponseDto(assessment, triage, symptoms, guidanceItems, redFlags, possibleConditions,
                evidence.getSourceReferences(), patientContext, patient);
    }

    public AssessmentResponseDto getAssessmentById(Long id) {
        Assessment assessment = assessmentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Assessment with ID " + id + " was not found."));

        return hydrateAssessmentResponse(assessment);
    }

    public AssessmentResponseDto getAssessmentByReferenceId(String referenceId) {
        Assessment assessment = assessmentRepository.findByReferenceId(referenceId)
                .orElseThrow(() -> new ResourceNotFoundException("Assessment with reference ID " + referenceId + " was not found."));

        return hydrateAssessmentResponse(assessment);
    }

    public List<AssessmentResponseDto> getAssessments(int page, int size) {
        int limit = Math.max(1, Math.min(size, 50));
        int offset = Math.max(0, page) * limit;
        List<Assessment> list = assessmentRepository.findAll(offset, limit);
        return list.stream().map(this::hydrateAssessmentResponse).collect(Collectors.toList());
    }

    private AssessmentResponseDto hydrateAssessmentResponse(Assessment a) {
        TriageDto triage = new TriageDto(
                a.getTriageLevel(),
                a.getTriageLevel() != null ? a.getTriageLevel().getDefaultTitle() : "Triage Assessment",
                a.getTriageExplanation(),
                a.getTriageLevel() == TriageLevel.EMERGENCY
        );

        // Retrieve provenance
        List<AssessmentSourceProvenance> provenance = medicalKnowledgeRepository.getProvenanceByAssessmentId(a.getId());
        List<MedicalSourceDto> sourceDtos = new ArrayList<>();
        for (AssessmentSourceProvenance p : provenance) {
            MedicalSourceDto sDto = new MedicalSourceDto(
                    p.getSourceId(),
                    p.getTopicTitle(),
                    p.getSourceId().equals("NHS_UK") ? "NHS England" : "U.S. National Library of Medicine",
                    p.getTopicUrl(),
                    "Verified Review",
                    "Authoritative Public Source"
            );
            sDto.setSourceType(p.getSourceType() != null ? p.getSourceType() : "LOCAL_CURATED");
            sDto.setVerificationStatus(p.getVerificationStatus() != null ? p.getVerificationStatus() : "CURATED_LOCAL");
            sDto.setSnippet(p.getEvidenceSnippet());
            sourceDtos.add(sDto);
        }

        // Convert stored guidance to GuidanceItemDto
        List<GuidanceItemDto> guidanceItems = new ArrayList<>();
        List<String> whatYouCanDo = new ArrayList<>();
        List<String> whenToSeekCare = new ArrayList<>();

        for (AssessmentGuidance g : a.getGuidance()) {
            List<MedicalSourceDto> itemSources = new ArrayList<>();
            if (g.getSupportingSourceUrl() != null) {
                MedicalSourceDto srcDto = new MedicalSourceDto(
                        "src",
                        g.getSupportingSourceTitle() != null ? g.getSupportingSourceTitle() : "Verified Health Source",
                        "Health Authority",
                        g.getSupportingSourceUrl(),
                        "Verified",
                        "Clinical Guidance"
                );
                srcDto.setVerificationStatus(g.getVerificationStatus());
                itemSources.add(srcDto);
            }

            GuidanceItemDto gDto = new GuidanceItemDto(
                    g.getGuidanceText(),
                    g.getPurpose(),
                    itemSources,
                    g.getWarningOrLimitation(),
                    g.getVerificationStatus() != null ? g.getVerificationStatus() : "CURATED_LOCAL"
            );
            guidanceItems.add(gDto);

            if ("WHEN_TO_SEEK_CARE".equalsIgnoreCase(g.getGuidanceType())) {
                whenToSeekCare.add(g.getGuidanceText());
            } else {
                whatYouCanDo.add(g.getGuidanceText());
            }
        }

        if (sourceDtos.isEmpty()) {
            Set<String> seenUrls = new HashSet<>();
            for (GuidanceItemDto item : guidanceItems) {
                for (MedicalSourceDto s : item.getSupportingSources()) {
                    if (s.getUrl() != null && seenUrls.add(s.getUrl())) {
                        sourceDtos.add(s);
                    }
                }
            }
        }

        List<PossibleConditionDto> conditions = new ArrayList<>();
        if (a.getPossibleCondition() != null && !a.getPossibleCondition().isEmpty()) {
            conditions.add(new PossibleConditionDto(
                    a.getPossibleCondition(),
                    "POSSIBLE",
                    "Pattern correlation with reported symptoms.",
                    sourceDtos.stream().map(MedicalSourceDto::getTitle).collect(Collectors.toList())
            ));
        }

        List<String> symptoms = a.getSymptoms().stream()
                .map(AssessmentSymptom::getSymptomName)
                .collect(Collectors.toList());

        AssessmentResponseDto dto = new AssessmentResponseDto();
        dto.setId(a.getId());
        dto.setReferenceId(a.getReferenceId());
        dto.setReportedText(a.getReportedText());
        dto.setOnsetDuration(a.getOnsetDuration());
        dto.setSeverity(a.getSeverity());
        dto.setPredictionStatus(a.getPredictionStatus());
        dto.setPossibleCondition(a.getPossibleCondition());
        dto.setModelConfidence(a.getModelConfidence());
        dto.setModelVersion(a.getModelVersion());
        dto.setTriage(triage);
        dto.setSymptoms(symptoms);
        dto.setWhatYouCanDo(whatYouCanDo);
        dto.setWhenToSeekCare(whenToSeekCare);
        dto.setCreatedAt(a.getCreatedAt());

        dto.setAssessmentStatus(a.getAiStatus() != null ? a.getAiStatus() : "COMPLETED");
        dto.setPossibleConditions(conditions);
        dto.setGuidance(guidanceItems);
        dto.setRecommendedCareLevel(a.getRecommendedCareLevel());
        dto.setLimitations(a.getAiLimitations());
        dto.setSources(sourceDtos);
        dto.setModelName(a.getAiModelName());
        dto.setEvidenceStatus(a.getEvidenceStatus() != null ? a.getEvidenceStatus() : "LOCAL_CURATED");
        dto.setGeneratedAt(a.getCreatedAt());

        // Hydrate patient context snapshot if present
        if (a.getPatientContext() != null) {
            Patient patient = a.getPatientId() != null
                    ? assessmentRepository.findPatientById(a.getPatientId()).orElse(null)
                    : null;
            PatientContextDto pDto = toPatientContextDto(a.getPatientContext(), patient);
            dto.setPatientContext(pDto);
        }

        return dto;
    }

    private AssessmentResponseDto buildResponseDto(Assessment a, TriageDto triage,
                                                   List<AssessmentSymptom> symptoms,
                                                   List<GuidanceItemDto> guidanceItems,
                                                   List<String> redFlags,
                                                   List<PossibleConditionDto> possibleConditions,
                                                   List<MedicalSourceDto> sources,
                                                   AssessmentPatientContext patientContext,
                                                   Patient patient) {
        AssessmentResponseDto dto = new AssessmentResponseDto();
        dto.setId(a.getId());
        dto.setReferenceId(a.getReferenceId());
        dto.setReportedText(a.getReportedText());
        dto.setOnsetDuration(a.getOnsetDuration());
        dto.setSeverity(a.getSeverity());
        dto.setPredictionStatus(a.getPredictionStatus());
        dto.setPossibleCondition(a.getPossibleCondition());
        dto.setModelConfidence(a.getModelConfidence());
        dto.setModelVersion(a.getModelVersion());
        dto.setTriage(triage);
        dto.setCreatedAt(a.getCreatedAt());

        if (symptoms != null) {
            dto.setSymptoms(symptoms.stream().map(AssessmentSymptom::getSymptomName).collect(Collectors.toList()));
        }

        List<String> whatYouCanDo = new ArrayList<>();
        List<String> whenToSeekCare = new ArrayList<>();
        for (GuidanceItemDto item : guidanceItems) {
            whatYouCanDo.add(item.getRecommendation());
        }
        for (String rf : redFlags) {
            whenToSeekCare.add(rf);
        }
        dto.setWhatYouCanDo(whatYouCanDo);
        dto.setWhenToSeekCare(whenToSeekCare);

        dto.setAssessmentStatus(a.getAiStatus());
        dto.setPossibleConditions(possibleConditions);
        dto.setGuidance(guidanceItems);
        dto.setRedFlags(redFlags);
        dto.setRecommendedCareLevel(a.getRecommendedCareLevel());
        dto.setLimitations(a.getAiLimitations());
        dto.setSources(sources);
        dto.setModelName(a.getAiModelName());
        dto.setEvidenceStatus(a.getEvidenceStatus());
        dto.setGeneratedAt(a.getCreatedAt());

        if (patientContext != null) {
            dto.setPatientContext(toPatientContextDto(patientContext, patient));
        }

        return dto;
    }

    private PatientContextDto toPatientContextDto(AssessmentPatientContext ctx, Patient patient) {
        PatientContextDto pDto = new PatientContextDto();
        if (patient != null) {
            pDto.setDisplayName(patient.isAnonymous() ? "Anonymous" : patient.getDisplayName());
            pDto.setAnonymous(patient.isAnonymous());
        } else {
            pDto.setDisplayName("Patient");
            pDto.setAnonymous(true);
        }
        pDto.setAge(ctx.getAge());
        pDto.setAgeUnit(ctx.getAgeUnit());
        pDto.setBiologicalSex(ctx.getBiologicalSex());
        pDto.setPregnancyStatus(ctx.getPregnancyStatus());
        pDto.setMedicalConditions(ctx.getMedicalConditions());
        pDto.setCurrentMedications(ctx.getCurrentMedications());
        pDto.setAllergies(ctx.getAllergies());
        pDto.setImmuneCompromised(ctx.getImmuneCompromised());
        pDto.setPreviousEpisodes(ctx.getPreviousEpisodes());
        pDto.setTemperatureCelsius(ctx.getTemperatureCelsius());
        pDto.setHeartRateBpm(ctx.getHeartRateBpm());
        pDto.setBloodPressure(ctx.getBloodPressure());
        pDto.setBodyArea(ctx.getBodyArea());
        pDto.setSymptomTrend(ctx.getSymptomTrend());
        pDto.setAiConsentGiven(ctx.isAiConsentGiven());
        return pDto;
    }

    private String generateRandomAlphaNumeric(int length) {
        String chars = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
        StringBuilder sb = new StringBuilder(length);
        for (int i = 0; i < length; i++) {
            sb.append(chars.charAt(random.nextInt(chars.length())));
        }
        return sb.toString();
    }
}
