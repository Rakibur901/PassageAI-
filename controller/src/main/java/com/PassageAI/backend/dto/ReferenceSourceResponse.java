package com.PassageAI.backend.dto;

import com.PassageAI.backend.entity.ReferenceDataType;
import com.PassageAI.backend.entity.ReferenceSource;
import com.PassageAI.backend.entity.SourceStatus;
import java.time.Instant;
import java.util.UUID;

/** A collection source with the number of its updates waiting for review (F23). */
public record ReferenceSourceResponse(
        UUID id,
        String name,
        String url,
        ReferenceDataType dataType,
        int refreshIntervalDays,
        SourceStatus status,
        Instant lastRetrievedAt,
        String lastError,
        long pendingUpdateCount) {

    public static ReferenceSourceResponse from(ReferenceSource source, long pendingUpdateCount) {
        return new ReferenceSourceResponse(
                source.getId(),
                source.getName(),
                source.getUrl(),
                source.getDataType(),
                source.getRefreshIntervalDays(),
                source.getStatus(),
                source.getLastRetrievedAt(),
                source.getLastError(),
                pendingUpdateCount);
    }
}
