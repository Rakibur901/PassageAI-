package com.PassageAI.backend.dto;

import com.PassageAI.backend.entity.StandardizedTestType;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import java.math.BigDecimal;
import java.time.LocalDate;

public record StandardizedTestRequest(
        @NotNull(message = "Test type is required")
        StandardizedTestType testType,

        @NotNull(message = "Total score is required")
        @DecimalMin(value = "1.0", message = "Total score must be positive")
        @Digits(integer = 4, fraction = 2, message = "Total score must have at most 2 decimal places")
        BigDecimal totalScore,

        @Digits(integer = 3, fraction = 2, message = "Verbal / Reading & Writing score must have at most 2 decimal places")
        BigDecimal verbalScore,

        @Digits(integer = 3, fraction = 2, message = "Quantitative / Math score must have at most 2 decimal places")
        BigDecimal quantScore,

        @Digits(integer = 1, fraction = 1, message = "Analytical writing score must have at most 1 decimal place")
        BigDecimal writingScore,

        @NotNull(message = "Test date is required")
        @PastOrPresent(message = "Test date cannot be in the future")
        LocalDate testDate,

        LocalDate expiryDate) {
}
