package com.PassageAI.backend.dto;

import com.PassageAI.backend.entity.ReferenceDataType;
import com.PassageAI.backend.entity.ReferenceSource;
import com.PassageAI.backend.entity.VerificationRecord;
import com.PassageAI.backend.entity.VerificationStatus;
import java.time.Instant;
import java.util.UUID;

/**
 * One reference record and its latest check (F24). The source fields are null for
 * data an admin typed in, and {@code verifiedBy} is null when nobody checked the
 * record or the scheduled job marked it outdated.
 */
public record VerificationResponse(
        ReferenceDataType targetType,
        UUID targetId,
        String label,
        VerificationStatus status,
        String verifiedBy,
        Instant verifiedAt,
        String notes,
        String sourceName,
        String sourceUrl,
        Instant sourceLastRetrievedAt) {

    /** {@code record} is null when the reference record was never checked. */
    public static VerificationResponse from(ReferenceDataType type, ReferenceLabel target,
                                            VerificationRecord record) {
        if (record == null) {
            return new VerificationResponse(type, target.id(), target.label(),
                    VerificationStatus.PENDING, null, null, null, null, null, null);
        }
        ReferenceSource source = record.getSource();
        return new VerificationResponse(
                type,
                target.id(),
                target.label(),
                record.getStatus(),
                record.getVerifiedBy() == null ? null : record.getVerifiedBy().getEmail(),
                record.getVerifiedAt(),
                record.getNotes(),
                source == null ? null : source.getName(),
                source == null ? null : source.getUrl(),
                source == null ? null : source.getLastRetrievedAt());
    }
}
