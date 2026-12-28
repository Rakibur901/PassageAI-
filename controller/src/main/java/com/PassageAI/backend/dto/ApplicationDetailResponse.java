package com.PassageAI.backend.dto;

import com.PassageAI.backend.entity.Application;
import com.PassageAI.backend.entity.ApplicationStatus;
import com.PassageAI.backend.entity.TaskStatus;
import java.time.Instant;
import java.util.UUID;

/** Full application view including its generated timeline (F7). */
public record ApplicationDetailResponse(
        UUID id,
        UUID universityId,
        String universityName,
        UUID programId,
        String programName,
        String targetIntake,
        ApplicationStatus status,
        int progressPercent,
        int taskCount,
        int completedTaskCount,
        Instant submittedAt,
        Instant createdAt,
        Instant updatedAt,
        TimelineResponse timeline) {

    public static ApplicationDetailResponse from(Application application) {
        long completed = application.getTimelineTasks().stream()
                .filter(task -> task.getStatus() == TaskStatus.DONE)
                .count();
        return new ApplicationDetailResponse(
                application.getId(),
                application.getUniversity().getId(),
                application.getUniversity().getName(),
                application.getProgram().getId(),
                application.getProgram().getName(),
                application.getTargetIntake(),
                application.getStatus(),
                application.calculateProgress(),
                application.getTimelineTasks().size(),
                (int) completed,
                application.getSubmittedAt(),
                application.getCreatedAt(),
                application.getUpdatedAt(),
                TimelineResponse.from(application));
    }
}
