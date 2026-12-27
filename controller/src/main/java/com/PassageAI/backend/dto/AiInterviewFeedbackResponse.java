package com.PassageAI.backend.dto;

/** Response from {@code POST /ai/interview/feedback}. */
public record AiInterviewFeedbackResponse(int score, String feedback) {
}
