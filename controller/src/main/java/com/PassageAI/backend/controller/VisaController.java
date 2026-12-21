package com.PassageAI.backend.controller;

import com.PassageAI.backend.dto.VisaRiskResponse;
import com.PassageAI.backend.security.UserPrincipal;
import com.PassageAI.backend.service.VisaRiskService;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Visa risk assessments for the applicant's applications (F14). */
@RestController
@RequestMapping("/api/applications/{applicationId}/visa-risk")
@PreAuthorize("hasRole('APPLICANT')")
@Validated
public class VisaController {

    private final VisaRiskService visaRiskService;

    public VisaController(VisaRiskService visaRiskService) {
        this.visaRiskService = visaRiskService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public VisaRiskResponse assess(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable UUID applicationId) {
        return visaRiskService.assess(principal.id(), applicationId);
    }

    @GetMapping
    public VisaRiskResponse latest(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable UUID applicationId) {
        return visaRiskService.latest(principal.id(), applicationId);
    }
}
