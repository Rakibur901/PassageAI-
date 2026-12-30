package com.PassageAI.backend.dto;

import jakarta.validation.constraints.NotBlank;

public record DeleteAccountRequest(
        @NotBlank(message = "Current password is required to delete your account")
        String currentPassword
) {
}
