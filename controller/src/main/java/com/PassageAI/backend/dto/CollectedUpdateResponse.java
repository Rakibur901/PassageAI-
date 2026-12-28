package com.PassageAI.backend.dto;

import com.PassageAI.backend.entity.ReferenceDataType;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * A collected record waiting for review (F23). {@code changes} compares it with
 * the live record as it is now, not as it was when the record was collected.
 */
public record CollectedUpdateResponse(
        UUID id,
        String sourceName,
        ReferenceDataType dataType,
        String label,
        boolean newRecord,
        List<FieldChange> changes,
        Instant collectedAt) {
}
