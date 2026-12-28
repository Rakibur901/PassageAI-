package com.PassageAI.backend.dto;

import java.util.List;
import java.util.Map;

/**
 * Wire request for {@code POST /ai/interview/next} and
 * {@code POST /ai/interview/feedback} (F15). The maps follow
 * {@code docs/ai-service-contract.md}.
 */
public record AiInterviewRequest(
        Map<String, Object> visaContext,
        List<AiInterviewMessage> messages) {
}
