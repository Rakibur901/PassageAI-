package com.PassageAI.backend.dto;

import com.PassageAI.backend.entity.AppointmentStatus;
import jakarta.validation.constraints.NotNull;

/** New status for one of the caller's appointments (F17). */
public record UpdateAppointmentStatusRequest(
        @NotNull(message = "Status is required") AppointmentStatus status) {
}
