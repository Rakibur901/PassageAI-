package com.PassageAI.backend.dto;

import com.PassageAI.backend.entity.DegreeLevel;
import com.PassageAI.backend.entity.DemandLevel;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.util.List;

public record OccupationRequest(
        @NotBlank(message = "Title is required")
        @Size(max = 160, message = "Title must be at most 160 characters")
        String title,

        @Size(max = 40, message = "Code must be at most 40 characters")
        String code,

        @Size(max = 5000, message = "Description must be at most 5000 characters")
        String description,

        @Size(max = 50, message = "At most 50 skills can be listed")
        List<@NotBlank(message = "Skill cannot be blank")
             @Size(max = 80, message = "Skill must be at most 80 characters") String> requiredSkills,

        @NotNull(message = "Minimum qualification is required")
        DegreeLevel minQualification,

        @NotNull(message = "Demand level is required")
        DemandLevel demandLevel,

        @DecimalMin(value = "0.0", message = "Average salary cannot be negative")
        @Digits(integer = 10, fraction = 2, message = "Average salary must have at most 2 decimal places")
        BigDecimal averageSalary,

        @Pattern(regexp = "[A-Za-z]{3}", message = "Currency must be a 3-letter code")
        String currency,

        @NotBlank(message = "Country is required")
        @Size(max = 80, message = "Country must be at most 80 characters")
        String country) {

    public OccupationRequest {
        title = TextNormalizer.trimToNull(title);
        code = TextNormalizer.trimToNull(code);
        description = TextNormalizer.trimToNull(description);
        requiredSkills = requiredSkills == null
                ? List.of()
                : requiredSkills.stream().map(TextNormalizer::trimToNull).toList();
        currency = TextNormalizer.upperToNull(currency);
        country = TextNormalizer.trimToNull(country);
    }
}
