package com.PassageAI.backend.dto;

import com.PassageAI.backend.entity.Hospital;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

/** Hospital and all of its departments, used by the detail dialog. */
public record HospitalDetailResponse(
        UUID id,
        String name,
        String country,
        String city,
        String address,
        String website,
        List<DepartmentResponse> departments,
        Instant createdAt,
        Instant updatedAt) {

    public static HospitalDetailResponse from(Hospital hospital,
                                              List<DepartmentResponse> departments) {
        return new HospitalDetailResponse(
                hospital.getId(),
                hospital.getName(),
                hospital.getCountry(),
                hospital.getCity(),
                hospital.getAddress(),
                hospital.getWebsite(),
                List.copyOf(departments),
                hospital.getCreatedAt(),
                hospital.getUpdatedAt());
    }
}
