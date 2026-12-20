package com.PassageAI.backend.dto;

import java.math.BigDecimal;
import java.util.UUID;

/**
 * Proof of funds assessment for one application (F13). Every amount, gap,
 * verdict and summary is calculated by the backend from the F12 plan and the
 * destination {@code VisaRequirement}. {@code meetsVisaMinimum} and the visa
 * amounts are null when no comparable visa minimum is on file.
 */
public record ProofOfFundsAssessmentResponse(
        UUID applicationId,
        String universityName,
        String programName,
        String country,
        String currency,
        int durationYears,
        boolean planSaved,
        BigDecimal totalEstimatedCost,
        BigDecimal availableFunds,
        BigDecimal scholarshipAmount,
        BigDecimal totalFunding,
        BigDecimal fundingGap,
        boolean visaRequirementFound,
        String visaType,
        String visaCurrency,
        BigDecimal visaMinimumPerYear,
        BigDecimal visaMinimumTotal,
        BigDecimal visaFundingGap,
        Boolean meetsVisaMinimum,
        boolean passed,
        String summary) {
}
