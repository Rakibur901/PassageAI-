package com.PassageAI.backend.controller;

import com.PassageAI.backend.dto.ScholarshipSummaryResponse;
import com.PassageAI.backend.security.UserPrincipal;
import com.PassageAI.backend.service.ScholarshipShortlistService;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** The signed-in applicant's scholarship shortlist (F6). */
@RestController
@RequestMapping("/api/applicants/me/shortlist/scholarships")
@PreAuthorize("hasRole('APPLICANT')")
public class ScholarshipShortlistController {

    private final ScholarshipShortlistService shortlistService;

    public ScholarshipShortlistController(ScholarshipShortlistService shortlistService) {
        this.shortlistService = shortlistService;
    }

    @GetMapping
    public List<ScholarshipSummaryResponse> list(
            @AuthenticationPrincipal UserPrincipal principal) {
        return shortlistService.list(principal.id());
    }

    @PostMapping("/{scholarshipId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void add(@AuthenticationPrincipal UserPrincipal principal,
                    @PathVariable UUID scholarshipId) {
        shortlistService.add(principal.id(), scholarshipId);
    }

    @DeleteMapping("/{scholarshipId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void remove(@AuthenticationPrincipal UserPrincipal principal,
                       @PathVariable UUID scholarshipId) {
        shortlistService.remove(principal.id(), scholarshipId);
    }
}
