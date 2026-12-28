package com.PassageAI.backend.dto;

import com.PassageAI.backend.entity.RiskLevel;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * Saved F14 visa risk assessment for one application. Every score, level,
 * factor and recommendation is calculated by the backend and stored with the
 * run; the page never derives risk rules itself.
 */
public record VisaRiskResponse(
        UUID id,
        UUID applicationId,
        String universityName,
        String programName,
        int riskScore,
        RiskLevel riskLevel,
        List<RiskFactorResponse> riskFactors,
        String recommendations,
        Instant assessedAt) {
}
