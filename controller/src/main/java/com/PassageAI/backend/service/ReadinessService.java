package com.PassageAI.backend.service;

import com.PassageAI.backend.dto.ProofOfFundsAssessmentResponse;
import com.PassageAI.backend.dto.ReadinessReport;
import com.PassageAI.backend.entity.ApplicantProfile;
import com.PassageAI.backend.entity.Application;
import com.PassageAI.backend.entity.Document;
import com.PassageAI.backend.entity.DocumentType;
import com.PassageAI.backend.entity.LanguageTest;
import com.PassageAI.backend.entity.ValidationStatus;
import com.PassageAI.backend.entity.VisaRequirement;
import com.PassageAI.backend.exception.ResourceNotFoundException;
import com.PassageAI.backend.repository.ApplicantProfileRepository;
import com.PassageAI.backend.repository.ApplicationRepository;
import com.PassageAI.backend.repository.DocumentRepository;
import com.PassageAI.backend.repository.VisaRequirementRepository;
import java.time.Clock;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Readiness assessment (F2). Produces one 0-100 score from four blocks and a
 * list of concrete next actions. Nothing is stored: the report is recalculated
 * on every request from the profile, documents, language tests and the latest
 * application's F13 proof of funds assessment.
 */
@Service
public class ReadinessService {

    /** Shared with F16, which treats anything below full marks as incomplete. */
    static final int PROFILE_POINTS = 40;
    private static final int DOCUMENT_POINTS = 25;
    private static final int LANGUAGE_POINTS = 15;
    private static final int FUNDS_POINTS = 20;

    /** Used when the applicant's destination has no document requirement on file. */
    private static final Set<DocumentType> CORE_DOCUMENT_TYPES = Set.of(
            DocumentType.PASSPORT,
            DocumentType.TRANSCRIPT,
            DocumentType.LANGUAGE_CERTIFICATE,
            DocumentType.CV);

    private final ApplicantProfileRepository profileRepository;
    private final DocumentRepository documentRepository;
    private final VisaRequirementRepository visaRequirementRepository;
    private final ApplicationRepository applicationRepository;
    private final FinancialService financialService;
    private final Clock clock;

