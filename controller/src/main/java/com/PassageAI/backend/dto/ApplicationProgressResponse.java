package com.PassageAI.backend.dto;

import com.PassageAI.backend.entity.Application;
import com.PassageAI.backend.entity.ApplicationStatus;
import com.PassageAI.backend.entity.Task;
import com.PassageAI.backend.entity.TaskStatus;
import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

/**
 * Server-side view of how far an application has progressed (F18): the
 * percentage, the task counts, the next task still to do and the statuses the
 * applicant can record next.
 */
public record ApplicationProgressResponse(
        UUID applicationId,
        ApplicationStatus status,
        List<ApplicationStatus> nextStatuses,
        Instant submittedAt,
        int progressPercent,
        int taskCount,
        int completedTaskCount,
        int inProgressTaskCount,
        int overdueTaskCount,
        TaskResponse nextTask,
        List<TaskResponse> tasks) {

    public static ApplicationProgressResponse from(Application application) {
        int completed = 0;
        int inProgress = 0;
        int overdue = 0;
        Task next = null;
        for (Task task : application.getTimelineTasks()) {
            if (task.getStatus() == TaskStatus.DONE) {
                completed++;
            }
            if (task.getStatus() == TaskStatus.IN_PROGRESS) {
                inProgress++;
            }
            if (task.isOverdue()) {
                overdue++;
            }
            if (task.getStatus() != TaskStatus.DONE) {
                if (next == null || Comparator.comparing(Task::getDueDate)
                        .thenComparing(Task::getTitle).compare(task, next) < 0) {
                    next = task;
                }
            }
        }
        return new ApplicationProgressResponse(
                application.getId(),
                application.getStatus(),
                application.getStatus().nextStatuses(),
                application.getSubmittedAt(),
                application.calculateProgress(),
                application.getTimelineTasks().size(),
                completed,
                inProgress,
                overdue,
                next == null ? null : TaskResponse.from(next),
                application.getTimelineTasks().stream()
                        .sorted(Comparator.comparing(Task::getDueDate)
                                .thenComparing(Task::getTitle))
                        .map(TaskResponse::from)
                        .toList());
    }
}
