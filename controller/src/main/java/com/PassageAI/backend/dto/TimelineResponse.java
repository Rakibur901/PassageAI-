package com.PassageAI.backend.dto;

import com.PassageAI.backend.entity.Application;
import com.PassageAI.backend.entity.Task;
import com.PassageAI.backend.entity.TaskStatus;
import com.PassageAI.backend.entity.Timeline;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

/** The generated plan for an application, with tasks ordered by due date. */
public record TimelineResponse(
        UUID id,
        UUID applicationId,
        LocalDate startDate,
        LocalDate targetDate,
        Instant generatedAt,
        List<TaskResponse> tasks,
        TaskResponse nextTask) {

    public static TimelineResponse from(Application application) {
        Timeline timeline = application.getTimeline();
        if (timeline == null) {
            return null;
        }
        List<TaskResponse> tasks = application.getTimelineTasks().stream()
                .sorted(Comparator.comparing(Task::getDueDate).thenComparing(Task::getTitle))
                .map(TaskResponse::from)
                .toList();
        TaskResponse nextTask = tasks.stream()
                .filter(task -> task.status() != TaskStatus.DONE)
                .findFirst()
                .orElse(null);
        return new TimelineResponse(
                timeline.getId(),
                application.getId(),
                timeline.getStartDate(),
                timeline.getTargetDate(),
                timeline.getGeneratedAt(),
                tasks,
                nextTask);
    }
}
