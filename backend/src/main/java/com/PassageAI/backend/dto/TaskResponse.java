package com.PassageAI.backend.dto;

import com.PassageAI.backend.entity.Priority;
import com.PassageAI.backend.entity.Task;
import com.PassageAI.backend.entity.TaskCategory;
import com.PassageAI.backend.entity.TaskStatus;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

/**
 * One generated task. {@code status} reports {@code OVERDUE} when the due date
 * has passed and the task is unfinished, so the client never does date maths.
 */
public record TaskResponse(
        UUID id,
        TaskCategory category,
        String title,
        String description,
        LocalDate dueDate,
        Priority priority,
        TaskStatus status,
        boolean overdue,
        Instant completedAt) {

    public static TaskResponse from(Task task) {
        boolean overdue = task.isOverdue();
        return new TaskResponse(
                task.getId(),
                task.getCategory(),
                task.getTitle(),
                task.getDescription(),
                task.getDueDate(),
                task.getPriority(),
                overdue ? TaskStatus.OVERDUE : task.getStatus(),
                overdue,
                task.getCompletedAt());
    }
}
