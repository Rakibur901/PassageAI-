package com.PassageAI.backend.dto;

import com.PassageAI.backend.entity.University;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/**
 * Card-sized view of a university. Programme aggregates are supplied by the
 * service so searching never loads whole programme lists.
 */
public record UniversitySummaryResponse(
        UUID id,
        String name,
        String country,
        String city,
        String website,
        Integer ranking,
        String description,
        boolean active,
        long programCount,
        BigDecimal minTuitionPerYear,
        String tuitionCurrency,
        Instant createdAt,
        Instant updatedAt) {

    public static UniversitySummaryResponse from(University university, long programCount,
                                                 BigDecimal minTuitionPerYear,
                                                 String tuitionCurrency) {
        return new UniversitySummaryResponse(
                university.getId(),
                university.getName(),
                university.getCountry(),
                university.getCity(),
                university.getWebsite(),
                university.getRanking(),
                university.getDescription(),
                university.isActive(),
                programCount,
                minTuitionPerYear,
                tuitionCurrency,
                university.getCreatedAt(),
                university.getUpdatedAt());
    }
}
