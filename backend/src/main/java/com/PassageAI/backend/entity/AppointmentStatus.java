package com.PassageAI.backend.entity;

/**
 * Lifecycle of an appointment (F17). {@code COMPLETED} and {@code CANCELLED} are
 * terminal: the service refuses to move an appointment out of them.
 */
public enum AppointmentStatus {
    SCHEDULED,
    COMPLETED,
    CANCELLED
}
