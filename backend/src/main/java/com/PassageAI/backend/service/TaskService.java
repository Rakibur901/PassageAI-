package com.PassageAI.backend.service;

import com.PassageAI.backend.dto.TaskResponse;
import com.PassageAI.backend.entity.Application;
import com.PassageAI.backend.entity.ApplicationStatus;
import com.PassageAI.backend.entity.Task;
import com.PassageAI.backend.entity.TaskStatus;
import com.PassageAI.backend.exception.ApiException;
import com.PassageAI.backend.exception.ResourceNotFoundException;
import com.PassageAI.backend.repository.TaskRepository;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Task status updates (F18). Ownership is resolved through the caller's
 * profile, so another applicant's task is a 404. {@code OVERDUE} is derived
 * from the due date and cannot be set directly.
 */
@Service
public class TaskService {

    private final TaskRepository taskRepository;

    public TaskService(TaskRepository taskRepository) {
        this.taskRepository = taskRepository;
    }

    @Transactional
    public TaskResponse updateStatus(UUID userId, UUID taskId, TaskStatus status) {
        if (status == null || status == TaskStatus.OVERDUE) {
            throw new ApiException(HttpStatus.BAD_REQUEST,
                    "Status must be TODO, IN_PROGRESS or DONE");
        }
        Task task = taskRepository.findByIdAndApplicationProfileUserId(taskId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Task not found"));

        task.changeStatus(status);

        Application application = task.getApplication();
        if (application.getStatus() == ApplicationStatus.DRAFT
                && status != TaskStatus.TODO) {
            application.changeStatus(ApplicationStatus.IN_PROGRESS);
        }
        return TaskResponse.from(task);
    }
}
