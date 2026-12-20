package com.PassageAI.backend.dto;

import java.util.List;
import java.util.Map;

/**
 * Applicant readiness summary (F2), calculated on demand by the backend.
 * {@code score} is 0-100 and is the sum of the four blocks in
 * {@code breakdown}: profile, documents, language and funds. Each
 * {@code missingItems} entry is an action the applicant can take to improve it.
 */
public record ReadinessReport(
        int score,
        List<String> missingItems,
        Map<String, Integer> breakdown) {
}
