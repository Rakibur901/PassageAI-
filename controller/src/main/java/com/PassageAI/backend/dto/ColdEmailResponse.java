package com.PassageAI.backend.dto;

/** Generated cold email subject and plain-text body returned by the AI service. */
public record ColdEmailResponse(
        String subject,
        String body
) {
}
