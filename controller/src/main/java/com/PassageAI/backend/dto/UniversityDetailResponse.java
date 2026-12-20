package com.PassageAI.backend.dto;

import com.PassageAI.backend.entity.University;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

/** University with every programme and the applicant's eligibility per programme. */
public record UniversityDetailResponse(
        UUID id,
        String name,
        String country,
        String city,
        String website,
        Integer ranking,
        String description,
        boolean active,
        List<UniversityProgramResponse> programs,
        long programCount,
        BigDecimal minTuitionPerYear,
        String tuitionCurrency,
        Instant createdAt,
        Instant updatedAt) {

    public static UniversityDetailResponse from(University university,
                                                List<UniversityProgramResponse> programs) {
        BigDecimal minTuition = programs.stream()
                .map(UniversityProgramResponse::tuitionPerYear)
                .filter(amount -> amount != null)
                .min(BigDecimal::compareTo)
                .orElse(null);
        String currency = programs.stream()
                .filter(program -> minTuition != null
                        && minTuition.compareTo(program.tuitionPerYear()) == 0)
                .map(UniversityProgramResponse::currency)
                .findFirst()
                .orElse(null);

        return new UniversityDetailResponse(
                university.getId(),
                university.getName(),
                university.getCountry(),
                university.getCity(),
                university.getWebsite(),
                university.getRanking(),
                university.getDescription(),
                university.isActive(),
                List.copyOf(programs),
                programs.size(),
                minTuition,
                currency,
                university.getCreatedAt(),
                university.getUpdatedAt());
    }
}
