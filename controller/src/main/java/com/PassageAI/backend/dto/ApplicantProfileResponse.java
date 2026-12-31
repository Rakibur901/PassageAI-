package com.PassageAI.backend.dto;

import com.PassageAI.backend.entity.ApplicantProfile;
import com.PassageAI.backend.entity.DegreeLevel;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public record ApplicantProfileResponse(
        UUID id,
        String email,
        String fullName,
        LocalDate dateOfBirth,
        String nationality,
        String countryOfResidence,
        String phone,
        String targetCountry,
        DegreeLevel targetDegreeLevel,
        String targetField,
        String intendedIntake,
        BigDecimal yearlyBudget,
        String budgetCurrency,
        int completionPercent,
        boolean complete,
        List<EducationResponse> educations,
        List<WorkExperienceResponse> workExperiences,
        List<LanguageTestResponse> languageTests,
        List<StandardizedTestResponse> standardizedTests,
        Instant createdAt,
        Instant updatedAt) {

    /**
     * Must be called inside the service transaction: the child collections are lazy.
     */
    public static ApplicantProfileResponse from(ApplicantProfile profile) {
        return new ApplicantProfileResponse(
                profile.getId(),
                profile.getUser().getEmail(),
                profile.getFullName(),
                profile.getDateOfBirth(),
                profile.getNationality(),
                profile.getCountryOfResidence(),
                profile.getPhone(),
                profile.getTargetCountry(),
                profile.getTargetDegreeLevel(),
                profile.getTargetField(),
                profile.getIntendedIntake(),
                profile.getYearlyBudget(),
                profile.getBudgetCurrency(),
                profile.getCompletionPercent(),
                profile.isComplete(),
                profile.getEducations().stream().map(EducationResponse::from).toList(),
                profile.getWorkExperiences().stream().map(WorkExperienceResponse::from).toList(),
                profile.getLanguageTests().stream().map(LanguageTestResponse::from).toList(),
                profile.getStandardizedTests().stream().map(StandardizedTestResponse::from).toList(),
                profile.getCreatedAt(),
                profile.getUpdatedAt());
    }
}
