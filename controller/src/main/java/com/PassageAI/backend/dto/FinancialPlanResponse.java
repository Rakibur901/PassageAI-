package com.PassageAI.backend.dto;

import com.PassageAI.backend.entity.Application;
import com.PassageAI.backend.entity.FinancialPlan;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/**
 * An application's relocation cost plan (F12). {@code saved} is false for the
 * non-persisted draft returned when no plan has been stored yet; {@code id},
 * timestamps and the calculated totals are always filled by the backend.
 */
public record FinancialPlanResponse(
        UUID id,
        UUID applicationId,
        String universityName,
        String programName,
        String currency,
        int durationYears,
        BigDecimal tuitionPerYear,
        BigDecimal accommodation,
        BigDecimal transportation,
        BigDecimal livingCost,
        BigDecimal insurance,
        BigDecimal visaFees,
        BigDecimal otherCosts,
        BigDecimal availableFunds,
        BigDecimal scholarshipAmount,
        BigDecimal totalEstimatedCost,
        BigDecimal fundingGap,
        boolean saved,
        Instant createdAt,
        Instant updatedAt) {

    public static FinancialPlanResponse from(FinancialPlan plan) {
        Application application = plan.getApplication();
        return new FinancialPlanResponse(
                plan.getId(),
                application.getId(),
                application.getUniversity().getName(),
                application.getProgram().getName(),
                plan.getCurrency(),
                plan.getDurationYears(),
                plan.getTuitionPerYear(),
                plan.getAccommodation(),
                plan.getTransportation(),
                plan.getLivingCost(),
                plan.getInsurance(),
                plan.getVisaFees(),
                plan.getOtherCosts(),
                plan.getAvailableFunds(),
                plan.getScholarshipAmount(),
                plan.calculateTotal(),
                plan.calculateFundingGap(),
                plan.getId() != null,
                plan.getCreatedAt(),
                plan.getUpdatedAt());
    }
}
