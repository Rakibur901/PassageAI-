package com.PassageAI.backend.dto;

import com.PassageAI.backend.entity.DegreeLevel;
import com.PassageAI.backend.entity.FundingType;
import com.PassageAI.backend.entity.Scholarship;
import com.PassageAI.backend.entity.University;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

public record ScholarshipResponse(
        UUID id,
        String name,
        String provider,
        String country,
        UUID universityId,
        String universityName,
        FundingType fundingType,
        BigDecimal amount,
        String currency,
        DegreeLevel degreeLevel,
        String eligibility,
        LocalDate deadline,
        String link,
        Instant createdAt,
        Instant updatedAt) {

    /**
     * Must be called inside the service transaction: {@code university} is lazy.
     */
    public static ScholarshipResponse from(Scholarship scholarship) {
        University university = scholarship.getUniversity();
        return new ScholarshipResponse(
                scholarship.getId(),
                scholarship.getName(),
                scholarship.getProvider(),
                scholarship.getCountry(),
                university == null ? null : university.getId(),
                university == null ? null : university.getName(),
                scholarship.getFundingType(),
                scholarship.getAmount(),
                scholarship.getCurrency(),
                scholarship.getDegreeLevel(),
                scholarship.getEligibility(),
                scholarship.getDeadline(),
                scholarship.getLink(),
                scholarship.getCreatedAt(),
                scholarship.getUpdatedAt());
    }
}
