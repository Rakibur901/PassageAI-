package com.PassageAI.backend.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** One applicant answer during a mock visa interview (F15). */
public record InterviewAnswerRequest(
        @NotBlank(message = "Answer cannot be blank")
        @Size(max = 2000, message = "Answer must be at most 2000 characters")
        String content) {
}
