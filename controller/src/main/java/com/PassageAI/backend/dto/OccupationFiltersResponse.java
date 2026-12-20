package com.PassageAI.backend.dto;

import java.util.List;

/** Options for the career search filters, read from the reference catalog. */
public record OccupationFiltersResponse(
        List<String> skills,
        List<String> countries) {
}
