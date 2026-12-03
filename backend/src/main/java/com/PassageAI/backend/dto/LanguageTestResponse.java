package com.PassageAI.backend.dto;

import com.PassageAI.backend.entity.LanguageTest;
import com.PassageAI.backend.entity.LanguageTestType;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

public record LanguageTestResponse(
        UUID id,
        LanguageTestType testType,
        BigDecimal overallScore,
        LocalDate testDate,
        LocalDate expiryDate) {

    public static LanguageTestResponse from(LanguageTest languageTest) {
        return new LanguageTestResponse(
                languageTest.getId(),
                languageTest.getTestType(),
                languageTest.getOverallScore(),
                languageTest.getTestDate(),
                languageTest.getExpiryDate());
    }
}
