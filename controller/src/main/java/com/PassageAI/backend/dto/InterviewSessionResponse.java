package com.PassageAI.backend.dto;

import com.PassageAI.backend.entity.Application;
import com.PassageAI.backend.entity.InterviewMessage;
import com.PassageAI.backend.entity.InterviewSession;
import com.PassageAI.backend.entity.InterviewStatus;
import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

/**
 * Full mock visa interview session with its ordered transcript and, once
 * finished, the score and feedback (F15).
 */
public record InterviewSessionResponse(
        UUID id,
        UUID applicationId,
        String universityName,
        String programName,
        String targetIntake,
        InterviewStatus status,
        Instant startedAt,
        Instant endedAt,
        Integer overallScore,
        String feedback,
        List<InterviewMessageResponse> messages) {

    public static InterviewSessionResponse from(InterviewSession session) {
        Application application = session.getApplication();
        List<InterviewMessageResponse> messages = session.getMessages().stream()
                .sorted(Comparator.comparingInt(InterviewMessage::getSequence))
                .map(InterviewMessageResponse::from)
                .toList();
        return new InterviewSessionResponse(
                session.getId(),
                application.getId(),
                application.getUniversity().getName(),
                application.getProgram().getName(),
                application.getTargetIntake(),
                session.getStatus(),
                session.getStartedAt(),
                session.getEndedAt(),
                session.getOverallScore(),
                session.getFeedback(),
                messages);
    }
}
