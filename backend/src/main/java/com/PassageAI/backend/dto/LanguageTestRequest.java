package com.PassageAI.backend.dto;

import com.PassageAI.backend.entity.LanguageTestType;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import java.math.BigDecimal;
import java.time.LocalDate;

public record LanguageTestRequest(
        @NotNull(message = "Test type is required")
        LanguageTestType testType,

        @NotNull(message = "Overall score is required")
        @DecimalMin(value = "0.0", message = "Overall score cannot be negative")
        @Digits(integer = 3, fraction = 2, message = "Overall score must have at most 2 decimal places")
        BigDecimal overallScore,

        @NotNull(message = "Test date is required")
        @PastOrPresent(message = "Test date cannot be in the future")
        LocalDate testDate,

        LocalDate expiryDate) {
}
