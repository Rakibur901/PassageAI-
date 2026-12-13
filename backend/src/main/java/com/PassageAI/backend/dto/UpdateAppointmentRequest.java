package com.PassageAI.backend.dto;

import com.PassageAI.backend.entity.AppointmentType;
import jakarta.validation.constraints.Size;
import java.time.Instant;

/**
 * Partial update of an appointment (F17). A {@code null} field means "leave it
 * alone"; the service applies only the values that are present.
 */
public record UpdateAppointmentRequest(
        AppointmentType type,

        @Size(max = 180, message = "Title must be at most 180 characters")
        String title,

        @Size(max = 200, message = "Location must be at most 200 characters")
        String location,

        Instant scheduledAt,

        @Size(max = 1000, message = "Notes must be at most 1000 characters")
        String notes) {

    public UpdateAppointmentRequest {
        title = trim(title);
        location = trim(location);
        notes = trim(notes);
    }

    private static String trim(String value) {
        return value == null ? null : value.trim();
    }
}
