package com.PassageAI.backend.entity;

/** Result of checking an uploaded document (F10 fills it in). */
public enum ValidationStatus {
    NOT_VALIDATED,
    VALID,
    INVALID,
    NEEDS_REVIEW
}
