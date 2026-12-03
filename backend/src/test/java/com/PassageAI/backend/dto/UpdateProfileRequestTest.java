package com.PassageAI.backend.dto;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import org.junit.jupiter.api.Test;

class UpdateProfileRequestTest {

    @Test
    void trimsTextAndUppercasesCurrency() {
        UpdateProfileRequest request = new UpdateProfileRequest(
                "  Ayesha Rahman  ",
                null,
                "  Bangladeshi ",
                "   ",
                "",
                null,
                null,
                "  Computer Science  ",
                null,
                new BigDecimal("18000.00"),
                "eur");

        assertThat(request.fullName()).isEqualTo("Ayesha Rahman");
        assertThat(request.nationality()).isEqualTo("Bangladeshi");
        assertThat(request.countryOfResidence()).isNull();
        assertThat(request.phone()).isNull();
        assertThat(request.targetField()).isEqualTo("Computer Science");
        assertThat(request.budgetCurrency()).isEqualTo("EUR");
    }

    @Test
    void blankFullNameBecomesNullSoValidationCanReportIt() {
        UpdateProfileRequest request = new UpdateProfileRequest(
                "   ", null, null, null, null, null, null, null, null, null, null);

        assertThat(request.fullName()).isNull();
    }
}
