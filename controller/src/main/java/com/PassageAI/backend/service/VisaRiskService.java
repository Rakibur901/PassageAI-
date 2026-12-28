package com.PassageAI.backend.service;

import com.PassageAI.backend.dto.DocumentCheckResponse;
import com.PassageAI.backend.dto.DocumentCheckStatus;
import com.PassageAI.backend.dto.ProofOfFundsAssessmentResponse;
import com.PassageAI.backend.dto.RiskFactorResponse;
import com.PassageAI.backend.dto.VisaRiskResponse;
import com.PassageAI.backend.entity.ApplicantProfile;
import com.PassageAI.backend.entity.Application;
import com.PassageAI.backend.entity.Education;
import com.PassageAI.backend.entity.LanguageTest;
import com.PassageAI.backend.entity.RiskFactor;
import com.PassageAI.backend.entity.RiskLevel;
import com.PassageAI.backend.entity.VisaRiskAssessment;
import com.PassageAI.backend.entity.WorkExperience;
import com.PassageAI.backend.exception.ResourceNotFoundException;
import com.PassageAI.backend.repository.ApplicantProfileRepository;
import com.PassageAI.backend.repository.ApplicationRepository;
import com.PassageAI.backend.repository.VisaRiskAssessmentRepository;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Rule-based visa risk assessment (F14). Each run reads the applicant's
 * profile, F13 proof of funds assessment, F10 document checklist and language
 * tests, then stores a new {@link VisaRiskAssessment} row with its triggered
 * factors and recommendations.
 *
 * <p>Ties are a proxy only: the data model has no property, family or job-offer
 * fields, so this service uses work experience and nationality versus country
 * of residence as the available signals.</p>
 */
@Service
public class VisaRiskService {

    private static final int FUNDS_PLAN_UNSAVED_POINTS = 15;
    private static final int FUNDS_FAILED_POINTS = 30;
    private static final int DOCUMENTS_UNKNOWN_POINTS = 15;
    private static final int DOCUMENTS_MAX_POINTS = 25;
    private static final int DOCUMENTS_INVALID_PENALTY = 5;
    private static final int STUDY_GAP_POINTS = 15;
    private static final int TIES_NO_WORK_POINTS = 10;
    private static final int TIES_NATIONALITY_POINTS = 5;
    private static final int LANGUAGE_NO_TEST_POINTS = 15;
    private static final int LANGUAGE_EXPIRED_POINTS = 10;
    private static final int MAX_SCORE = 100;

    private final VisaRiskAssessmentRepository assessmentRepository;
    private final ApplicationRepository applicationRepository;
    private final ApplicantProfileRepository profileRepository;
    private final FinancialService financialService;
    private final DocumentValidationService documentValidationService;
    private final Clock clock;

    public VisaRiskService(VisaRiskAssessmentRepository assessmentRepository,
                           ApplicationRepository applicationRepository,
                           ApplicantProfileRepository profileRepository,
                           FinancialService financialService,
                           DocumentValidationService documentValidationService,
                           Clock clock) {
        this.assessmentRepository = assessmentRepository;
        this.applicationRepository = applicationRepository;
        this.profileRepository = profileRepository;
        this.financialService = financialService;
        this.documentValidationService = documentValidationService;
        this.clock = clock;
    }

    /** Runs the rules and stores a new assessment for the owned application. */
    @Transactional
    public VisaRiskResponse assess(UUID userId, UUID applicationId) {
        Application application = requireOwnedApplication(userId, applicationId);
        ApplicantProfile profile = application.getProfile();
        LocalDate today = LocalDate.now(clock);
        Instant assessedAt = Instant.now(clock);

        List<Factor> evaluated = List.of(
                assessFunds(userId, applicationId),
                assessDocuments(userId, applicationId),
                assessStudyGap(profile, today),
                assessTies(profile),
                assessLanguage(profile, today));

        List<RiskFactor> factors = new ArrayList<>();
        List<String> recommendations = new ArrayList<>();
        int total = 0;
        for (Factor factor : evaluated) {
            if (factor.weight() <= 0) {
                continue;
            }
            total += factor.weight();
            factors.add(new RiskFactor(
                    factor.category(),
                    factor.description(),
                    severityFor(factor.weight())));
            recommendations.add(factor.recommendation());
        }

        int riskScore = Math.max(0, Math.min(MAX_SCORE, total));
        RiskLevel riskLevel = levelFor(riskScore);
        String recommendationText = recommendations.isEmpty()
                ? "No major visa risk factors found. Keep your documents, funds, test scores and study plans current."
                : String.join(" ", recommendations);

        VisaRiskAssessment assessment = new VisaRiskAssessment(
                application, riskScore, riskLevel, factors,
                recommendationText, assessedAt);
        return toResponse(assessmentRepository.save(assessment));
    }

