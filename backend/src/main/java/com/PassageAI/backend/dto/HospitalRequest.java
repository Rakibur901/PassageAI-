package com.PassageAI.backend.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.hibernate.validator.constraints.URL;

public record HospitalRequest(
        @NotBlank(message = "Name is required")
        @Size(max = 180, message = "Name must be at most 180 characters")
        String name,

        @NotBlank(message = "Country is required")
        @Size(max = 80, message = "Country must be at most 80 characters")
        String country,

        @NotBlank(message = "City is required")
        @Size(max = 80, message = "City must be at most 80 characters")
        String city,

        @Size(max = 255, message = "Address must be at most 255 characters")
        String address,

        @URL(message = "Website must be a valid URL")
        @Size(max = 255, message = "Website must be at most 255 characters")
        String website) {

    public HospitalRequest {
        name = TextNormalizer.trimToNull(name);
        country = TextNormalizer.trimToNull(country);
        city = TextNormalizer.trimToNull(city);
        address = TextNormalizer.trimToNull(address);
        website = TextNormalizer.trimToNull(website);
    }
}
