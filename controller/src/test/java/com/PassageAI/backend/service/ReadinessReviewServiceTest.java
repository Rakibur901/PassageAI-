package com.PassageAI.backend.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.PassageAI.backend.dto.ApplicationProgressResponse;
import com.PassageAI.backend.dto.DocumentCheckResponse;
import com.PassageAI.backend.dto.DocumentCheckStatus;
import com.PassageAI.backend.dto.ProofOfFundsAssessmentResponse;
import com.PassageAI.backend.dto.ReadinessReport;
import com.PassageAI.backend.dto.ReadinessReviewResponse;
import com.PassageAI.backend.dto.ReviewArea;
import com.PassageAI.backend.dto.ReviewOutcome;
import com.PassageAI.backend.dto.ReviewVerdict;
import com.PassageAI.backend.dto.VisaRiskResponse;
import com.PassageAI.backend.entity.ApplicationStatus;
import com.PassageAI.backend.entity.RiskLevel;
import com.PassageAI.backend.exception.ResourceNotFoundException;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class ReadinessReviewServiceTest {

    private static final UUID USER = UUID.randomUUID();
    private static final UUID APPLICATION = UUID.randomUUID();

    @Mock
    private ApplicationService applicationService;
    @Mock
    private ReadinessService readinessService;
    @Mock
    private DocumentValidationService documentValidationService;
    @Mock
    private FinancialService financialService;
    @Mock
    private VisaRiskService visaRiskService;
    @InjectMocks
    private ReadinessReviewService service;

    private int profile;
    private int language;
    private DocumentCheckStatus documents;
    private boolean planSaved;
    private boolean fundsPassed;
    private RiskLevel risk;
    private int overdue;

    @BeforeEach
    void everythingIsReady() {
        profile = 40;
        language = 15;
        documents = DocumentCheckStatus.COMPLETE;
        planSaved = true;
        fundsPassed = true;
        risk = RiskLevel.LOW;
        overdue = 0;
    }

    @Test
    void aCleanApplicationIsReady() {
        ReadinessReviewResponse review = review();

        assertThat(review.verdict()).isEqualTo(ReviewVerdict.READY);
        assertThat(review.blockerCount()).isZero();
        assertThat(review.warningCount()).isZero();
        assertThat(review.items()).extracting(item -> item.area())
                .containsExactly(ReviewArea.values());
        assertThat(review.readinessScore()).isEqualTo(80);
        assertThat(review.universityName()).isEqualTo("King's College London");
    }

    @Test
    void warningsAloneDoNotBlockSubmission() {
        profile = 30;
        documents = DocumentCheckStatus.NEEDS_ATTENTION;
        risk = RiskLevel.MEDIUM;
        overdue = 1;

        ReadinessReviewResponse review = review();

        assertThat(review.verdict()).isEqualTo(ReviewVerdict.READY_WITH_WARNINGS);
        assertThat(review.warningCount()).isEqualTo(4);
        assertThat(detail(review, ReviewArea.TASKS)).isEqualTo("1 task is overdue.");
    }

    @Test
    void everyBlockerIsCounted() {
        language = 0;
        documents = DocumentCheckStatus.MISSING_DOCUMENTS;
        fundsPassed = false;
        risk = RiskLevel.HIGH;

        ReadinessReviewResponse review = review();

        assertThat(review.verdict()).isEqualTo(ReviewVerdict.NOT_READY);
        assertThat(review.blockerCount()).isEqualTo(4);
        assertThat(review.summary()).contains("4 blockers");
    }

    @Test
    void anUnsavedFinancialPlanIsABlocker() {
        planSaved = false;

        assertThat(outcome(review(), ReviewArea.FUNDS)).isEqualTo(ReviewOutcome.BLOCKER);
    }

    @Test
    void anUnknownVisaRequirementIsAWarning() {
        documents = DocumentCheckStatus.NO_REQUIREMENTS;

        assertThat(outcome(review(), ReviewArea.DOCUMENTS)).isEqualTo(ReviewOutcome.WARNING);
    }

    @Test
    void aMissingRiskCheckIsAWarningAndNeverRunsOne() {
        risk = null;

        assertThat(outcome(review(), ReviewArea.VISA_RISK)).isEqualTo(ReviewOutcome.WARNING);
        verify(visaRiskService, never()).assess(any(), any());
    }

    @Test
    void anotherApplicantsApplicationStopsBeforeAnyAssessment() {
        when(applicationService.progress(USER, APPLICATION))
                .thenThrow(new ResourceNotFoundException("Application not found"));

        assertThrows(ResourceNotFoundException.class,
                () -> service.buildReview(USER, APPLICATION));
        verifyNoInteractions(readinessService, documentValidationService,
                financialService, visaRiskService);
    }

    private ReadinessReviewResponse review() {
        when(applicationService.progress(USER, APPLICATION)).thenReturn(
                new ApplicationProgressResponse(APPLICATION, ApplicationStatus.IN_PROGRESS,
                        ApplicationStatus.IN_PROGRESS.nextStatuses(), null, 50, 10, 5, 1, overdue, null, List.of()));
        when(readinessService.calculateReadiness(USER)).thenReturn(new ReadinessReport(
                80, List.of(), Map.of("profile", profile, "language", language)));
        when(documentValidationService.check(USER, APPLICATION)).thenReturn(
                new DocumentCheckResponse(APPLICATION, "King's College London",
                        "MSc Computer Science", "United Kingdom", "Student", documents,
                        "Document summary.", 2, 2, 0, 0, 0, List.of(), List.of()));
        when(financialService.assessProofOfFunds(USER, APPLICATION)).thenReturn(
                new ProofOfFundsAssessmentResponse(APPLICATION, "King's College London",
                        "MSc Computer Science", "United Kingdom", "GBP", 1, planSaved,
                        BigDecimal.TEN, BigDecimal.TEN, BigDecimal.ZERO, BigDecimal.TEN,
                        BigDecimal.ZERO, false, null, null, null, null, null, null,
                        fundsPassed, "Funds summary."));
        when(visaRiskService.findLatest(USER, APPLICATION)).thenReturn(
                Optional.ofNullable(risk).map(level -> new VisaRiskResponse(
                        UUID.randomUUID(), APPLICATION, "King's College London",
                        "MSc Computer Science", 20, level, List.of(), "", Instant.EPOCH)));
        return service.buildReview(USER, APPLICATION);
    }

    private static ReviewOutcome outcome(ReadinessReviewResponse review, ReviewArea area) {
        return review.items().stream().filter(item -> item.area() == area)
                .findFirst().orElseThrow().outcome();
    }

    private static String detail(ReadinessReviewResponse review, ReviewArea area) {
        return review.items().stream().filter(item -> item.area() == area)
                .findFirst().orElseThrow().detail();
    }
}
