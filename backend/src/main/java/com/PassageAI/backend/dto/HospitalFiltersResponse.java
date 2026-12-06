package com.PassageAI.backend.dto;

import java.util.List;

/** Real filter choices for the hospital search, read from the catalog. */
public record HospitalFiltersResponse(
        List<String> countries,
        List<String> cities,
        List<String> departments) {
}
