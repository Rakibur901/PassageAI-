package com.PassageAI.backend.dto;

import com.PassageAI.backend.entity.DegreeLevel;
import com.PassageAI.backend.entity.FundingType;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;
import org.hibernate.validator.constraints.URL;

public record ScholarshipRequest(
        @NotBlank(message = "Name is required")
        @Size(max = 180, message = "Name must be at most 180 characters")
        String name,

        @NotBlank(message = "Provider is required")
        @Size(max = 180, message = "Provider must be at most 180 characters")
        String provider,

        @NotBlank(message = "Country is required")
        @Size(max = 80, message = "Country must be at most 80 characters")
        String country,

        UUID universityId,

        @NotNull(message = "Funding type is required")
        FundingType fundingType,

        @NotNull(message = "Amount is required")
        @DecimalMin(value = "0.0", message = "Amount cannot be negative")
        @Digits(integer = 10, fraction = 2, message = "Amount must have at most 2 decimal places")
        BigDecimal amount,

        @NotBlank(message = "Currency is required")
        @Pattern(regexp = "[A-Za-z]{3}", message = "Currency must be a 3-letter code")
        String currency,

        @NotNull(message = "Degree level is required")
        DegreeLevel degreeLevel,

        @Size(max = 5000, message = "Eligibility must be at most 5000 characters")
        String eligibility,

        @NotNull(message = "Deadline is required")
        LocalDate deadline,

        @URL(message = "Link must be a valid URL")
        @Size(max = 255, message = "Link must be at most 255 characters")
        String link) {

    public ScholarshipRequest {
        name = TextNormalizer.trimToNull(name);
        provider = TextNormalizer.trimToNull(provider);
        country = TextNormalizer.trimToNull(country);
        currency = TextNormalizer.upperToNull(currency);
        eligibility = TextNormalizer.trimToNull(eligibility);
        link = TextNormalizer.trimToNull(link);
    }
}