    public ReadinessService(ApplicantProfileRepository profileRepository,
                            DocumentRepository documentRepository,
                            VisaRequirementRepository visaRequirementRepository,
                            ApplicationRepository applicationRepository,
                            FinancialService financialService,
                            Clock clock) {
        this.profileRepository = profileRepository;
        this.documentRepository = documentRepository;
        this.visaRequirementRepository = visaRequirementRepository;
        this.applicationRepository = applicationRepository;
        this.financialService = financialService;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public ReadinessReport calculateReadiness(UUID userId) {
        ApplicantProfile profile = profileRepository.findByUserId(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Profile not found"));
        LocalDate today = LocalDate.now(clock);
        List<Document> documents = documentRepository
                .findByOwnerIdOrderByCreatedAtDesc(userId);
        List<String> missingItems = new ArrayList<>();

        int profileScore = scoreProfile(profile, missingItems);
        int documentScore = scoreDocuments(profile, documents, today, missingItems);
        int languageScore = scoreLanguage(profile, today, missingItems);
        int fundsScore = scoreFunds(userId, profile, missingItems);

        Map<String, Integer> breakdown = new LinkedHashMap<>();
        breakdown.put("profile", profileScore);
        breakdown.put("documents", documentScore);
        breakdown.put("language", languageScore);
        breakdown.put("funds", fundsScore);

        int total = profileScore + documentScore + languageScore + fundsScore;
        int score = Math.max(0, Math.min(100, total));
        return new ReadinessReport(
                score,
                List.copyOf(missingItems),
                Collections.unmodifiableMap(breakdown));
    }

    // ---- blocks -----------------------------------------------------------

    private int scoreProfile(ApplicantProfile profile, List<String> missingItems) {
        int score = (int) Math.round(
                profile.getCompletionPercent() * (double) PROFILE_POINTS / 100.0);

        List<String> missingFields = new ArrayList<>();
        if (!hasText(profile.getFullName())) {
            missingFields.add("full name");
        }
        if (profile.getDateOfBirth() == null) {
            missingFields.add("date of birth");
        }
        if (!hasText(profile.getNationality())) {
            missingFields.add("nationality");
        }
        if (!hasText(profile.getCountryOfResidence())) {
            missingFields.add("country of residence");
        }
        if (!hasText(profile.getPhone())) {
            missingFields.add("phone");
        }
        if (!hasText(profile.getTargetCountry())) {
            missingFields.add("target country");
        }
        if (profile.getTargetDegreeLevel() == null) {
            missingFields.add("target degree level");
        }
        if (!hasText(profile.getTargetField())) {
            missingFields.add("target field");
        }
        if (!hasText(profile.getIntendedIntake())) {
            missingFields.add("intended intake");
        }
        if (profile.getYearlyBudget() == null) {
            missingFields.add("yearly budget");
        }
        if (!missingFields.isEmpty()) {
            missingItems.add("Complete your personal details: "
                    + String.join(", ", missingFields) + ".");
        }
        if (profile.getEducations().isEmpty()) {
            missingItems.add("Add at least one education entry.");
        }
        if (profile.getWorkExperiences().isEmpty()) {
            missingItems.add("Add at least one work experience entry.");
        }
        return score;
    }

    private int scoreDocuments(ApplicantProfile profile,
                               List<Document> documents,
                               LocalDate today,
                               List<String> missingItems) {
        Set<DocumentType> required = requiredDocumentTypes(profile);
        Set<DocumentType> ready = documents.stream()
                .filter(document -> document.getValidationStatus() == ValidationStatus.VALID)
                .filter(document -> !document.isExpired(today))
                .map(Document::getType)
                .collect(Collectors.toCollection(() -> EnumSet.noneOf(DocumentType.class)));

        int readyCount = (int) required.stream().filter(ready::contains).count();
        int score = (int) Math.round(
                readyCount * (double) DOCUMENT_POINTS / required.size());

        if (readyCount < required.size()) {
            List<String> missingTypes = required.stream()
                    .filter(type -> !ready.contains(type))
                    .map(Enum::name)
                    .sorted()
                    .toList();
            int remaining = required.size() - readyCount;
            missingItems.add("Upload " + remaining + " more required document"
                    + (remaining == 1 ? "" : "s") + ": "
                    + String.join(", ", missingTypes) + ".");
        }
        return score;
    }

    private Set<DocumentType> requiredDocumentTypes(ApplicantProfile profile) {
        String country = profile.getTargetCountry();
        if (hasText(country)) {
            Optional<VisaRequirement> requirement =
                    visaRequirementRepository.findFirstByCountryIgnoreCase(country);
            if (requirement.isPresent()
                    && !requirement.get().getRequiredDocuments().isEmpty()) {
                return requirement.get().getRequiredDocuments();
            }
        }
        return CORE_DOCUMENT_TYPES;
    }

    private int scoreLanguage(ApplicantProfile profile,
                              LocalDate today,
                              List<String> missingItems) {
        List<LanguageTest> tests = profile.getLanguageTests();
        boolean hasCurrentTest = tests.stream()
                .anyMatch(test -> !isExpired(test, today));
        if (hasCurrentTest) {
            return LANGUAGE_POINTS;
        }
        if (tests.isEmpty()) {
            missingItems.add("Add a valid English test score.");
        } else {
            missingItems.add("Your English test has expired. Add a current test score.");
        }
        return 0;
    }

    private int scoreFunds(UUID userId,
                           ApplicantProfile profile,
                           List<String> missingItems) {
        Optional<Application> latest = applicationRepository
                .findByProfileId(profile.getId(), PageRequest.of(
                        0, 1, Sort.by(Sort.Order.desc("createdAt"))))
                .getContent()
                .stream()
                .findFirst();
        if (latest.isEmpty()) {
            missingItems.add("Create an application to plan and check your funds.");
            return 0;
        }

        ProofOfFundsAssessmentResponse assessment =
                financialService.assessProofOfFunds(userId, latest.get().getId());
        if (!assessment.planSaved()) {
            missingItems.add("Save your financial plan for your latest application.");
            return 0;
        }
        if (!assessment.passed()) {
            missingItems.add("Cover the funding gap on your latest proof of funds assessment.");
            return 0;
        }
        return FUNDS_POINTS;
    }

    private static boolean isExpired(LanguageTest test, LocalDate today) {
        return test.getExpiryDate() != null && test.getExpiryDate().isBefore(today);
    }

    private static boolean hasText(String value) {
        return value != null && !value.isBlank();
    }
}
