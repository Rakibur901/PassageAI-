package com.PassageAI.backend.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.util.UUID;

/** User-facing request to audit/score an SOP, cover letter, or motivation letter. */
public record ReviewDocumentRequest(
        String docType,

        @NotBlank(message = "Paste your draft text to review")
        @Size(min = 40, max = 20000, message = "Draft must be between 40 and 20,000 characters")
        String content,

        UUID applicationId,

        @Size(max = 180)
        String targetUniversity,

        @Size(max = 180)
        String targetProgram,

        String reviewMode
) {
    public ReviewDocumentRequest {
        docType = (docType == null || docType.isBlank()) ? "SOP" : docType.trim();
        content = content == null ? null : content.trim();
        reviewMode = "CV".equalsIgnoreCase(reviewMode) ? "CV" : "ESSAY";
    }
}
