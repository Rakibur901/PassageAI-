package com.PassageAI.backend.dto;

import com.PassageAI.backend.entity.ReferenceDataType;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import org.hibernate.validator.constraints.URL;

/** Create or replace a collection source (F23). */
public record ReferenceSourceRequest(
        @NotBlank(message = "Name is required")
        @Size(max = 160, message = "Name must be at most 160 characters")
        String name,

        @NotBlank(message = "URL is required")
        @Size(max = 500, message = "URL must be at most 500 characters")
        @URL(message = "URL must be valid")
        @Pattern(regexp = "(?i)https?://.*", message = "URL must start with http:// or https://")
        String url,

        @NotNull(message = "Data type is required")
        ReferenceDataType dataType,

        @NotNull(message = "Refresh interval is required")
        @Min(value = 1, message = "Refresh interval must be at least 1 day")
        @Max(value = 365, message = "Refresh interval must be at most 365 days")
        Integer refreshIntervalDays,

        Boolean paused) {

    public ReferenceSourceRequest {
        name = TextNormalizer.trimToNull(name);
        url = TextNormalizer.trimToNull(url);
        paused = Boolean.TRUE.equals(paused);
    }
}
