package com.PassageAI.backend.dto;

import com.PassageAI.backend.entity.DegreeLevel;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

public record ProgramRequest(
        @NotNull(message = "University is required")
        UUID universityId,

        @NotBlank(message = "Name is required")
        @Size(max = 180, message = "Name must be at most 180 characters")
        String name,

        @NotNull(message = "Degree level is required")
        DegreeLevel degreeLevel,

        @NotBlank(message = "Field is required")
        @Size(max = 120, message = "Field must be at most 120 characters")
        String field,

        @Positive(message = "Duration must be positive")
        @Max(value = 120, message = "Duration must be at most 120 months")
        int durationMonths,

        @NotNull(message = "Tuition is required")
        @DecimalMin(value = "0.0", message = "Tuition cannot be negative")
        @Digits(integer = 10, fraction = 2, message = "Tuition must have at most 2 decimal places")
        BigDecimal tuitionPerYear,

        @NotBlank(message = "Currency is required")
        @Pattern(regexp = "[A-Za-z]{3}", message = "Currency must be a 3-letter code")
        String currency,

        @DecimalMin(value = "0.0", message = "Minimum GPA cannot be negative")
        @DecimalMax(value = "4.0", message = "Minimum GPA cannot exceed 4.0")
        @Digits(integer = 1, fraction = 2, message = "Minimum GPA must have at most 2 decimal places")
        BigDecimal minGpa,

        @DecimalMin(value = "0.0", message = "Minimum language score cannot be negative")
        @DecimalMax(value = "999.9", message = "Minimum language score is too large")
        @Digits(integer = 3, fraction = 1, message = "Minimum language score must have at most 1 decimal place")
        BigDecimal minLanguageScore,

        @Size(max = 40, message = "Intake must be at most 40 characters")
        String intake,

        LocalDate applicationDeadline) {

    public ProgramRequest {
        name = TextNormalizer.trimToNull(name);
        field = TextNormalizer.trimToNull(field);
        currency = TextNormalizer.upperToNull(currency);
        intake = TextNormalizer.trimToNull(intake);
    }
}
