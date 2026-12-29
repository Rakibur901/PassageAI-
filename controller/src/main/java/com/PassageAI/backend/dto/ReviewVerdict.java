package com.PassageAI.backend.dto;

/** Overall answer of the F16 readiness review. Never persisted. */
public enum ReviewVerdict {
    /** Nothing left to fix. */
    READY,
    /** Can be submitted, but at least one item deserves a look first. */
    READY_WITH_WARNINGS,
    /** At least one blocker must be fixed before submission. */
    NOT_READY
}
