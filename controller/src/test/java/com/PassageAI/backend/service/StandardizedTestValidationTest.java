package com.PassageAI.backend.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.PassageAI.backend.dto.StandardizedTestRequest;
import com.PassageAI.backend.entity.StandardizedTestType;
import com.PassageAI.backend.exception.ApiException;
import java.math.BigDecimal;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;

class StandardizedTestValidationTest {

    private static final LocalDate TEST_DATE = LocalDate.of(2026, 6, 15);

    @Test
    void acceptsValidSatGreGmatAndActScores() {
        ApplicantService.validateStandardizedTest(new StandardizedTestRequest(
                StandardizedTestType.SAT,
                BigDecimal.valueOf(1480),
                BigDecimal.valueOf(710),
                BigDecimal.valueOf(770),
                null,
                TEST_DATE,
                null));

        ApplicantService.validateStandardizedTest(new StandardizedTestRequest(
                StandardizedTestType.GRE,
                BigDecimal.valueOf(325),
                BigDecimal.valueOf(158),
                BigDecimal.valueOf(167),
                new BigDecimal("4.5"),
                TEST_DATE,
                null));

        ApplicantService.validateStandardizedTest(new StandardizedTestRequest(
                StandardizedTestType.GMAT,
                BigDecimal.valueOf(695),
                null,
                null,
                null,
                TEST_DATE,
                null));

        ApplicantService.validateStandardizedTest(new StandardizedTestRequest(
                StandardizedTestType.ACT,
                BigDecimal.valueOf(33),
                null,
                null,
                null,
                TEST_DATE,
                null));
    }

    @Test
    void rejectsOutOfRangeScoresAndMismatchedSectionSums() {
        assertThatThrownBy(() -> ApplicantService.validateStandardizedTest(
                new StandardizedTestRequest(
                        StandardizedTestType.SAT,
                        BigDecimal.valueOf(1500),
                        BigDecimal.valueOf(700),
                        BigDecimal.valueOf(750),
                        null,
                        TEST_DATE,
                        null)))
                .isInstanceOf(ApiException.class)
                .hasMessageContaining("SAT Reading & Writing + Math must equal");

        assertThatThrownBy(() -> ApplicantService.validateStandardizedTest(
                new StandardizedTestRequest(
                        StandardizedTestType.GRE,
                        BigDecimal.valueOf(341),
                        null,
                        null,
                        null,
                        TEST_DATE,
                        null)))
                .isInstanceOf(ApiException.class)
                .hasMessageContaining("260 and 340");

        assertThatThrownBy(() -> ApplicantService.validateStandardizedTest(
                new StandardizedTestRequest(
                        StandardizedTestType.GRE,
                        BigDecimal.valueOf(320),
                        BigDecimal.valueOf(155),
                        BigDecimal.valueOf(165),
                        new BigDecimal("4.3"),
                        TEST_DATE,
                        null)))
                .isInstanceOf(ApiException.class)
                .hasMessageContaining("0.5 increments");

        assertThatThrownBy(() -> ApplicantService.validateStandardizedTest(
                new StandardizedTestRequest(
                        StandardizedTestType.ACT,
                        BigDecimal.valueOf(37),
                        null,
                        null,
                        null,
                        TEST_DATE,
                        null)))
                .isInstanceOf(ApiException.class)
                .hasMessageContaining("1 and 36");
    }

    @Test
    void defaultsExpiryToFiveYearsAfterTestDate() {
        assertThat(ApplicantService.resolveStandardizedExpiry(TEST_DATE, null))
                .isEqualTo(TEST_DATE.plusYears(5));
        LocalDate custom = TEST_DATE.plusYears(3);
        assertThat(ApplicantService.resolveStandardizedExpiry(TEST_DATE, custom))
                .isEqualTo(custom);
    }
}
