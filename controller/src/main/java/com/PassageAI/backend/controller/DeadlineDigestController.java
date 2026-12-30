package com.PassageAI.backend.controller;

import com.PassageAI.backend.dto.DigestPreferenceRequest;
import com.PassageAI.backend.dto.DigestPreferenceResponse;
import com.PassageAI.backend.dto.DigestSendResponse;
import com.PassageAI.backend.security.UserPrincipal;
import com.PassageAI.backend.service.DeadlineDigestService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Opt-in weekly Brevo email deadline digest settings and on-demand trigger. */
@RestController
@RequestMapping("/api/reminders/digest")
@PreAuthorize("hasRole('APPLICANT')")
public class DeadlineDigestController {

    private final DeadlineDigestService digestService;

    public DeadlineDigestController(DeadlineDigestService digestService) {
        this.digestService = digestService;
    }

    @GetMapping
    public DigestPreferenceResponse getPreference(
            @AuthenticationPrincipal UserPrincipal principal) {
        return digestService.getPreference(principal.id());
    }

    @PutMapping
    public DigestPreferenceResponse updatePreference(
            @AuthenticationPrincipal UserPrincipal principal,
            @RequestBody DigestPreferenceRequest request) {
        return digestService.updatePreference(principal.id(), request.enabled());
    }

    @PostMapping("/send-now")
    public DigestSendResponse sendNow(
            @AuthenticationPrincipal UserPrincipal principal) {
        return digestService.sendNow(principal.id());
    }
}
