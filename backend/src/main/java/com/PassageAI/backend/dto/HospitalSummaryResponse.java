package com.PassageAI.backend.dto;

import com.PassageAI.backend.entity.Hospital;
import java.time.Instant;
import java.util.UUID;

/** Card-sized hospital view for the F5 search results. */
public record HospitalSummaryResponse(
        UUID id,
        String name,
        String country,
        String city,
        String address,
        String website,
        long departmentCount,
        Instant createdAt,
        Instant updatedAt) {

    public static HospitalSummaryResponse from(Hospital hospital, long departmentCount) {
        return new HospitalSummaryResponse(
                hospital.getId(),
                hospital.getName(),
                hospital.getCountry(),
                hospital.getCity(),
                hospital.getAddress(),
                hospital.getWebsite(),
                departmentCount,
                hospital.getCreatedAt(),
                hospital.getUpdatedAt());
    }
}
