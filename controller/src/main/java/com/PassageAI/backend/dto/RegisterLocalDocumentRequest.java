package com.PassageAI.backend.dto;

import com.PassageAI.backend.entity.DocumentType;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;

/**
 * Registers a zero-upload document record verified locally in the user's browser.
 * No raw passport, NID, photo, or financial file bytes are ever transmitted.
 */
public record RegisterLocalDocumentRequest(
        @NotNull(message = "Document type is required")
        DocumentType type,

        @NotBlank(message = "Document name is required")
        @Size(max = 255, message = "Document name must be at most 255 characters")
        String fileName,

        @NotBlank(message = "Content type is required")
        @Size(max = 100, message = "Content type must be at most 100 characters")
        String contentType,

        @Min(value = 1, message = "File size must be positive")
        @Max(value = 10_485_760, message = "File size must be 10 MB or smaller")
        long sizeBytes,

        LocalDate expiryDate,

        @Pattern(regexp = "^[0-9a-f]{64}$", message = "SHA-256 fingerprint must be 64 lowercase hex characters")
        String fileSha256,

        @Size(max = 500, message = "Personal link must be at most 500 characters")
        String externalLink
) {
    public RegisterLocalDocumentRequest {
        fileName = fileName == null ? null : fileName.trim();
        contentType = contentType == null ? null : contentType.trim();
        if (fileSha256 != null) {
            fileSha256 = fileSha256.trim().toLowerCase();
            if (fileSha256.isEmpty()) {
                fileSha256 = null;
            }
        }
        if (externalLink != null) {
            externalLink = externalLink.trim();
            if (externalLink.isEmpty()) {
                externalLink = null;
            }
        }
    }
}
