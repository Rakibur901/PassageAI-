package com.PassageAI.backend.service;

import com.PassageAI.backend.dto.AiDocumentRequest;
import com.PassageAI.backend.dto.AiDocumentReviewRequest;
import com.PassageAI.backend.dto.AiDocumentReviewResponse;
import com.PassageAI.backend.dto.ColdEmailRequest;
import com.PassageAI.backend.dto.ColdEmailResponse;
import com.PassageAI.backend.dto.GenerateDocumentRequest;
import com.PassageAI.backend.dto.GeneratedDocumentResponse;
import com.PassageAI.backend.dto.PageResponse;
import com.PassageAI.backend.dto.ReviewDocumentRequest;
import com.PassageAI.backend.dto.UpdateGeneratedDocumentRequest;
import com.PassageAI.backend.entity.ApplicantProfile;
import com.PassageAI.backend.entity.Application;
import com.PassageAI.backend.entity.Education;
import com.PassageAI.backend.entity.GeneratedDocType;
import com.PassageAI.backend.entity.GeneratedDocument;
import com.PassageAI.backend.entity.GenerationStatus;
import com.PassageAI.backend.entity.LanguageTest;
import com.PassageAI.backend.entity.StandardizedTest;
import com.PassageAI.backend.entity.WorkExperience;
import com.PassageAI.backend.exception.ApiException;
import com.PassageAI.backend.exception.ResourceNotFoundException;
import com.PassageAI.backend.repository.ApplicantProfileRepository;
import com.PassageAI.backend.repository.ApplicationRepository;
import com.PassageAI.backend.repository.GeneratedDocumentRepository;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionOperations;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

/**
 * AI document generation and version history (F11). The backend decides which
 * profile fields go to the Python AI service, stores the exact snapshot and
 * keeps every version. Requests and profile data are never logged.
 */
@Service
public class DocumentGenerationService {

    private final GeneratedDocumentRepository documentRepository;
    private final ApplicantProfileRepository profileRepository;
    private final ApplicationRepository applicationRepository;
    private final AiClientService aiClientService;
    private final AiQuotaService aiQuotaService;
    private final TransactionOperations transactions;
    private final Clock clock;
    private final ObjectMapper objectMapper = new ObjectMapper();

    @org.springframework.beans.factory.annotation.Autowired
    public DocumentGenerationService(GeneratedDocumentRepository documentRepository,
                                     ApplicantProfileRepository profileRepository,
                                     ApplicationRepository applicationRepository,
                                     AiClientService aiClientService,
                                     AiQuotaService aiQuotaService,
                                     TransactionOperations transactions,
                                     Clock clock) {
        this.documentRepository = documentRepository;
        this.profileRepository = profileRepository;
        this.applicationRepository = applicationRepository;
        this.aiClientService = aiClientService;
        this.aiQuotaService = aiQuotaService;
        this.transactions = transactions;
        this.clock = clock;
    }

    public DocumentGenerationService(GeneratedDocumentRepository documentRepository,
                                     ApplicantProfileRepository profileRepository,
                                     ApplicationRepository applicationRepository,
                                     AiClientService aiClientService,
                                     TransactionOperations transactions,
                                     Clock clock) {
        this(documentRepository, profileRepository, applicationRepository,
                aiClientService, AiQuotaService.unlimited(clock), transactions, clock);
    }

    /** The AI call runs between two short transactions, so it holds no connection. */
    public GeneratedDocumentResponse generate(UUID userId, GenerateDocumentRequest request) {
        if (request.docType() == null) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Document type is required");
        }

        AiDocumentRequest aiRequest = transactions.execute(status -> {
            ApplicantProfile profile = requireProfile(userId);
            return buildAiRequest(request, profile,
                    resolveApplication(profile, request.applicationId()));
        });

        aiQuotaService.consume(userId, AiQuotaService.Feature.DOCUMENT_GENERATION);

        // Call the AI service first: if it fails, nothing is stored.
        String content = aiClientService.generateDocument(aiRequest);
        String inputs = objectMapper.writeValueAsString(aiRequest);

