package com.PassageAI.backend.dto;

import com.PassageAI.backend.entity.AppointmentType;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.Instant;

/** Book an appointment for one of the caller's applications (F17). */
public record CreateAppointmentRequest(
        @NotNull(message = "Appointment type is required")
        AppointmentType type,

        @Size(max = 180, message = "Title must be at most 180 characters")
        String title,

        @Size(max = 200, message = "Location must be at most 200 characters")
        String location,

        @NotNull(message = "Appointment time is required")
        Instant scheduledAt,

        @Size(max = 1000, message = "Notes must be at most 1000 characters")
        String notes) {

    public CreateAppointmentRequest {
        title = trim(title);
        location = trim(location);
        notes = trim(notes);
    }

    private static String trim(String value) {
        return value == null ? null : value.trim();
    }
}
