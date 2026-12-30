package com.PassageAI.backend.dto;

/** Toggle request for the opt-in weekly deadline email digest. */
public record DigestPreferenceRequest(boolean enabled) {
}
