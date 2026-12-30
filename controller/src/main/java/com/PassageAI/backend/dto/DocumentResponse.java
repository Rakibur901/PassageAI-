package com.PassageAI.backend.dto;

import com.PassageAI.backend.entity.Document;
import com.PassageAI.backend.entity.DocumentType;
import com.PassageAI.backend.entity.ValidationStatus;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

/** Document metadata for the owner. The internal storage key is deliberately absent. */
public record DocumentResponse(
        UUID id,
        DocumentType type,
        String fileName,
        String contentType,
        long sizeBytes,
        LocalDate expiryDate,
        boolean expired,
        ValidationStatus validationStatus,
        String validationNotes,
        boolean localOnly,
        String fileSha256,
        String externalLink,
        Instant createdAt,
        Instant updatedAt) {

    public static DocumentResponse from(Document document) {
        return new DocumentResponse(
                document.getId(),
                document.getType(),
                document.getFileName(),
                document.getContentType(),
                document.getSizeBytes(),
                document.getExpiryDate(),
                document.isExpired(),
                document.getValidationStatus(),
                document.getValidationNotes(),
                document.isLocalOnly(),
                document.getFileSha256(),
                document.getExternalLink(),
                document.getCreatedAt(),
                document.getUpdatedAt());
    }
}
