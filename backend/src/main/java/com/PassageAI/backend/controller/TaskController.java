package com.PassageAI.backend.controller;

import com.PassageAI.backend.dto.TaskResponse;
import com.PassageAI.backend.dto.UpdateTaskStatusRequest;
import com.PassageAI.backend.security.UserPrincipal;
import com.PassageAI.backend.service.TaskService;
import jakarta.validation.Valid;
import java.util.UUID;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Task status updates for the signed-in applicant (F18). */
@RestController
@RequestMapping("/api/tasks")
@PreAuthorize("hasRole('APPLICANT')")
@Validated
public class TaskController {

    private final TaskService taskService;

    public TaskController(TaskService taskService) {
        this.taskService = taskService;
    }

    @PatchMapping("/{id}/status")
    public TaskResponse updateStatus(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable UUID id,
            @Valid @RequestBody UpdateTaskStatusRequest request) {
        return taskService.updateStatus(principal.id(), id, request.status());
    }
}
