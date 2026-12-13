package com.PassageAI.backend.dto;

/**
 * Overall answer of the F10 document check. Never persisted: it is derived from
 * the applicant's documents and the destination's visa requirement on each
 * request, so it cannot go stale.
 */
public enum DocumentCheckStatus {
    /** Every required document is present, valid and unexpired. */
    COMPLETE,
    /** Everything required is ready, but at least one uploaded document is invalid or expired. */
    NEEDS_ATTENTION,
    /** At least one required document type has no valid copy. */
    MISSING_DOCUMENTS,
    /** No visa requirement is on file for the destination country. */
    NO_REQUIREMENTS
}
