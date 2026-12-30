package com.PassageAI.backend.dto;

import java.time.Instant;
import java.util.List;

/** Portable personal data archive returned by GET /api/users/me/export. */
public record UserDataExportResponse(
        Instant exportedAt,
        UserResponse account,
        ApplicantProfileResponse profile,
        List<DocumentResponse> documents,
        List<ApplicationSummaryResponse> applications
) {
}
