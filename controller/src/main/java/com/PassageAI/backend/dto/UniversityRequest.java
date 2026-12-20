package com.PassageAI.backend.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import org.hibernate.validator.constraints.URL;

public record UniversityRequest(
        @NotBlank(message = "Name is required")
        @Size(max = 180, message = "Name must be at most 180 characters")
        String name,

        @NotBlank(message = "Country is required")
        @Size(max = 80, message = "Country must be at most 80 characters")
        String country,

        @NotBlank(message = "City is required")
        @Size(max = 80, message = "City must be at most 80 characters")
        String city,

        @URL(message = "Website must be a valid URL")
        @Size(max = 255, message = "Website must be at most 255 characters")
        String website,

        @Positive(message = "Ranking must be positive")
        Integer ranking,

        @Size(max = 5000, message = "Description must be at most 5000 characters")
        String description,

        Boolean active) {

    public UniversityRequest {
        name = TextNormalizer.trimToNull(name);
        country = TextNormalizer.trimToNull(country);
        city = TextNormalizer.trimToNull(city);
        website = TextNormalizer.trimToNull(website);
        description = TextNormalizer.trimToNull(description);
        active = active == null ? Boolean.TRUE : active;
    }
}
