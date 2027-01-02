package com.PassageAI.backend.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record RagQueryRequest(
        @NotBlank(message = "Question is required")
        @Size(min = 5, max = 600, message = "Question must be between 5 and 600 characters")
        String question,
        @Size(max = 80)
        String country,
        @Min(1) @Max(5)
        Integer topK) {
    public RagQueryRequest {
        if (topK == null) {
            topK = 3;
        }
    }
}
