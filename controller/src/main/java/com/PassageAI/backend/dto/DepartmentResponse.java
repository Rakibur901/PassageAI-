package com.PassageAI.backend.dto;

import com.PassageAI.backend.entity.Department;
import com.PassageAI.backend.entity.Hospital;
import java.time.Instant;
import java.util.UUID;

public record DepartmentResponse(
        UUID id,
        UUID hospitalId,
        String hospitalName,
        String name,
        String description,
        String services,
        Instant createdAt,
        Instant updatedAt) {

    /**
     * Must be called inside the service transaction: {@code hospital} is lazy.
     */
    public static DepartmentResponse from(Department department) {
        Hospital hospital = department.getHospital();
        return new DepartmentResponse(
                department.getId(),
                hospital.getId(),
                hospital.getName(),
                department.getName(),
                department.getDescription(),
                department.getServices(),
                department.getCreatedAt(),
                department.getUpdatedAt());
    }
}
