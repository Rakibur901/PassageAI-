package com.PassageAI.backend.controller;

import com.PassageAI.backend.dto.FinancialPlanResponse;
import com.PassageAI.backend.dto.ProofOfFundsAssessmentResponse;
import com.PassageAI.backend.dto.SaveFinancialPlanRequest;
import com.PassageAI.backend.security.UserPrincipal;
import com.PassageAI.backend.service.FinancialService;
import jakarta.validation.Valid;
import java.util.UUID;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Applicant relocation cost plans (F12) and proof of funds assessment (F13). */
@RestController
@RequestMapping("/api/applications/{applicationId}/financial-plan")
@PreAuthorize("hasRole('APPLICANT')")
@Validated
public class FinancialController {

    private final FinancialService financialService;

    public FinancialController(FinancialService financialService) {
        this.financialService = financialService;
    }

    @GetMapping
    public FinancialPlanResponse getPlan(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable UUID applicationId) {
        return financialService.getPlan(principal.id(), applicationId);
    }

    @PutMapping
    public FinancialPlanResponse savePlan(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable UUID applicationId,
            @Valid @RequestBody SaveFinancialPlanRequest request) {
        return financialService.savePlan(principal.id(), applicationId, request);
    }

    @GetMapping("/assessment")
    public ProofOfFundsAssessmentResponse assessProofOfFunds(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable UUID applicationId) {
        return financialService.assessProofOfFunds(principal.id(), applicationId);
    }
}