    /** Returns the newest saved assessment, or 404 before the first run. */
    @Transactional(readOnly = true)
    public VisaRiskResponse latest(UUID userId, UUID applicationId) {
        return findLatest(userId, applicationId)
                .orElseThrow(() -> new ResourceNotFoundException("No assessment yet"));
    }

    /**
     * Same as {@link #latest}, but empty before the first run. F16 needs this:
     * catching the 404 there would leave its own transaction rollback-only.
     */
    @Transactional(readOnly = true)
    public Optional<VisaRiskResponse> findLatest(UUID userId, UUID applicationId) {
        requireOwnedApplication(userId, applicationId);
        return assessmentRepository
                .findFirstByApplicationIdOrderByAssessedAtDesc(applicationId)
                .map(VisaRiskService::toResponse);
    }

    /** Risk band for a 0-100 score. Package-private so boundaries are tested. */
    static RiskLevel levelFor(int score) {
        int clamped = Math.max(0, Math.min(MAX_SCORE, score));
        if (clamped <= 24) {
            return RiskLevel.LOW;
        }
        if (clamped <= 54) {
            return RiskLevel.MEDIUM;
        }
        return RiskLevel.HIGH;
    }

    private static RiskLevel severityFor(int weight) {
        if (weight >= 20) {
            return RiskLevel.HIGH;
        }
        if (weight >= 10) {
            return RiskLevel.MEDIUM;
        }
        return RiskLevel.LOW;
    }

    // ---- rule blocks -----------------------------------------------------

    private Factor assessFunds(UUID userId, UUID applicationId) {
        ProofOfFundsAssessmentResponse assessment =
                financialService.assessProofOfFunds(userId, applicationId);
        if (!assessment.planSaved()) {
            return new Factor(
                    FUNDS_PLAN_UNSAVED_POINTS,
                    "FUNDS",
                    "The financial plan has not been saved, so proof of funds is unconfirmed.",
                    "Save your financial plan with your available funds and scholarships.");
        }
        if (!assessment.passed()) {
            return new Factor(
                    FUNDS_FAILED_POINTS,
                    "FUNDS",
                    "Proof of funds did not pass; current funding does not cover the estimated cost or the visa minimum.",
                    "Cover the funding gap or add scholarships until the proof of funds assessment passes.");
        }
        return Factor.none("FUNDS");
    }

    private Factor assessDocuments(UUID userId, UUID applicationId) {
        DocumentCheckResponse check =
                documentValidationService.check(userId, applicationId);
        if (check.status() == DocumentCheckStatus.NO_REQUIREMENTS) {
            return new Factor(
                    DOCUMENTS_UNKNOWN_POINTS,
                    "DOCUMENTS",
                    "No visa document requirement is on file for this destination, so document completeness cannot be confirmed.",
                    "Confirm the destination visa document list and upload what it requires.");
        }

        int required = check.requiredCount();
        int missing = check.missingCount();
        int missingPoints = required > 0
                ? (int) Math.round(missing * (double) DOCUMENTS_MAX_POINTS / required)
                : 0;
        int penalty = check.invalidDocumentCount() > 0
                ? DOCUMENTS_INVALID_PENALTY
                : 0;
        int weight = Math.min(DOCUMENTS_MAX_POINTS, missingPoints + penalty);
        if (weight <= 0) {
            return Factor.none("DOCUMENTS");
        }

        StringBuilder description = new StringBuilder();
        if (missing > 0) {
            description.append(missing)
                    .append(" of ")
                    .append(required)
                    .append(" required document")
                    .append(required == 1 ? "" : "s")
                    .append(" missing or not valid.");
        }
        if (check.invalidDocumentCount() > 0) {
            if (!description.isEmpty()) {
                description.append(' ');
            }
            int invalid = check.invalidDocumentCount();
            description.append(invalid)
                    .append(" uploaded document")
                    .append(invalid == 1 ? " is" : "s are")
                    .append(" invalid or expired.");
        }
        String recommendation = missing > 0
                ? "Upload the missing required documents from the document checklist."
                : "Replace or fix the invalid or expired documents from the document checklist.";
        return new Factor(weight, "DOCUMENTS", description.toString(), recommendation);
    }

