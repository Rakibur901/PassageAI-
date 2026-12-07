package com.PassageAI.backend.dto;

import java.util.List;

/** The country and provider choices that actually exist in the catalog. */
public record ScholarshipFiltersResponse(
        List<String> countries,
        List<String> providers) {
}