        return transactions.execute(status -> {
            ApplicantProfile profile = requireProfile(userId);
            Application application = resolveApplication(profile, request.applicationId());
            int nextVersion = documentRepository
                    .findFirstByProfileIdAndDocTypeOrderByVersionDesc(
                            profile.getId(), request.docType())
                    .map(existing -> existing.getVersion() + 1)
                    .orElse(1);
            GeneratedDocument document = new GeneratedDocument(
                    profile, application, request.docType(), inputs, content,
                    nextVersion, GenerationStatus.DRAFT, Instant.now(clock));
            return GeneratedDocumentResponse.from(documentRepository.save(document));
        });
    }

    /** Evaluates a pasted or saved essay draft via the AI service under daily quotas. */
    public SseEmitter generateStream(UUID userId, GenerateDocumentRequest request) {
        if (request.docType() == null) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Document type is required");
        }

        AiDocumentRequest aiRequest = transactions.execute(status -> {
            ApplicantProfile profile = requireProfile(userId);
            return buildAiRequest(request, profile,
                    resolveApplication(profile, request.applicationId()));
        });

        aiQuotaService.consume(userId, AiQuotaService.Feature.DOCUMENT_GENERATION);
        String inputs = objectMapper.writeValueAsString(aiRequest);

        SseEmitter emitter = new SseEmitter(90_000L);
        CompletableFuture.runAsync(() -> {
            StringBuilder accumulated = new StringBuilder();
            try {
                aiClientService.streamDocument(inputs, (eventName, rawData) -> {
                    try {
                        if ("delta".equals(eventName)) {
                            JsonNode node = objectMapper.readTree(rawData);
                            JsonNode textNode = node.get("text");
                            if (textNode != null && !textNode.isNull()) {
                                accumulated.append(textNode.asString());
                            }
                            emitter.send(SseEmitter.event().name("delta").data(rawData));
                        } else if ("citations".equals(eventName)) {
                            emitter.send(SseEmitter.event().name("citations").data(rawData));
                        } else if ("error".equals(eventName)) {
                            emitter.send(SseEmitter.event().name("error").data(rawData));
                        } else if ("done".equals(eventName)) {
                            String content = accumulated.toString().trim();
                            if (content.isEmpty()) {
                                JsonNode doneNode = objectMapper.readTree(rawData);
                                JsonNode contentNode = doneNode.get("content");
                                if (contentNode != null && !contentNode.isNull()) {
                                    content = contentNode.asString().trim();
                                }
                            }
                            if (!content.isEmpty()) {
                                String finalContent = content;
                                GeneratedDocumentResponse saved = transactions.execute(status -> {
                                    ApplicantProfile profile = requireProfile(userId);
                                    Application application = resolveApplication(profile, request.applicationId());
                                    int nextVersion = documentRepository
                                            .findFirstByProfileIdAndDocTypeOrderByVersionDesc(
                                                    profile.getId(), request.docType())
                                            .map(existing -> existing.getVersion() + 1)
                                            .orElse(1);
                                    GeneratedDocument document = new GeneratedDocument(
                                            profile, application, request.docType(), inputs, finalContent,
                                            nextVersion, GenerationStatus.DRAFT, Instant.now(clock));
                                    return GeneratedDocumentResponse.from(documentRepository.save(document));
                                });
                                emitter.send(SseEmitter.event()
                                        .name("saved")
                                        .data(objectMapper.writeValueAsString(saved)));
                            }
                            emitter.send(SseEmitter.event().name("done").data(rawData));
                        }
                    } catch (Exception sendEx) {
                        throw new RuntimeException(sendEx);
                    }
                });
                emitter.complete();
            } catch (Exception ex) {
                try {
                    emitter.send(SseEmitter.event()
                            .name("error")
                            .data("{\"detail\":\"Streaming interrupted. Please try again.\"}"));
                } catch (Exception ignored) {
                    // Client may already have disconnected.
                }
                emitter.complete();
            }
        });

        return emitter;
    }

    /** Evaluates a pasted or saved essay draft via the AI service under daily quotas. */
    public AiDocumentReviewResponse review(UUID userId, ReviewDocumentRequest request) {
        String targetUniversity = request.targetUniversity();
        String targetProgram = request.targetProgram();

        if (request.applicationId() != null) {
            Application app = transactions.execute(status -> {
                ApplicantProfile profile = requireProfile(userId);
                return resolveApplication(profile, request.applicationId());
            });
            if (app != null) {
                if (targetUniversity == null || targetUniversity.isBlank()) {
                    targetUniversity = app.getUniversity().getName();
                }
                if (targetProgram == null || targetProgram.isBlank()) {
                    targetProgram = app.getProgram().getName();
                }
            }
        }

        aiQuotaService.consume(userId, AiQuotaService.Feature.DOCUMENT_GENERATION);
        return aiClientService.reviewDocument(new AiDocumentReviewRequest(
                request.docType(),
                request.reviewMode(),
                request.content(),
                targetUniversity,
                targetProgram));
    }

    /** Drafts a concise professor/PI research-inquiry cold email under daily quotas. */
    public ColdEmailResponse generateColdEmail(UUID userId, ColdEmailRequest request) {
        aiQuotaService.consume(userId, AiQuotaService.Feature.DOCUMENT_GENERATION);
        return aiClientService.generateColdEmail(request);
    }

    @Transactional(readOnly = true)
    public PageResponse<GeneratedDocumentResponse> list(UUID userId, GeneratedDocType docType,
                                                        UUID applicationId, int page, int size) {
        ApplicantProfile profile = profileRepository.findByUserId(userId).orElse(null);
        if (profile == null) {
            if (applicationId != null) {
                throw new ResourceNotFoundException("Application not found");
            }
            return new PageResponse<>(List.of(), page, size, 0, 0, true, true);
        }
        if (applicationId != null) {
            resolveApplication(profile, applicationId);
        }

        Pageable pageable = PageRequest.of(page, size,
                Sort.by(Sort.Order.desc("generatedAt")));
        Page<GeneratedDocument> documents;
        if (docType != null && applicationId != null) {
            documents = documentRepository.findByProfileIdAndDocTypeAndApplicationId(
                    profile.getId(), docType, applicationId, pageable);
        } else if (docType != null) {
            documents = documentRepository.findByProfileIdAndDocType(
                    profile.getId(), docType, pageable);
        } else if (applicationId != null) {
            documents = documentRepository.findByProfileIdAndApplicationId(
                    profile.getId(), applicationId, pageable);
        } else {
            documents = documentRepository.findByProfileId(profile.getId(), pageable);
        }
        return PageResponse.from(documents.map(GeneratedDocumentResponse::from));
    }

    @Transactional(readOnly = true)
    public GeneratedDocumentResponse get(UUID userId, UUID id) {
        return GeneratedDocumentResponse.from(requireOwned(userId, id));
    }

    @Transactional
    public GeneratedDocumentResponse update(UUID userId, UUID id,
                                            UpdateGeneratedDocumentRequest request) {
        if (request.content() == null && request.status() == null) {
            throw new ApiException(HttpStatus.BAD_REQUEST,
                    "Provide content or status to update");
        }
        if (request.content() != null && request.content().isBlank()) {
            throw new ApiException(HttpStatus.BAD_REQUEST,
                    "Document content cannot be blank");
        }

        GeneratedDocument document = requireOwned(userId, id);
        document.updateContent(request.content(), request.status());
        return GeneratedDocumentResponse.from(documentRepository.save(document));
    }

    private ApplicantProfile requireProfile(UUID userId) {
        return profileRepository.findByUserId(userId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Create your profile before generating documents"));
    }

    private Application resolveApplication(ApplicantProfile profile, UUID applicationId) {
        if (applicationId == null) {
            return null;
        }
        return applicationRepository.findByIdAndProfileId(applicationId, profile.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Application not found"));
    }

    private GeneratedDocument requireOwned(UUID userId, UUID id) {
        ApplicantProfile profile = profileRepository.findByUserId(userId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Generated document not found"));
        return documentRepository.findByIdAndProfileId(id, profile.getId())
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Generated document not found"));
    }

    // ---- AI request mapping (docs/ai-service-contract.md) -----------------

    private static AiDocumentRequest buildAiRequest(GenerateDocumentRequest request,
                                                    ApplicantProfile profile,
                                                    Application application) {
        Map<String, Object> profileMap = new LinkedHashMap<>();
        profileMap.put("fullName", profile.getFullName());
        profileMap.put("nationality", profile.getNationality());
        profileMap.put("countryOfResidence", profile.getCountryOfResidence());
        profileMap.put("targetCountry", profile.getTargetCountry());
        profileMap.put("targetDegreeLevel", enumName(profile.getTargetDegreeLevel()));
        profileMap.put("targetField", profile.getTargetField());
        profileMap.put("intendedIntake", profile.getIntendedIntake());
        profileMap.put("educations", mapEducations(profile.getEducations()));
        profileMap.put("workExperiences", mapWorkExperiences(profile.getWorkExperiences()));
        profileMap.put("languageTests", mapLanguageTests(profile.getLanguageTests()));
        profileMap.put("standardizedTests", mapStandardizedTests(profile.getStandardizedTests()));

        Map<String, Object> applicationMap = null;
        if (application != null) {
            applicationMap = new LinkedHashMap<>();
            applicationMap.put("universityName",
                    application.getUniversity() == null
                            ? null : application.getUniversity().getName());
            applicationMap.put("programName",
                    application.getProgram() == null
                            ? null : application.getProgram().getName());
            applicationMap.put("country",
                    application.getUniversity() == null
                            ? null : application.getUniversity().getCountry());
            applicationMap.put("targetIntake", application.getTargetIntake());
        }

        return new AiDocumentRequest(
                request.docType().name(),
                profileMap,
                applicationMap,
                request.extraNotes());
    }

    private static List<Map<String, Object>> mapEducations(List<Education> educations) {
        List<Map<String, Object>> mapped = new ArrayList<>();
        if (educations == null) {
            return mapped;
        }
        for (Education education : educations) {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("institution", education.getInstitution());
            item.put("degreeLevel", enumName(education.getDegreeLevel()));
            item.put("fieldOfStudy", education.getFieldOfStudy());
            item.put("country", education.getCountry());
            item.put("startDate", dateText(education.getStartDate()));
            item.put("endDate", dateText(education.getEndDate()));
            item.put("gpa", education.getGpa());
            item.put("gradingScale", education.getGradingScale());
            mapped.add(item);
        }
        return mapped;
    }

    private static List<Map<String, Object>> mapWorkExperiences(
            List<WorkExperience> workExperiences) {
        List<Map<String, Object>> mapped = new ArrayList<>();
        if (workExperiences == null) {
            return mapped;
        }
        for (WorkExperience experience : workExperiences) {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("employer", experience.getEmployer());
            item.put("jobTitle", experience.getJobTitle());
            item.put("startDate", dateText(experience.getStartDate()));
            item.put("endDate", dateText(experience.getEndDate()));
            item.put("current", experience.isCurrent());
            item.put("description", experience.getDescription());
            mapped.add(item);
        }
        return mapped;
    }

    private static List<Map<String, Object>> mapLanguageTests(
            List<LanguageTest> languageTests) {
        List<Map<String, Object>> mapped = new ArrayList<>();
        if (languageTests == null) {
            return mapped;
        }
        for (LanguageTest test : languageTests) {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("testType", enumName(test.getTestType()));
            item.put("overallScore", test.getOverallScore());
            item.put("testDate", dateText(test.getTestDate()));
            item.put("expiryDate", dateText(test.getExpiryDate()));
            mapped.add(item);
        }
        return mapped;
    }

    private static List<Map<String, Object>> mapStandardizedTests(
            List<StandardizedTest> standardizedTests) {
        List<Map<String, Object>> mapped = new ArrayList<>();
        if (standardizedTests == null) {
            return mapped;
        }
        for (StandardizedTest test : standardizedTests) {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("testType", enumName(test.getTestType()));
            item.put("totalScore", test.getTotalScore());
            item.put("verbalScore", test.getVerbalScore());
            item.put("quantScore", test.getQuantScore());
            item.put("writingScore", test.getWritingScore());
            item.put("testDate", dateText(test.getTestDate()));
            mapped.add(item);
        }
        return mapped;
    }

    private static String enumName(Enum<?> value) {
        return value == null ? null : value.name();
    }

    private static String dateText(LocalDate value) {
        return value == null ? null : value.toString();
    }
}
