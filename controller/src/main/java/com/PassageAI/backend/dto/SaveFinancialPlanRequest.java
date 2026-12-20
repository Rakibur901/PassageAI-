package com.PassageAI.backend.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import java.math.BigDecimal;

/**
 * Full replacement of an application's financial plan (F12). Costs that are
 * omitted are treated as zero so a plain cost-line form can send only the
 * fields it edits. Tuition is per year; the other cost lines cover the whole
 * planned duration. Totals are never accepted from the client.
 */
public record SaveFinancialPlanRequest(
        @NotBlank(message = "Currency is required")
        @Pattern(regexp = "[A-Z]{3}", message = "Currency must be a 3-letter code")
        String currency,

        @Min(value = 1, message = "Duration must be at least 1 year")
        @Max(value = 20, message = "Duration must be at most 20 years")
        int durationYears,

        @NotNull(message = "Tuition per year is required")
        @DecimalMin(value = "0.0", message = "Tuition cannot be negative")
        @Digits(integer = 12, fraction = 2, message = "Tuition must have at most 2 decimal places")
        BigDecimal tuitionPerYear,

        @DecimalMin(value = "0.0", message = "Accommodation cannot be negative")
        @Digits(integer = 12, fraction = 2, message = "Accommodation must have at most 2 decimal places")
        BigDecimal accommodation,

        @DecimalMin(value = "0.0", message = "Transportation cannot be negative")
        @Digits(integer = 12, fraction = 2, message = "Transportation must have at most 2 decimal places")
        BigDecimal transportation,

        @DecimalMin(value = "0.0", message = "Living cost cannot be negative")
        @Digits(integer = 12, fraction = 2, message = "Living cost must have at most 2 decimal places")
        BigDecimal livingCost,

        @DecimalMin(value = "0.0", message = "Insurance cannot be negative")
        @Digits(integer = 12, fraction = 2, message = "Insurance must have at most 2 decimal places")
        BigDecimal insurance,

        @DecimalMin(value = "0.0", message = "Visa fees cannot be negative")
        @Digits(integer = 12, fraction = 2, message = "Visa fees must have at most 2 decimal places")
        BigDecimal visaFees,

        @DecimalMin(value = "0.0", message = "Other costs cannot be negative")
        @Digits(integer = 12, fraction = 2, message = "Other costs must have at most 2 decimal places")
        BigDecimal otherCosts,

        @DecimalMin(value = "0.0", message = "Available funds cannot be negative")
        @Digits(integer = 12, fraction = 2, message = "Available funds must have at most 2 decimal places")
        BigDecimal availableFunds,

        @DecimalMin(value = "0.0", message = "Scholarship amount cannot be negative")
        @Digits(integer = 12, fraction = 2, message = "Scholarship amount must have at most 2 decimal places")
        BigDecimal scholarshipAmount) {

    public SaveFinancialPlanRequest {
        currency = TextNormalizer.upperToNull(currency);
        accommodation = moneyOrZero(accommodation);
        transportation = moneyOrZero(transportation);
        livingCost = moneyOrZero(livingCost);
        insurance = moneyOrZero(insurance);
        visaFees = moneyOrZero(visaFees);
        otherCosts = moneyOrZero(otherCosts);
        availableFunds = moneyOrZero(availableFunds);
        scholarshipAmount = moneyOrZero(scholarshipAmount);
    }

    private static BigDecimal moneyOrZero(BigDecimal value) {
        return value == null ? BigDecimal.ZERO : value;
    }
}
