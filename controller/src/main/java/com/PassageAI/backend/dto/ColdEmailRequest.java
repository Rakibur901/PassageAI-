package com.PassageAI.backend.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Request payload for generating a concise professor/PI cold email. */
public record ColdEmailRequest(
        @NotBlank(message = "Professor name is required")
        @Size(min = 2, max = 120)
        String professorName,

        @NotBlank(message = "University name is required")
        @Size(min = 2, max = 180)
        String universityName,

        @Size(max = 180)
        String programName,

        @NotBlank(message = "Research topic is required")
        @Size(min = 5, max = 400)
        String researchTopic,

        @Size(max = 300)
        String paperOrLab,

        @Size(max = 120)
        String applicantName,

        @NotBlank(message = "Brief background summary is required")
        @Size(min = 15, max = 1500)
        String applicantSummary,

        @Size(max = 60)
        String intendedIntake,

        @Size(max = 80)
        String country
) {
}
