package com.PassageAI.backend.dto;

import com.PassageAI.backend.entity.DegreeLevel;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Past;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Locale;

/**
 * Personal profile fields. Only the full name is required so an applicant can
 * save a partial profile and see the completion percentage grow.
 */
public record UpdateProfileRequest(
        @NotBlank(message = "Full name is required")
        @Size(max = 120, message = "Full name must be at most 120 characters")
        String fullName,

        @Past(message = "Date of birth must be in the past")
        LocalDate dateOfBirth,

        @Size(max = 80, message = "Nationality must be at most 80 characters")
        String nationality,

        @Size(max = 80, message = "Country of residence must be at most 80 characters")
        String countryOfResidence,

        @Size(max = 30, message = "Phone must be at most 30 characters")
        String phone,

        @Size(max = 80, message = "Target country must be at most 80 characters")
        String targetCountry,

        DegreeLevel targetDegreeLevel,

        @Size(max = 120, message = "Target field must be at most 120 characters")
        String targetField,

        @Size(max = 40, message = "Intended intake must be at most 40 characters")
        String intendedIntake,

        @DecimalMin(value = "0.0", message = "Yearly budget cannot be negative")
        @Digits(integer = 10, fraction = 2, message = "Yearly budget must have at most 2 decimal places")
        BigDecimal yearlyBudget,

        @Pattern(regexp = "[A-Za-z]{3}", message = "Budget currency must be a 3-letter code")
        String budgetCurrency) {

    public UpdateProfileRequest {
        fullName = trimToNull(fullName);
        nationality = trimToNull(nationality);
        countryOfResidence = trimToNull(countryOfResidence);
        phone = trimToNull(phone);
        targetCountry = trimToNull(targetCountry);
        targetField = trimToNull(targetField);
        intendedIntake = trimToNull(intendedIntake);
        budgetCurrency = trimToNull(budgetCurrency);
        if (budgetCurrency != null) {
            budgetCurrency = budgetCurrency.toUpperCase(Locale.ROOT);
        }
    }

    private static String trimToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
