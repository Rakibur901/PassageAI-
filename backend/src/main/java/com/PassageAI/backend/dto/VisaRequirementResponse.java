package com.PassageAI.backend.dto;

import com.PassageAI.backend.entity.DocumentType;
import com.PassageAI.backend.entity.VisaRequirement;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.Set;
import java.util.UUID;

public record VisaRequirementResponse(
        UUID id,
        String country,
        String visaType,
        BigDecimal minFundsPerYear,
        String currency,
        Set<DocumentType> requiredDocuments,
        Integer processingTimeDays,
        boolean interviewRequired,
        String notes,
        Instant createdAt,
        Instant updatedAt) {

    public static VisaRequirementResponse from(VisaRequirement visaRequirement) {
        return new VisaRequirementResponse(
                visaRequirement.getId(),
                visaRequirement.getCountry(),
                visaRequirement.getVisaType(),
                visaRequirement.getMinFundsPerYear(),
                visaRequirement.getCurrency(),
                Set.copyOf(visaRequirement.getRequiredDocuments()),
                visaRequirement.getProcessingTimeDays(),
                visaRequirement.isInterviewRequired(),
                visaRequirement.getNotes(),
                visaRequirement.getCreatedAt(),
                visaRequirement.getUpdatedAt());
    }
}
