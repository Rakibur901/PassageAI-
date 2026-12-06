package com.PassageAI.backend.dto;

import java.util.Locale;

/**
 * Shared normalization for admin request records. Validation runs after the
 * compact constructor, so trimmed values are what gets validated.
 */
final class TextNormalizer {

    private TextNormalizer() {
    }

    static String trimToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    static String upperToNull(String value) {
        String trimmed = trimToNull(value);
        return trimmed == null ? null : trimmed.toUpperCase(Locale.ROOT);
    }
}
