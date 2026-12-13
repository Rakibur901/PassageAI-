package com.PassageAI.backend.dto;

import java.util.List;
import java.util.UUID;

/**
 * The F10 checklist for one application: the destination visa requirement, one
 * row per required document type, the caller's documents, and a backend
 * calculated status and summary so the page never derives rules itself.
 */
public record DocumentCheckResponse(
        UUID applicationId,
        String universityName,
        String programName,
        String country,
        String visaType,
        DocumentCheckStatus status,
        String summary,
        int requiredCount,
        int satisfiedCount,
        int missingCount,
        int invalidDocumentCount,
        int unvalidatedDocumentCount,
        List<RequiredDocumentStatus> requirements,
        List<DocumentResponse> documents) {
}
