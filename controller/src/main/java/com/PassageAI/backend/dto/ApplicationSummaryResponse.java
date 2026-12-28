package com.PassageAI.backend.dto;

import com.PassageAI.backend.entity.Application;
import com.PassageAI.backend.entity.ApplicationStatus;
import com.PassageAI.backend.entity.Task;
import com.PassageAI.backend.entity.TaskStatus;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.Optional;
import java.util.UUID;

/** Lightweight application row for the applicant's list (F7). */
public record ApplicationSummaryResponse(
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
        LocalDate targetDate,
        String nextTaskTitle,
        LocalDate nextTaskDueDate,
        Instant submittedAt,
        Instant createdAt,
        Instant updatedAt) {

    public static ApplicationSummaryResponse from(Application application) {
        long completed = application.getTimelineTasks().stream()
                .filter(task -> task.getStatus() == TaskStatus.DONE)
                .count();
        Optional<Task> nextTask = application.getTimelineTasks().stream()
                .filter(task -> task.getStatus() != TaskStatus.DONE)
                .min(Comparator.comparing(Task::getDueDate).thenComparing(Task::getTitle));
        return new ApplicationSummaryResponse(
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
                application.getTargetDate(),
                nextTask.map(Task::getTitle).orElse(null),
                nextTask.map(Task::getDueDate).orElse(null),
                application.getSubmittedAt(),
                application.getCreatedAt(),
                application.getUpdatedAt());
    }
}
