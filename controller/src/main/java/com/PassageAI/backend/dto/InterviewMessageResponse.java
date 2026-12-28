package com.PassageAI.backend.dto;

import com.PassageAI.backend.entity.InterviewMessage;
import com.PassageAI.backend.entity.Speaker;
import java.time.Instant;
import java.util.UUID;

/** One transcript message of a mock visa interview (F15). */
public record InterviewMessageResponse(
        UUID id,
        int sequence,
        Speaker speaker,
        String content,
        String feedback,
        Instant createdAt) {

    public static InterviewMessageResponse from(InterviewMessage message) {
        return new InterviewMessageResponse(
                message.getId(),
                message.getSequence(),
                message.getSpeaker(),
                message.getContent(),
                message.getFeedback(),
                message.getCreatedAt());
    }
}
