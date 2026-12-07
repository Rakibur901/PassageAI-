package com.PassageAI.backend.dto;

import com.PassageAI.backend.entity.DegreeLevel;
import com.PassageAI.backend.entity.Program;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/**
 * One programme inside a university detail or comparison, with the applicant's
 * eligibility already evaluated.
 *
 * <p>{@code eligible} is {@code null} when the applicant's profile does not hold
 * enough information to decide; {@code eligibilityGaps} then lists what to add.
 * It is {@code false} only when a known value fails a requirement.
 */
public record UniversityProgramResponse(
        UUID id,
        String name,
        DegreeLevel degreeLevel,
        String field,
        int durationMonths,
        BigDecimal tuitionPerYear,
        String currency,
        BigDecimal minGpa,
        BigDecimal minLanguageScore,
        String intake,
        LocalDate applicationDeadline,
        Boolean eligible,
        List<String> eligibilityGaps) {

    public static UniversityProgramResponse from(Program program, Boolean eligible,
                                                 List<String> eligibilityGaps) {
        return new UniversityProgramResponse(
                program.getId(),
                program.getName(),
                program.getDegreeLevel(),
                program.getField(),
                program.getDurationMonths(),
                program.getTuitionPerYear(),
                program.getCurrency(),
                program.getMinGpa(),
                program.getMinLanguageScore(),
                program.getIntake(),
                program.getApplicationDeadline(),
                eligible,
                List.copyOf(eligibilityGaps));
    }
}
