package com.PassageAI.backend.dto;

import java.time.Instant;

/** Summary returned after sending a deadline digest email on demand. */
public record DigestSendResponse(
        int taskCount,
        int scholarshipCount,
        Instant sentAt,
        boolean emailConfigured,
        String message) {
}
