package com.PassageAI.backend.dto;

import com.PassageAI.backend.entity.DegreeLevel;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.LocalDate;

public record EducationRequest(
        @NotBlank(message = "Institution is required")
        @Size(max = 160, message = "Institution must be at most 160 characters")
        String institution,

        @NotNull(message = "Degree level is required")
        DegreeLevel degreeLevel,

        @NotBlank(message = "Field of study is required")
        @Size(max = 120, message = "Field of study must be at most 120 characters")
        String fieldOfStudy,

        @Size(max = 80, message = "Country must be at most 80 characters")
        String country,

        @NotNull(message = "Start date is required")
        LocalDate startDate,

        LocalDate endDate,

        @DecimalMin(value = "0.0", message = "GPA cannot be negative")
        @Digits(integer = 3, fraction = 2, message = "GPA must have at most 2 decimal places")
        BigDecimal gpa,

        @DecimalMin(value = "0.0", inclusive = false, message = "Grading scale must be greater than 0")
        @Digits(integer = 3, fraction = 2, message = "Grading scale must have at most 2 decimal places")
        BigDecimal gradingScale) {

    public EducationRequest {
        institution = trimToNull(institution);
        fieldOfStudy = trimToNull(fieldOfStudy);
        country = trimToNull(country);
    }

    private static String trimToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
