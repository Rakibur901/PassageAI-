package com.PassageAI.backend.dto;

import com.PassageAI.backend.entity.Reminder;
import com.PassageAI.backend.entity.ReminderChannel;
import com.PassageAI.backend.entity.ReminderStatus;
import com.PassageAI.backend.entity.Task;
import java.time.Instant;
import java.util.UUID;

/** One of the caller's in-app reminders (F8). */
public record ReminderResponse(
        UUID id,
        UUID taskId,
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
                task == null ? null : task.getTitle(),
                reminder.getMessage(),
                reminder.getRemindAt(),
                reminder.getChannel(),
                reminder.getStatus(),
                reminder.getSentAt(),
                reminder.getCreatedAt());
    }
}
