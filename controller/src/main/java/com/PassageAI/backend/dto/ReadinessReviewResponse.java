package com.PassageAI.backend.dto;

import java.util.List;
import java.util.UUID;

/**
 * Final check before submitting one application (F16). It combines the F2, F10,
 * F13, F14 and F18 results and is recalculated on every request, so it cannot
 * go stale. The page only renders it.
 */
public record ReadinessReviewResponse(
        UUID applicationId,
        String universityName,
        String programName,
        ReviewVerdict verdict,
        String summary,
        int readinessScore,
        int blockerCount,
        int warningCount,
        List<ReviewItem> items) {
}
