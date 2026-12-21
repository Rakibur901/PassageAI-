package com.PassageAI.backend.dto;

import com.PassageAI.backend.entity.RiskLevel;

/** One triggered factor of a saved F14 visa risk assessment. */
public record RiskFactorResponse(
        String category,
        String description,
        RiskLevel severity) {
}
