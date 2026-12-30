package com.PassageAI.backend.dto;

import java.time.Instant;

/** Current weekly deadline digest settings for the signed-in applicant. */
public record DigestPreferenceResponse(
        boolean enabled,
        Instant lastSentAt,
        boolean emailConfigured) {
}
