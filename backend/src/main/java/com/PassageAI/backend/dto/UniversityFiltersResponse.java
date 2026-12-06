package com.PassageAI.backend.dto;

import java.util.List;

/** Real filter choices for the university search, read from the catalog. */
public record UniversityFiltersResponse(
        List<String> countries,
        List<String> cities,
        List<String> programFields) {
}
