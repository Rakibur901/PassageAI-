package com.PassageAI.backend.dto;

import com.PassageAI.backend.entity.Hospital;
import java.time.Instant;
import java.util.UUID;

public record HospitalResponse(
        UUID id,
        String name,
        String country,
        String city,
        String address,
        String website,
        Instant createdAt,
        Instant updatedAt) {

    public static HospitalResponse from(Hospital hospital) {
        return new HospitalResponse(
                hospital.getId(),
                hospital.getName(),
                hospital.getCountry(),
                hospital.getCity(),
                hospital.getAddress(),
                hospital.getWebsite(),
                hospital.getCreatedAt(),
                hospital.getUpdatedAt());
    }
}
