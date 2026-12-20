package com.PassageAI.backend.dto;

import com.PassageAI.backend.entity.DegreeLevel;
import com.PassageAI.backend.entity.FundingType;
import com.PassageAI.backend.entity.Scholarship;
import com.PassageAI.backend.entity.University;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

/**
 * Flat scholarship view for applicants. Deadline flags are computed by the
 * service so every client agrees on what "open" and "closing soon" mean.
 */
public record ScholarshipSummaryResponse(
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
        boolean open,
        boolean closingSoon,
        long daysUntilDeadline,
        Instant createdAt,
        Instant updatedAt) {

    /**
     * Must be called inside the service transaction: {@code university} is lazy.
     */
    public static ScholarshipSummaryResponse from(Scholarship scholarship,
                                                  boolean open,
                                                  boolean closingSoon,
                                                  long daysUntilDeadline) {
        University university = scholarship.getUniversity();
        return new ScholarshipSummaryResponse(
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
                open,
                closingSoon,
                daysUntilDeadline,
                scholarship.getCreatedAt(),
                scholarship.getUpdatedAt());
    }
}
