package com.PassageAI.backend.controller;

import com.PassageAI.backend.dto.UniversitySummaryResponse;
import com.PassageAI.backend.security.UserPrincipal;
import com.PassageAI.backend.service.ShortlistService;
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

/** The signed-in applicant's university shortlist (F3). */
@RestController
@RequestMapping("/api/applicants/me/shortlist/universities")
@PreAuthorize("hasRole('APPLICANT')")
public class ShortlistController {

    private final ShortlistService shortlistService;

    public ShortlistController(ShortlistService shortlistService) {
        this.shortlistService = shortlistService;
    }

    @GetMapping
    public List<UniversitySummaryResponse> list(
            @AuthenticationPrincipal UserPrincipal principal) {
        return shortlistService.list(principal.id());
    }

    @PostMapping("/{universityId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void add(@AuthenticationPrincipal UserPrincipal principal,
                    @PathVariable UUID universityId) {
        shortlistService.add(principal.id(), universityId);
    }

    @DeleteMapping("/{universityId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void remove(@AuthenticationPrincipal UserPrincipal principal,
                       @PathVariable UUID universityId) {
        shortlistService.remove(principal.id(), universityId);
    }
}
