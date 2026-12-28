package com.PassageAI.backend.dto;

import java.util.Map;

/**
 * Wire request for {@code POST /ai/documents/generate} (F11). The maps mirror
 * {@code docs/ai-service-contract.md} so the backend controls exactly which
 * profile fields are sent to the Python service.
 */
public record AiDocumentRequest(
        String documentType,
        Map<String, Object> profile,
        Map<String, Object> application,
        String extraNotes) {
}
