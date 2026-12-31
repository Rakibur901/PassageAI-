package com.PassageAI.backend.dto;

import com.PassageAI.backend.entity.StandardizedTest;
import com.PassageAI.backend.entity.StandardizedTestType;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

public record StandardizedTestResponse(
        UUID id,
        StandardizedTestType testType,
        BigDecimal totalScore,
        BigDecimal verbalScore,
        BigDecimal quantScore,
        BigDecimal writingScore,
        LocalDate testDate,
        LocalDate expiryDate) {

    public static StandardizedTestResponse from(StandardizedTest test) {
        return new StandardizedTestResponse(
                test.getId(),
                test.getTestType(),
                test.getTotalScore(),
                test.getVerbalScore(),
                test.getQuantScore(),
                test.getWritingScore(),
                test.getTestDate(),
                test.getExpiryDate());
    }
}
