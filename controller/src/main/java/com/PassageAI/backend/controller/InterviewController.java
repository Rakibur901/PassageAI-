package com.PassageAI.backend.controller;

import com.PassageAI.backend.dto.InterviewAnswerRequest;
import com.PassageAI.backend.dto.InterviewSessionResponse;
import com.PassageAI.backend.dto.InterviewSessionSummaryResponse;
import com.PassageAI.backend.dto.PageResponse;
import com.PassageAI.backend.security.UserPrincipal;
import com.PassageAI.backend.service.InterviewService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Mock visa interview sessions and their transcript (F15). */
@RestController
@RequestMapping("/api")
@PreAuthorize("hasRole('APPLICANT')")
@Validated
public class InterviewController {

    private final InterviewService interviewService;

    public InterviewController(InterviewService interviewService) {
        this.interviewService = interviewService;
    }

    @PostMapping("/applications/{applicationId}/interviews")
    @ResponseStatus(HttpStatus.CREATED)
    public InterviewSessionResponse start(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable UUID applicationId) {
        return interviewService.start(principal.id(), applicationId);
    }

    @GetMapping("/applications/{applicationId}/interviews")
    public PageResponse<InterviewSessionSummaryResponse> list(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable UUID applicationId,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "10") @Min(1) @Max(50) int size) {
        return interviewService.list(principal.id(), applicationId, page, size);
    }

    @GetMapping("/interviews/{id}")
    public InterviewSessionResponse get(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable UUID id) {
        return interviewService.get(principal.id(), id);
    }

    @PostMapping("/interviews/{id}/answer")
    public InterviewSessionResponse answer(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable UUID id,
            @Valid @RequestBody InterviewAnswerRequest request) {
        return interviewService.answer(principal.id(), id, request);
    }

    @PostMapping("/interviews/{id}/finish")
    public InterviewSessionResponse finish(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable UUID id) {
        return interviewService.finish(principal.id(), id);
    }
}
