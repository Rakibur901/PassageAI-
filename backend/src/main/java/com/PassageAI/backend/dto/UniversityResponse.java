package com.PassageAI.backend.dto;

import com.PassageAI.backend.entity.University;
import java.time.Instant;
import java.util.UUID;

public record UniversityResponse(
        UUID id,
        String name,
        String country,
        String city,
        String website,
        Integer ranking,
        String description,
        boolean active,
        Instant createdAt,
        Instant updatedAt) {

    public static UniversityResponse from(University university) {
        return new UniversityResponse(
                university.getId(),
                university.getName(),
                university.getCountry(),
                university.getCity(),
                university.getWebsite(),
                university.getRanking(),
                university.getDescription(),
                university.isActive(),
                university.getCreatedAt(),
                university.getUpdatedAt());
    }
}