    private Factor assessStudyGap(ApplicantProfile profile, LocalDate today) {
        List<Education> educations = profile.getEducations();
        if (educations.isEmpty()) {
            return new Factor(
                    STUDY_GAP_POINTS,
                    "STUDY_GAP",
                    "No education history is recorded on the profile.",
                    "Add your education history so your study progression can be reviewed.");
        }
        if (educations.stream().anyMatch(education -> education.getEndDate() == null)) {
            // Ongoing education is not a gap.
            return Factor.none("STUDY_GAP");
        }

        LocalDate latestEnd = educations.stream()
                .map(Education::getEndDate)
                .max(LocalDate::compareTo)
                .orElse(null);
        if (latestEnd == null || !latestEnd.isBefore(today.minusMonths(24))) {
            return Factor.none("STUDY_GAP");
        }
        boolean hasWorkAfter = profile.getWorkExperiences().stream()
                .map(WorkExperience::getStartDate)
                .anyMatch(start -> start != null && start.isAfter(latestEnd));
        if (hasWorkAfter) {
            return Factor.none("STUDY_GAP");
        }
        return new Factor(
                STUDY_GAP_POINTS,
                "STUDY_GAP",
                "Your last education ended more than 24 months ago and no work experience started after it.",
                "Add recent education or work experience to explain the study gap.");
    }

    private Factor assessTies(ApplicantProfile profile) {
        int weight = 0;
        List<String> descriptions = new ArrayList<>();
        List<String> actions = new ArrayList<>();

        if (profile.getWorkExperiences().isEmpty()) {
            weight += TIES_NO_WORK_POINTS;
            descriptions.add("No work experience is recorded, which weakens economic ties to your home country.");
            actions.add("Add work experience to strengthen your ties.");
        }

        String nationality = profile.getNationality();
        String residence = profile.getCountryOfResidence();
        if (!hasText(nationality)) {
            weight += TIES_NATIONALITY_POINTS;
            descriptions.add("Nationality is missing from your profile.");
            actions.add("Add your nationality to your profile.");
        } else if (hasText(residence)
                && !nationality.trim().equalsIgnoreCase(residence.trim())) {
            weight += TIES_NATIONALITY_POINTS;
            descriptions.add("Your nationality differs from your country of residence, which may need explaining.");
            actions.add("Explain your residency status and strong ties to your home country.");
        }

        if (weight <= 0) {
            return Factor.none("TIES");
        }
        return new Factor(
                weight,
                "TIES",
                String.join(" ", descriptions),
                String.join(" ", actions));
    }

    private Factor assessLanguage(ApplicantProfile profile, LocalDate today) {
        List<LanguageTest> tests = profile.getLanguageTests();
        if (tests.isEmpty()) {
            return new Factor(
                    LANGUAGE_NO_TEST_POINTS,
                    "LANGUAGE",
                    "No English language test is recorded.",
                    "Add a valid English language test score.");
        }
        boolean hasCurrent = tests.stream()
                .anyMatch(test -> test.getExpiryDate() == null
                        || !test.getExpiryDate().isBefore(today));
        if (hasCurrent) {
            return Factor.none("LANGUAGE");
        }
        return new Factor(
                LANGUAGE_EXPIRED_POINTS,
                "LANGUAGE",
                "All recorded English language tests have expired.",
                "Retake an English language test and add the current score.");
    }

    // ---- mapping and ownership ------------------------------------------

    private static VisaRiskResponse toResponse(VisaRiskAssessment assessment) {
        Application application = assessment.getApplication();
        List<RiskFactorResponse> factors = assessment.getRiskFactors().stream()
                .map(factor -> new RiskFactorResponse(
                        factor.getCategory(),
                        factor.getDescription(),
                        factor.getSeverity()))
                .toList();
        return new VisaRiskResponse(
                assessment.getId(),
                application.getId(),
                application.getUniversity().getName(),
                application.getProgram().getName(),
                assessment.getRiskScore(),
                assessment.getRiskLevel(),
                factors,
                assessment.getRecommendations(),
                assessment.getAssessedAt());
    }

    private Application requireOwnedApplication(UUID userId, UUID applicationId) {
        ApplicantProfile profile = profileRepository.findByUserId(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Application not found"));
        return applicationRepository.findByIdAndProfileId(applicationId, profile.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Application not found"));
    }

    private static boolean hasText(String value) {
        return value != null && !value.isBlank();
    }

    private record Factor(int weight, String category,
                          String description, String recommendation) {

        static Factor none(String category) {
            return new Factor(0, category, "", "");
        }
    }
}
