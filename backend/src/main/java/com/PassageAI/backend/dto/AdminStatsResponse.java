package com.PassageAI.backend.dto;

public record AdminStatsResponse(
        long universities,
        long programs,
        long scholarships,
        long occupations,
        long hospitals,
        long departments,
        long visaRequirements) {
}
