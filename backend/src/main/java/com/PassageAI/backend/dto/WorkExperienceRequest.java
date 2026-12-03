package com.PassageAI.backend.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;

public record WorkExperienceRequest(
        @NotBlank(message = "Employer is required")
        @Size(max = 160, message = "Employer must be at most 160 characters")
        String employer,

        @NotBlank(message = "Job title is required")
        @Size(max = 120, message = "Job title must be at most 120 characters")
        String jobTitle,

        @NotNull(message = "Start date is required")
        @PastOrPresent(message = "Start date cannot be in the future")
        LocalDate startDate,

        @PastOrPresent(message = "End date cannot be in the future")
        LocalDate endDate,

        boolean current,

        @Size(max = 2000, message = "Description must be at most 2000 characters")
        String description) {

    public WorkExperienceRequest {
        employer = trimToNull(employer);
        jobTitle = trimToNull(jobTitle);
        description = trimToNull(description);
    }

    private static String trimToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
