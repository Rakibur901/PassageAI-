package com.PassageAI.backend.entity;

public enum SourceStatus {
    ACTIVE,
    /** Skipped by the scheduled job; an admin can still collect it by hand. */
    PAUSED,
    /** The last collection failed. The job keeps trying. */
    FAILED
}
