package com.PassageAI.backend.dto;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import org.junit.jupiter.api.Test;

class SaveFinancialPlanRequestTest {

    @Test
    void trimsAndUppercasesCurrencyAndFillsOmittedCostsWithZero() {
        SaveFinancialPlanRequest request = new SaveFinancialPlanRequest(
                "  gbp ", 2, new BigDecimal("24000.00"),
                null, null, null, null, null, null, null, null);

        assertThat(request.currency()).isEqualTo("GBP");
        assertThat(request.tuitionPerYear()).isEqualByComparingTo("24000.00");
        assertThat(request.accommodation()).isEqualByComparingTo("0");
        assertThat(request.transportation()).isEqualByComparingTo("0");
        assertThat(request.livingCost()).isEqualByComparingTo("0");
        assertThat(request.insurance()).isEqualByComparingTo("0");
        assertThat(request.visaFees()).isEqualByComparingTo("0");
        assertThat(request.otherCosts()).isEqualByComparingTo("0");
        assertThat(request.availableFunds()).isEqualByComparingTo("0");
        assertThat(request.scholarshipAmount()).isEqualByComparingTo("0");
    }

    @Test
    void keepsNegativeValuesSoBeanValidationCanReportThem() {
        SaveFinancialPlanRequest request = new SaveFinancialPlanRequest(
                "USD", 1, new BigDecimal("1000.00"),
                new BigDecimal("-1.00"), null, null, null, null, null, null, null);

        assertThat(request.accommodation()).isEqualByComparingTo("-1.00");
    }
}
