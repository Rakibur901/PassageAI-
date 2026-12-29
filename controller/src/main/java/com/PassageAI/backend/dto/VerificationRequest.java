package com.PassageAI.backend.dto;

import com.PassageAI.backend.entity.VerificationStatus;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** The result of checking one reference record (F24). */
public record VerificationRequest(
        @NotNull(message = "Status is required")
        VerificationStatus status,

        @Size(max = 500, message = "Notes must be at most 500 characters")
        String notes) {

    public VerificationRequest {
        notes = TextNormalizer.trimToNull(notes);
    }
}
