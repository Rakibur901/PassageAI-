package com.PassageAI.backend.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.UUID;

/** Create an application for one university program (F7). */
public record CreateApplicationRequest(
        @NotNull(message = "University is required")
        UUID universityId,

        @NotNull(message = "Program is required")
        UUID programId,

        @NotBlank(message = "Target intake is required")
        @Size(max = 40, message = "Target intake must be at most 40 characters")
        String targetIntake) {

    public CreateApplicationRequest {
        if (targetIntake != null) {
            targetIntake = targetIntake.trim();
        }
    }
}
