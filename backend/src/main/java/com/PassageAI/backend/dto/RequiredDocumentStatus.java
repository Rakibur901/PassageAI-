package com.PassageAI.backend.dto;

import com.PassageAI.backend.entity.DocumentType;
import java.util.UUID;

/**
 * One required document type for an application (F10). {@code satisfied} is only
 * true when a valid, unexpired document of that type exists; otherwise
 * {@code note} says what is missing or wrong.
 */
public record RequiredDocumentStatus(
        DocumentType type,
        boolean satisfied,
        UUID documentId,
        String fileName,
        String note) {
}
