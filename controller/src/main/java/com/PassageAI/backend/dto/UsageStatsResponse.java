package com.PassageAI.backend.dto;

import com.PassageAI.backend.entity.ApplicationStatus;
import com.PassageAI.backend.entity.VerificationStatus;
import java.util.Map;

/**
 * Platform usage counts (F22). Both maps hold every status in its natural order,
 * including the ones with no rows, so a chart never skips a category.
 */
public record UsageStatsResponse(
        long totalUsers,
        long activeUsers,
        int activeWindowDays,
        long totalApplications,
        Map<ApplicationStatus, Long> applicationsByStatus,
        long documentsUploaded,
        Map<VerificationStatus, Long> referenceRecordsByVerification) {
}
