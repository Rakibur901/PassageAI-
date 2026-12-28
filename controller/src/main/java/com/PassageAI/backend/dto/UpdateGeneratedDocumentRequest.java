package com.PassageAI.backend.dto;

import com.PassageAI.backend.entity.GenerationStatus;
import jakarta.validation.constraints.Size;

/**
 * Partial update of a generated document. At least one field is required; the
 * service rejects an empty patch or blank content.
 */
public record UpdateGeneratedDocumentRequest(
        @Size(max = 20000, message = "Content must be at most 20000 characters")
        String content,

        GenerationStatus status) {

    public UpdateGeneratedDocumentRequest {
        if (content != null) {
            content = content.trim();
        }
    }
}
