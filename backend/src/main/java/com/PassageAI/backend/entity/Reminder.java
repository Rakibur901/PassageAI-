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
 * The optional appointment link arrives with F17.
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
