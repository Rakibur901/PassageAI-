package com.PassageAI.backend.service;

import com.PassageAI.backend.dto.ApplicationProgressResponse;
import com.PassageAI.backend.dto.DocumentCheckResponse;
import com.PassageAI.backend.dto.ProofOfFundsAssessmentResponse;
import com.PassageAI.backend.dto.ReadinessReport;
import com.PassageAI.backend.dto.ReadinessReviewResponse;
import com.PassageAI.backend.dto.ReviewArea;
import com.PassageAI.backend.dto.ReviewItem;
import com.PassageAI.backend.dto.ReviewOutcome;
import com.PassageAI.backend.dto.ReviewVerdict;
import com.PassageAI.backend.dto.VisaRiskResponse;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Application readiness review (F16). It owns no rules about documents, funds
 * or visa risk: it asks the services that do and sorts their answers into
 * blockers and warnings.
 *
 * <p>Funds come from F13 for the reviewed application. The funds block of the F2
 * report is ignored because F2 always looks at the latest application.</p>
 */
@Service
public class ReadinessReviewService {

    private final ApplicationService applicationService;
    private final ReadinessService readinessService;
    private final DocumentValidationService documentValidationService;
    private final FinancialService financialService;
    private final VisaRiskService visaRiskService;

    public ReadinessReviewService(ApplicationService applicationService,
                                  ReadinessService readinessService,
                                  DocumentValidationService documentValidationService,
                                  FinancialService financialService,
                                  VisaRiskService visaRiskService) {
        this.applicationService = applicationService;
        this.readinessService = readinessService;
        this.documentValidationService = documentValidationService;
        this.financialService = financialService;
        this.visaRiskService = visaRiskService;
    }

    /** Builds the review. Read-only: it never runs a new visa risk assessment. */
    @Transactional(readOnly = true)
    public ReadinessReviewResponse buildReview(UUID userId, UUID applicationId) {
        // First, because it is the ownership check: a foreign id stops here with a 404.
        ApplicationProgressResponse progress =
                applicationService.progress(userId, applicationId);
        ReadinessReport readiness = readinessService.calculateReadiness(userId);
        DocumentCheckResponse documents =
                documentValidationService.check(userId, applicationId);
        ProofOfFundsAssessmentResponse funds =
                financialService.assessProofOfFunds(userId, applicationId);
        Optional<VisaRiskResponse> risk =
                visaRiskService.findLatest(userId, applicationId);

        List<ReviewItem> items = List.of(
                reviewProfile(readiness),
                reviewLanguage(readiness),
                reviewDocuments(documents),
                reviewFunds(funds),
                reviewVisaRisk(risk),
                reviewTasks(progress));

        int blockers = count(items, ReviewOutcome.BLOCKER);
        int warnings = count(items, ReviewOutcome.WARNING);
        ReviewVerdict verdict = blockers > 0
                ? ReviewVerdict.NOT_READY
                : warnings > 0 ? ReviewVerdict.READY_WITH_WARNINGS : ReviewVerdict.READY;

        return new ReadinessReviewResponse(
                applicationId,
                documents.universityName(),
                documents.programName(),
                verdict,
                summaryFor(verdict, blockers, warnings),
                readiness.score(),
                blockers,
                warnings,
                items);
    }

    private static ReviewItem reviewProfile(ReadinessReport readiness) {
        boolean complete = readiness.breakdown().getOrDefault("profile", 0)
                >= ReadinessService.PROFILE_POINTS;
        return complete
                ? pass(ReviewArea.PROFILE, "Your profile is complete.")
                : warning(ReviewArea.PROFILE,
                        "Your profile has gaps. Complete it so your documents and assessments use the right details.");
    }

    private static ReviewItem reviewLanguage(ReadinessReport readiness) {
        boolean current = readiness.breakdown().getOrDefault("language", 0) > 0;
        return current
                ? pass(ReviewArea.LANGUAGE, "You have a current English test score.")
                : blocker(ReviewArea.LANGUAGE,
                        "No current English test score is on your profile. Add one before you submit.");
    }

    /** The F10 summary already says what is missing, so it is reused as is. */
    private static ReviewItem reviewDocuments(DocumentCheckResponse documents) {
        return switch (documents.status()) {
            case COMPLETE -> pass(ReviewArea.DOCUMENTS, documents.summary());
            case MISSING_DOCUMENTS -> blocker(ReviewArea.DOCUMENTS, documents.summary());
            case NEEDS_ATTENTION, NO_REQUIREMENTS ->
                    warning(ReviewArea.DOCUMENTS, documents.summary());
        };
    }

    private static ReviewItem reviewFunds(ProofOfFundsAssessmentResponse funds) {
        if (!funds.planSaved()) {
            return blocker(ReviewArea.FUNDS,
                    "No financial plan is saved for this application, so your funds cannot be confirmed.");
        }
        if (!funds.passed()) {
            return blocker(ReviewArea.FUNDS, funds.summary());
        }
        return pass(ReviewArea.FUNDS, funds.summary());
    }

    private static ReviewItem reviewVisaRisk(Optional<VisaRiskResponse> risk) {
        if (risk.isEmpty()) {
            return warning(ReviewArea.VISA_RISK,
                    "Visa risk has not been checked for this application yet.");
        }
        int score = risk.get().riskScore();
        return switch (risk.get().riskLevel()) {
            case LOW -> pass(ReviewArea.VISA_RISK,
                    "Your last check found low visa risk (%d of 100).".formatted(score));
            case MEDIUM -> warning(ReviewArea.VISA_RISK,
                    "Your last check found medium visa risk (%d of 100). Review its recommendations."
                            .formatted(score));
            case HIGH -> blocker(ReviewArea.VISA_RISK,
                    "Your last check found high visa risk (%d of 100). Fix the main factors, then run it again."
                            .formatted(score));
        };
    }

    /** Open tasks are expected, submitting is one of them; overdue ones are not. */
    private static ReviewItem reviewTasks(ApplicationProgressResponse progress) {
        int overdue = progress.overdueTaskCount();
        if (overdue > 0) {
            return warning(ReviewArea.TASKS, "%d %s overdue."
                    .formatted(overdue, overdue == 1 ? "task is" : "tasks are"));
        }
        return pass(ReviewArea.TASKS, "%d of %d tasks done and none overdue."
                .formatted(progress.completedTaskCount(), progress.taskCount()));
    }

    private static String summaryFor(ReviewVerdict verdict, int blockers, int warnings) {
        return switch (verdict) {
            case READY -> "Everything checks out. You can submit this application.";
            case READY_WITH_WARNINGS -> "Nothing stops you from submitting, but review %d %s first."
                    .formatted(warnings, warnings == 1 ? "warning" : "warnings");
            case NOT_READY -> "Fix %d %s before you submit this application."
                    .formatted(blockers, blockers == 1 ? "blocker" : "blockers");
        };
    }

    private static int count(List<ReviewItem> items, ReviewOutcome outcome) {
        return (int) items.stream().filter(item -> item.outcome() == outcome).count();
    }

    private static ReviewItem pass(ReviewArea area, String detail) {
        return new ReviewItem(area, ReviewOutcome.PASS, detail);
    }

    private static ReviewItem warning(ReviewArea area, String detail) {
        return new ReviewItem(area, ReviewOutcome.WARNING, detail);
    }

    private static ReviewItem blocker(ReviewArea area, String detail) {
        return new ReviewItem(area, ReviewOutcome.BLOCKER, detail);
    }
}
