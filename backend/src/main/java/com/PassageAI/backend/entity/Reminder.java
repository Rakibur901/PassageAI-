package com.PassageAI.backend.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.time.Instant;

/**
 * One in-app reminder for an applicant (F8). The scheduled job creates a
 * pending reminder per upcoming task; another pass marks due reminders sent.
 * An appointment reminder (F17) has no task and points at the appointment
 * instead.
 */
@Entity
@Table(name = "reminders")
public class Reminder extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "task_id")
    private Task task;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "appointment_id")
    private Appointment appointment;

    @Column(nullable = false, length = 500)
    private String message;

    @Column(name = "remind_at", nullable = false)
    private Instant remindAt;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private ReminderChannel channel;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private ReminderStatus status;

    @Column(name = "sent_at")
    private Instant sentAt;

    protected Reminder() {
        // Required by JPA.
    }

    public Reminder(User user, Task task, String message, Instant remindAt,
                    ReminderChannel channel) {
        this.user = user;
        this.task = task;
        this.message = message;
        this.remindAt = remindAt;
        this.channel = channel;
        this.status = ReminderStatus.PENDING;
    }

    /** Reminder for an appointment (F17); it has no task. */
    public Reminder(User user, Appointment appointment, String message,
                    Instant remindAt, ReminderChannel channel) {
        this.user = user;
        this.appointment = appointment;
        this.message = message;
        this.remindAt = remindAt;
        this.channel = channel;
        this.status = ReminderStatus.PENDING;
    }

    /** Used when an appointment is rescheduled. */
    public void reschedule(String message, Instant remindAt) {
        this.message = message;
        this.remindAt = remindAt;
        this.status = ReminderStatus.PENDING;
        this.sentAt = null;
    }

    public void markSent() {
        this.status = ReminderStatus.SENT;
        this.sentAt = Instant.now();
    }

    public void dismiss() {
        this.status = ReminderStatus.DISMISSED;
    }

    public User getUser() {
        return user;
    }

    public Task getTask() {
        return task;
    }

    public Appointment getAppointment() {
        return appointment;
    }

    public String getMessage() {
        return message;
    }

    public Instant getRemindAt() {
        return remindAt;
    }

    public ReminderChannel getChannel() {
        return channel;
    }

    public ReminderStatus getStatus() {
        return status;
    }

    public Instant getSentAt() {
        return sentAt;
    }
}
