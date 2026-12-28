package com.PassageAI.backend.dto;

/** One field a collected update would change. {@code current} is null when empty. */
public record FieldChange(String field, String current, String proposed) {
}
