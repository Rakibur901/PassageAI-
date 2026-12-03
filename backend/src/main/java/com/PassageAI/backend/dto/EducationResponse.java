package com.PassageAI.backend.dto;

import com.PassageAI.backend.entity.Education;
import com.PassageAI.backend.entity.DegreeLevel;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

public record EducationResponse(
        UUID id,
        String institution,
        DegreeLevel degreeLevel,
        String fieldOfStudy,
        String country,
        LocalDate startDate,
        LocalDate endDate,
        BigDecimal gpa,
        BigDecimal gradingScale) {

    public static EducationResponse from(Education education) {
        return new EducationResponse(
                education.getId(),
                education.getInstitution(),
                education.getDegreeLevel(),
                education.getFieldOfStudy(),
                education.getCountry(),
                education.getStartDate(),
                education.getEndDate(),
                education.getGpa(),
                education.getGradingScale());
    }
}
