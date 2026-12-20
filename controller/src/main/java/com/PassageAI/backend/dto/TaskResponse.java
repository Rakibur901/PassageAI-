package com.PassageAI.backend.dto;

import com.PassageAI.backend.entity.Priority;
import com.PassageAI.backend.entity.Task;
import com.PassageAI.backend.entity.TaskCategory;
import com.PassageAI.backend.entity.TaskStatus;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

/**
 * One generated task. {@code status} is the stored state and {@code overdue}
 * reports that the due date passed while the task is unfinished, so the client
 * never does date maths.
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
                task.getStatus(),
                overdue,
                task.getCompletedAt());
    }
}
