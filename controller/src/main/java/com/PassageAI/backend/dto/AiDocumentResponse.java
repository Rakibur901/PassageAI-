package com.PassageAI.backend.dto;

/** Response from {@code POST /ai/documents/generate}. */
public record AiDocumentResponse(String content) {
}
