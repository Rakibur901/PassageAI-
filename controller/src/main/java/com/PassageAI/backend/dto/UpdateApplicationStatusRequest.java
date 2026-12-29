package com.PassageAI.backend.dto;

import com.PassageAI.backend.entity.ApplicationStatus;
import jakarta.validation.constraints.NotNull;

/** The next status of one of the caller's applications (F18). */
public record UpdateApplicationStatusRequest(
        @NotNull(message = "Status is required") ApplicationStatus status) {
}
