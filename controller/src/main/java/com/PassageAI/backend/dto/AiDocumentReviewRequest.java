package com.PassageAI.backend.dto;

/** Payload sent from Spring Boot to the Python AI service (/ai/documents/review). */
public record AiDocumentReviewRequest(
        String documentType,
        String reviewMode,
        String content,
        String targetUniversity,
        String targetProgram
) {
}
