package com.PassageAI.backend.dto;

import com.PassageAI.backend.entity.Reminder;
import com.PassageAI.backend.entity.ReminderChannel;
import com.PassageAI.backend.entity.ReminderStatus;
import com.PassageAI.backend.entity.Task;
import java.time.Instant;
import java.util.UUID;

/** One of the caller's in-app reminders (F8, appointments in F17). */
public record ReminderResponse(
        UUID id,
        UUID taskId,
        UUID appointmentId,
        String taskTitle,
        String message,
        Instant remindAt,
        ReminderChannel channel,
        ReminderStatus status,
        Instant sentAt,
        Instant createdAt) {

    public static ReminderResponse from(Reminder reminder) {
        Task task = reminder.getTask();
        return new ReminderResponse(
                reminder.getId(),
                task == null ? null : task.getId(),
                reminder.getAppointment() == null ? null : reminder.getAppointment().getId(),
                task == null ? null : task.getTitle(),
                reminder.getMessage(),
                reminder.getRemindAt(),
                reminder.getChannel(),
                reminder.getStatus(),
                reminder.getSentAt(),
                reminder.getCreatedAt());
    }
}
