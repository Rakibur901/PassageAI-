package com.PassageAI.backend.dto;

/** One message sent to the Python interview endpoints (F15). */
public record AiInterviewMessage(String speaker, String content) {
}
