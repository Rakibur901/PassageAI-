package com.PassageAI.backend.dto;

import com.PassageAI.backend.entity.DegreeLevel;
import com.PassageAI.backend.entity.DemandLevel;
import com.PassageAI.backend.entity.Occupation;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record OccupationResponse(
        UUID id,
        String title,
        String code,
        String description,
        List<String> requiredSkills,
        DegreeLevel minQualification,
        DemandLevel demandLevel,
        BigDecimal averageSalary,
        String currency,
        String country,
        Instant createdAt,
        Instant updatedAt) {

    public static OccupationResponse from(Occupation occupation) {
        return new OccupationResponse(
                occupation.getId(),
                occupation.getTitle(),
                occupation.getCode(),
                occupation.getDescription(),
                List.copyOf(occupation.getRequiredSkills()),
                occupation.getMinQualification(),
                occupation.getDemandLevel(),
                occupation.getAverageSalary(),
                occupation.getCurrency(),
                occupation.getCountry(),
                occupation.getCreatedAt(),
                occupation.getUpdatedAt());
    }
}
