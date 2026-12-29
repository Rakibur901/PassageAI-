package com.PassageAI.backend.entity;

import java.util.List;

/**
 * Where an application stands. The applicant records what happened outside the
 * platform, so the order only moves forward and ends at COMPLETED or REJECTED.
 */
public enum ApplicationStatus {
    DRAFT,
    IN_PROGRESS,
    SUBMITTED,
    OFFER_RECEIVED,
    VISA_APPLIED,
    VISA_APPROVED,
    COMPLETED,
    REJECTED;

    /** The statuses an applicant can record next, most likely first. */
    public List<ApplicationStatus> nextStatuses() {
        return switch (this) {
            case DRAFT, IN_PROGRESS -> List.of(SUBMITTED);
            case SUBMITTED -> List.of(OFFER_RECEIVED, REJECTED);
            case OFFER_RECEIVED -> List.of(VISA_APPLIED);
            case VISA_APPLIED -> List.of(VISA_APPROVED, REJECTED);
            case VISA_APPROVED -> List.of(COMPLETED);
            case COMPLETED, REJECTED -> List.of();
        };
    }

    public boolean canMoveTo(ApplicationStatus next) {
        return nextStatuses().contains(next);
    }
}
