package com.PassageAI.backend.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.UUID;

public record DepartmentRequest(
        @NotNull(message = "Hospital is required")
        UUID hospitalId,

        @NotBlank(message = "Name is required")
        @Size(max = 160, message = "Name must be at most 160 characters")
        String name,

        @Size(max = 5000, message = "Description must be at most 5000 characters")
        String description,

        @Size(max = 5000, message = "Services must be at most 5000 characters")
        String services) {

    public DepartmentRequest {
        name = TextNormalizer.trimToNull(name);
        description = TextNormalizer.trimToNull(description);
        services = TextNormalizer.trimToNull(services);
    }
}
