package com.PassageAI.backend.dto;

import com.PassageAI.backend.entity.DegreeLevel;
import com.PassageAI.backend.entity.Program;
import com.PassageAI.backend.entity.University;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

public record ProgramResponse(
        UUID id,
        UUID universityId,
        String universityName,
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
        Instant createdAt,
        Instant updatedAt) {

    /**
     * Must be called inside the service transaction: {@code university} is lazy.
     */
    public static ProgramResponse from(Program program) {
        University university = program.getUniversity();
        return new ProgramResponse(
                program.getId(),
                university.getId(),
                university.getName(),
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
                program.getCreatedAt(),
                program.getUpdatedAt());
    }
}
