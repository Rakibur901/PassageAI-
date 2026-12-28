package com.PassageAI.backend.dto;

/** One row of the F16 checklist, with a sentence explaining the outcome. */
public record ReviewItem(
        ReviewArea area,
        ReviewOutcome outcome,
        String detail) {
}
