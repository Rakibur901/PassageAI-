package com.PassageAI.backend.dto;

import com.PassageAI.backend.entity.Appointment;
import com.PassageAI.backend.entity.AppointmentStatus;
import com.PassageAI.backend.entity.AppointmentType;
import com.PassageAI.backend.entity.Application;
import java.time.Instant;
import java.util.UUID;

/**
 * One of the caller's appointments (F17). {@code reminderAt} is the time of the
 * in-app reminder the backend keeps for it, so the UI can tell the applicant
 * when they will be reminded without a second request.
 */
public record AppointmentResponse(
        UUID id,
        UUID applicationId,
        String universityName,
        String programName,
        AppointmentType type,
        String title,
        String location,
        Instant scheduledAt,
        AppointmentStatus status,
        String notes,
        Instant reminderAt,
        Instant createdAt,
        Instant updatedAt) {

    public static AppointmentResponse from(Appointment appointment, Instant reminderAt) {
        Application application = appointment.getApplication();
        return new AppointmentResponse(
                appointment.getId(),
                application.getId(),
                application.getUniversity().getName(),
                application.getProgram().getName(),
                appointment.getType(),
                appointment.getTitle(),
                appointment.getLocation(),
                appointment.getScheduledAt(),
                appointment.getStatus(),
                appointment.getNotes(),
                reminderAt,
                appointment.getCreatedAt(),
                appointment.getUpdatedAt());
    }
}
