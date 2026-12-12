package com.PassageAI.backend.dto;

import com.PassageAI.backend.entity.TaskStatus;
import jakarta.validation.constraints.NotNull;

/** New stored status for one of the caller's tasks (F18). */
public record UpdateTaskStatusRequest(
        @NotNull(message = "Status is required") TaskStatus status) {
}
