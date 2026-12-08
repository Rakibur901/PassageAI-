package com.PassageAI.backend.entity;

/**
 * Workflow status of a task. {@code OVERDUE} is listed in the class model but
 * is derived from the due date, so the backend never stores it.
 */
public enum TaskStatus {
    TODO,
    IN_PROGRESS,
    DONE,
    OVERDUE
}
