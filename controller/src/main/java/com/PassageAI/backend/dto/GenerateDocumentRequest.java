package com.PassageAI.backend.dto;

import com.PassageAI.backend.entity.GeneratedDocType;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.UUID;

/** Request to generate one new document version from the applicant's profile. */
public record GenerateDocumentRequest(
        @NotNull(message = "Document type is required")
        GeneratedDocType docType,

        UUID applicationId,

        @Size(max = 1000, message = "Extra notes must be at most 1000 characters")
        String extraNotes) {

    public GenerateDocumentRequest {
        if (extraNotes != null) {
            extraNotes = extraNotes.trim();
            if (extraNotes.isEmpty()) {
                extraNotes = null;
            }
        }
    }
}
