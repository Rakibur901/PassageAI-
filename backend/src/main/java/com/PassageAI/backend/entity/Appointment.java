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
 * One real-world appointment for an application (F17): an embassy interview, a
 * biometrics slot, a language test, a medical or a university interview.
 *
 * <p>An appointment is created {@code SCHEDULED}. It can be rescheduled while it
 * is still scheduled; {@code COMPLETED} and {@code CANCELLED} are terminal so a
 * cancelled booking cannot accidentally come back to life. Each appointment owns
 * one in-app reminder, managed by the service, never by this entity.
 */
@Entity
@Table(name = "appointments")
public class Appointment extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "application_id", nullable = false)
    private Application application;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 40)
    private AppointmentType type;

    @Column(nullable = false, length = 180)
    private String title;

    @Column(length = 200)
    private String location;

    @Column(name = "scheduled_at", nullable = false)
    private Instant scheduledAt;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private AppointmentStatus status;

    @Column(columnDefinition = "TEXT")
    private String notes;

    protected Appointment() {
        // Required by JPA.
    }

    public Appointment(Application application, AppointmentType type, String title,
                       String location, Instant scheduledAt, String notes) {
        this.application = application;
        this.type = type;
        this.title = title;
        this.location = location;
        this.scheduledAt = scheduledAt;
        this.notes = notes;
        this.status = AppointmentStatus.SCHEDULED;
    }

    /**
     * Applies the fields supplied by a partial update. {@code null} means
     * "leave it alone"; a blank location or note clears it.
     */
    public void updateDetails(AppointmentType type, String title, String location,
                              String notes) {
        if (type != null) {
            this.type = type;
        }
        if (title != null && !title.isBlank()) {
            this.title = title;
        }
        if (location != null) {
            this.location = blankToNull(location);
        }
        if (notes != null) {
            this.notes = blankToNull(notes);
        }
    }

    /**
     * Moves the appointment to a new time while it is still scheduled.
     *
     * @return {@code true} when the time actually changed, so the caller knows
     *         whether the related reminder needs refreshing
     */
    public boolean reschedule(Instant newTime) {
        if (!isScheduled() || scheduledAt.equals(newTime)) {
            return false;
        }
        this.scheduledAt = newTime;
        return true;
    }

    public void complete() {
        this.status = AppointmentStatus.COMPLETED;
    }

    public void cancel() {
        this.status = AppointmentStatus.CANCELLED;
    }

    public boolean isScheduled() {
        return status == AppointmentStatus.SCHEDULED;
    }

    public boolean isTerminal() {
        return status != AppointmentStatus.SCHEDULED;
    }

    private static String blankToNull(String value) {
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    public Application getApplication() {
        return application;
    }

    public AppointmentType getType() {
        return type;
    }

    public String getTitle() {
        return title;
    }

    public String getLocation() {
        return location;
    }

    public Instant getScheduledAt() {
        return scheduledAt;
    }

    public AppointmentStatus getStatus() {
        return status;
    }

    public String getNotes() {
        return notes;
    }
}
