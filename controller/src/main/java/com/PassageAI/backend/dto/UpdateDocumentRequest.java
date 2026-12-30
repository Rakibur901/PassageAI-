package com.PassageAI.backend.dto;

import com.PassageAI.backend.entity.DocumentType;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;

/**
 * A partial update: send only what changes. An empty request is rejected by the
 * service because a rename needs at least one field.
 */
public record UpdateDocumentRequest(
        @Size(max = 255, message = "File name must be at most 255 characters")
        String fileName,

        DocumentType type,

        LocalDate expiryDate,

        @Size(max = 500, message = "Personal link must be at most 500 characters")
        String externalLink) {

    public UpdateDocumentRequest(String fileName, DocumentType type, LocalDate expiryDate) {
        this(fileName, type, expiryDate, null);
    }

    public UpdateDocumentRequest {
        if (fileName != null) {
            fileName = fileName.trim();
            if (fileName.isEmpty()) {
                fileName = null;
            }
        }
        if (externalLink != null) {
            externalLink = externalLink.trim();
        }
    }
}
