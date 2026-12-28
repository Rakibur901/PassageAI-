package com.PassageAI.backend.dto;

import com.PassageAI.backend.entity.Application;
import com.PassageAI.backend.entity.Task;
import com.PassageAI.backend.entity.TaskCategory;
import com.PassageAI.backend.entity.TaskStatus;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

/**
 * Departure or arrival checklist of one application (F19, F20). {@code tasks} is
 * empty until the plan is created. {@code documentsToCarry} is only filled for
 * the departure plan and follows the F10 document checklist.
 */
public record TravelPlanResponse(
        UUID applicationId,
        String universityName,
        String city,
        String country,
        LocalDate departureDate,
        LocalDate arrivalDate,
        int progressPercent,
        int taskCount,
        int completedTaskCount,
        List<TaskResponse> tasks,
        List<RequiredDocumentStatus> documentsToCarry) {

    public static TravelPlanResponse from(Application application, TaskCategory category,
                                          List<RequiredDocumentStatus> documentsToCarry) {
        List<Task> tasks = application.getTasksIn(category);
        return new TravelPlanResponse(
                application.getId(),
                application.getUniversity().getName(),
                application.getUniversity().getCity(),
                application.getUniversity().getCountry(),
                application.getDepartureDate(),
                application.getArrivalDate(),
                Application.percentDone(tasks),
                tasks.size(),
                (int) tasks.stream()
                        .filter(task -> task.getStatus() == TaskStatus.DONE)
                        .count(),
                tasks.stream()
                        .sorted(Comparator.comparing(Task::getDueDate)
                                .thenComparing(Task::getTitle))
                        .map(TaskResponse::from)
                        .toList(),
                documentsToCarry);
    }
}
