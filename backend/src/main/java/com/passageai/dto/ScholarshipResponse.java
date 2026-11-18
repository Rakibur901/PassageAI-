package com.passageai.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

/** Read-only DTO returned to the client for a single scholarship. */
public record ScholarshipResponse(
        UUID       id,
        UUID       countryId,
        String     countryCode,
        String     countryName,
        String     name,
        String     provider,
        String     academicLevel,
        String     fieldOfStudy,
        String     fundingType,
        BigDecimal amount,
        String     currencyCode,
        LocalDate  deadline,
        String     eligibilityText,
        String     officialUrl,
        boolean    allNationalitiesEligible,
        boolean    saved,          // true when the requesting user has saved this scholarship
        Instant    createdAt,
        Instant    updatedAt
) {}
