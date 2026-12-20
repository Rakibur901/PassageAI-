package com.PassageAI.backend.entity;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Set;
import org.junit.jupiter.api.Test;

/** F12: relocation totals are derived from editable cost lines. */
class FinancialPlanTest {

    @Test
    void aDraftPrefillsTuitionCurrencyAndWholeYearsFromTheProgram() {
        Application application = application(18, new BigDecimal("24000.00"), "GBP");

        FinancialPlan plan = new FinancialPlan(application);

        assertThat(plan.getId()).isNull();
        assertThat(plan.getCurrency()).isEqualTo("GBP");
        assertThat(plan.getDurationYears()).isEqualTo(2);
        assertThat(plan.getTuitionPerYear()).isEqualTo(new BigDecimal("24000.00"));
        assertThat(plan.getAccommodation()).isEqualByComparingTo("0");
        assertThat(plan.calculateTotal()).isEqualTo(new BigDecimal("48000.00"));
        assertThat(plan.calculateFundingGap()).isEqualTo(new BigDecimal("48000.00"));
    }

    @Test
    void totalMultipliesTuitionByDurationAndAddsEveryOtherCostLine() {
        FinancialPlan plan = new FinancialPlan(application(12, new BigDecimal("1.00"), "USD"));

        plan.update("USD", 3, new BigDecimal("20000.00"),
                new BigDecimal("12000.00"), new BigDecimal("2000.00"),
                new BigDecimal("8000.00"), new BigDecimal("600.00"),
                new BigDecimal("500.00"), new BigDecimal("900.00"),
                new BigDecimal("20000.00"), new BigDecimal("10000.00"));

        assertThat(plan.calculateTotal()).isEqualTo(new BigDecimal("84000.00"));
        assertThat(plan.calculateFundingGap()).isEqualTo(new BigDecimal("54000.00"));
    }

    @Test
    void fundingGapNeverGoesBelowZero() {
        FinancialPlan plan = new FinancialPlan(application(12, new BigDecimal("10000.00"), "USD"));

        plan.update("USD", 1, new BigDecimal("10000.00"), null, null, null, null, null, null,
                new BigDecimal("15000.00"), null);

        assertThat(plan.calculateTotal()).isEqualTo(new BigDecimal("10000.00"));
        assertThat(plan.calculateFundingGap()).isEqualTo(new BigDecimal("0.00"));
    }

    @Test
    void zeroingAnOmittedLineClearsItOnUpdate() {
        FinancialPlan plan = new FinancialPlan(application(12, new BigDecimal("10000.00"), "USD"));
        plan.update("USD", 1, new BigDecimal("10000.00"),
                new BigDecimal("1000.00"), new BigDecimal("500.00"),
                new BigDecimal("2000.00"), new BigDecimal("300.00"),
                new BigDecimal("200.00"), new BigDecimal("100.00"),
                null, null);

        plan.update("GBP", 1, new BigDecimal("10000.00"), null, null, null, null, null, null,
                null, null);

        assertThat(plan.getCurrency()).isEqualTo("GBP");
        assertThat(plan.getAccommodation()).isEqualByComparingTo("0");
        assertThat(plan.getTransportation()).isEqualByComparingTo("0");
        assertThat(plan.getLivingCost()).isEqualByComparingTo("0");
        assertThat(plan.getVisaFees()).isEqualByComparingTo("0");
        assertThat(plan.calculateTotal()).isEqualTo(new BigDecimal("10000.00"));
    }

    @Test
    void proofOfFundsComparesAvailableFundsAndScholarshipsWithTheVisaMinimum() {
        FinancialPlan plan = new FinancialPlan(application(12, new BigDecimal("10000.00"), "GBP"));
        plan.update("GBP", 2, new BigDecimal("10000.00"), null, null, null, null, null, null,
                new BigDecimal("9000.00"), new BigDecimal("5000.00"));
        VisaRequirement requirement = new VisaRequirement("United Kingdom", "Student visa",
                new BigDecimal("7000.00"), "GBP", Set.of(), 15, false, null);

        assertThat(plan.meetsProofOfFunds(requirement)).isTrue();

        plan.update("GBP", 2, new BigDecimal("10000.00"), null, null, null, null, null, null,
                new BigDecimal("8000.00"), new BigDecimal("5000.00"));

        assertThat(plan.meetsProofOfFunds(requirement)).isFalse();
    }

    @Test
    void proofOfFundsRefusesToCompareDifferentCurrenciesOrAMissingMinimum() {
        FinancialPlan plan = new FinancialPlan(application(12, new BigDecimal("10000.00"), "GBP"));
        plan.update("GBP", 1, new BigDecimal("10000.00"), null, null, null, null, null, null,
                new BigDecimal("50000.00"), null);
        VisaRequirement usdRequirement = new VisaRequirement("United States", "F-1",
                new BigDecimal("10000.00"), "USD", Set.of(), null, true, null);
        VisaRequirement noMinimum = new VisaRequirement("Canada", "Study permit",
                null, "GBP", Set.of(), null, false, null);

        assertThat(plan.meetsProofOfFunds(usdRequirement)).isFalse();
        assertThat(plan.meetsProofOfFunds(noMinimum)).isFalse();
        assertThat(plan.meetsProofOfFunds(null)).isFalse();
    }

    private static Application application(int durationMonths, BigDecimal tuition, String currency) {
        User user = new User("applicant@example.com", "hash", Role.APPLICANT);
        ApplicantProfile profile = new ApplicantProfile(user, "Test Applicant");
        University university = new University("University of Manchester", "United Kingdom",
                "Manchester", null, 34, null, true);
        Program program = new Program(university, "MSc Computer Science", DegreeLevel.MASTER,
                "Computer Science", durationMonths, tuition, currency, null, null,
                "September 2027", LocalDate.of(2027, 6, 30));
        return new Application(profile, university, program, "Fall 2027");
    }
}
