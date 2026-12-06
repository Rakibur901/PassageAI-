package com.PassageAI.backend.dto;

import com.PassageAI.backend.entity.DocumentType;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.util.Set;

public record VisaRequirementRequest(
        @NotBlank(message = "Country is required")
        @Size(max = 80, message = "Country must be at most 80 characters")
        String country,

        @NotBlank(message = "Visa type is required")
        @Size(max = 120, message = "Visa type must be at most 120 characters")
        String visaType,

        @DecimalMin(value = "0.0", message = "Minimum funds cannot be negative")
        @Digits(integer = 10, fraction = 2, message = "Minimum funds must have at most 2 decimal places")
        BigDecimal minFundsPerYear,

        @Pattern(regexp = "[A-Za-z]{3}", message = "Currency must be a 3-letter code")
        String currency,

        @Size(max = 20, message = "At most 20 documents can be listed")
        Set<@NotNull(message = "Document type cannot be null") DocumentType> requiredDocuments,

        @Min(value = 0, message = "Processing time cannot be negative")
        @Max(value = 3650, message = "Processing time is too large")
        Integer processingTimeDays,

        boolean interviewRequired,

        @Size(max = 5000, message = "Notes must be at most 5000 characters")
        String notes) {

    public VisaRequirementRequest {
        country = TextNormalizer.trimToNull(country);
        visaType = TextNormalizer.trimToNull(visaType);
        currency = TextNormalizer.upperToNull(currency);
        notes = TextNormalizer.trimToNull(notes);
    }
}
