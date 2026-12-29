package com.PassageAI.backend.dto;

import jakarta.validation.constraints.NotNull;

/** An admin's decision about a collected update (F23). */
public record ReviewUpdateRequest(
        @NotNull(message = "Approved is required")
        Boolean approved) {
}
