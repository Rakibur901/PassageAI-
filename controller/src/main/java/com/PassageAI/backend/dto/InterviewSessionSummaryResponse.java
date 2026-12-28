package com.PassageAI.backend.dto;

import com.PassageAI.backend.entity.InterviewSession;
import com.PassageAI.backend.entity.InterviewStatus;
import java.time.Instant;
import java.util.UUID;

/** List row for one of an application's mock visa interview sessions (F15). */
public record InterviewSessionSummaryResponse(
        UUID id,
        UUID applicationId,
        InterviewStatus status,
        Instant startedAt,
        Instant endedAt,
        Integer overallScore) {

    public static InterviewSessionSummaryResponse from(InterviewSession session) {
        return new InterviewSessionSummaryResponse(
                session.getId(),
                session.getApplication().getId(),
                session.getStatus(),
                session.getStartedAt(),
                session.getEndedAt(),
                session.getOverallScore());
    }
}
