package com.PassageAI.backend.dto;

import java.util.List;

/** Structured rubric feedback returned by POST /ai/documents/review. */
public record AiDocumentReviewResponse(
        int overallScore,
        int clarityScore,
        int structureScore,
        int fitScore,
        int wordCount,
        String summary,
        List<String> strengths,
        List<String> improvements
) {
}
