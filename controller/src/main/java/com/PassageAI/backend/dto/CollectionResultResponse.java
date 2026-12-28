package com.PassageAI.backend.dto;

/**
 * What one collection run found (F23). {@code previouslyRejected} counts records
 * an admin already turned down with exactly the same content.
 */
public record CollectionResultResponse(
        int received,
        int waitingForReview,
        int unchanged,
        int previouslyRejected,
        int invalid) {
}
