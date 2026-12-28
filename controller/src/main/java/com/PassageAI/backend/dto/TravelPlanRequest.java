package com.PassageAI.backend.dto;

import jakarta.validation.constraints.NotNull;
import java.time.LocalDate;

/** The travel date a departure or arrival checklist is counted from (F19, F20). */
public record TravelPlanRequest(
        @NotNull(message = "Date is required")
        LocalDate date) {
}
