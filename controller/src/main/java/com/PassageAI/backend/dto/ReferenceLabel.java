package com.PassageAI.backend.dto;

import java.util.UUID;

/** Id and readable name of any reference record, for example "Name, Country". */
public record ReferenceLabel(UUID id, String label) {
}
