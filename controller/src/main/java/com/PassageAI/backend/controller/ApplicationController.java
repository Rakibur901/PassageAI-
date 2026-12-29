package com.PassageAI.backend.controller;

import com.PassageAI.backend.dto.ApplicationDetailResponse;
import com.PassageAI.backend.dto.ApplicationProgressResponse;
import com.PassageAI.backend.dto.ApplicationSummaryResponse;
import com.PassageAI.backend.dto.CreateApplicationRequest;
import com.PassageAI.backend.dto.DocumentCheckResponse;
import com.PassageAI.backend.dto.PageResponse;
import com.PassageAI.backend.dto.ReadinessReviewResponse;
import com.PassageAI.backend.dto.TimelineResponse;
import com.PassageAI.backend.dto.TravelPlanRequest;
import com.PassageAI.backend.dto.TravelPlanResponse;
import com.PassageAI.backend.dto.UpdateApplicationStatusRequest;
import com.PassageAI.backend.security.UserPrincipal;
import com.PassageAI.backend.service.ApplicationService;
import com.PassageAI.backend.service.DocumentValidationService;
import com.PassageAI.backend.service.PlanningService;
import com.PassageAI.backend.service.ReadinessReviewService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** The applicant's applications and generated timelines (F7). */
@RestController
@RequestMapping("/api/applications")
@PreAuthorize("hasRole('APPLICANT')")
@Validated
public class ApplicationController {

    private final ApplicationService applicationService;
    private final DocumentValidationService documentValidationService;
    private final ReadinessReviewService readinessReviewService;
    private final PlanningService planningService;

    public ApplicationController(ApplicationService applicationService,
                                 DocumentValidationService documentValidationService,
                                 ReadinessReviewService readinessReviewService,
                                 PlanningService planningService) {
        this.applicationService = applicationService;
        this.documentValidationService = documentValidationService;
        this.readinessReviewService = readinessReviewService;
        this.planningService = planningService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ApplicationDetailResponse create(
            @AuthenticationPrincipal UserPrincipal principal,
            @Valid @RequestBody CreateApplicationRequest request) {
        return applicationService.create(principal.id(), request);
    }

    @GetMapping
    public PageResponse<ApplicationSummaryResponse> list(
            @AuthenticationPrincipal UserPrincipal principal,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "10") @Min(1) @Max(50) int size) {
        return applicationService.list(principal.id(), page, size);
    }

    @GetMapping("/{id}")
    public ApplicationDetailResponse detail(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable UUID id) {
        return applicationService.detail(principal.id(), id);
    }

    @GetMapping("/{id}/progress")
    public ApplicationProgressResponse progress(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable UUID id) {
        return applicationService.progress(principal.id(), id);
    }

    /** Records the next step, for example submitted or offer received (F18). */
    @PatchMapping("/{id}/status")
    public ApplicationProgressResponse updateStatus(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable UUID id,
            @Valid @RequestBody UpdateApplicationStatusRequest request) {
        return applicationService.updateStatus(principal.id(), id, request.status());
    }

    /**
     * F10 document checklist. The path belongs to the applications resource and
     * the rule lives in the validation service; this method only maps HTTP.
     */
    @GetMapping("/{id}/document-check")
    public DocumentCheckResponse documentCheck(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable UUID id) {
        return documentValidationService.check(principal.id(), id);
    }

    /** F16 final check before submission, combining the other assessments. */
    @GetMapping("/{id}/readiness-review")
    public ReadinessReviewResponse readinessReview(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable UUID id) {
        return readinessReviewService.buildReview(principal.id(), id);
    }

    @GetMapping("/{id}/timeline")
    public TimelineResponse timeline(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable UUID id) {
        return applicationService.timeline(principal.id(), id);
    }

    @PostMapping("/{id}/timeline")
    public TimelineResponse regenerateTimeline(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable UUID id) {
        return applicationService.regenerateTimeline(principal.id(), id);
    }

    /** F19 departure checklist; its tasks are empty until the plan is created. */
    @GetMapping("/{id}/departure-plan")
    public TravelPlanResponse departurePlan(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable UUID id) {
        return planningService.departurePlan(principal.id(), id);
    }

    @PostMapping("/{id}/departure-plan")
    public TravelPlanResponse saveDeparturePlan(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable UUID id,
            @Valid @RequestBody TravelPlanRequest request) {
        return planningService.saveDeparturePlan(principal.id(), id, request.date());
    }

    /** F20 arrival checklist; its tasks are empty until the plan is created. */
    @GetMapping("/{id}/arrival-plan")
    public TravelPlanResponse arrivalPlan(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable UUID id) {
        return planningService.arrivalPlan(principal.id(), id);
    }

    @PostMapping("/{id}/arrival-plan")
    public TravelPlanResponse saveArrivalPlan(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable UUID id,
            @Valid @RequestBody TravelPlanRequest request) {
        return planningService.saveArrivalPlan(principal.id(), id, request.date());
    }
}
