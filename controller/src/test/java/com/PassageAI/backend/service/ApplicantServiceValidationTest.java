package com.PassageAI.backend.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.PassageAI.backend.dto.ApplicantProfileResponse;
import com.PassageAI.backend.dto.EducationRequest;
import com.PassageAI.backend.dto.LanguageTestRequest;
import com.PassageAI.backend.dto.UpdateProfileRequest;
import com.PassageAI.backend.dto.WorkExperienceRequest;
import com.PassageAI.backend.entity.ApplicantProfile;
import com.PassageAI.backend.entity.DegreeLevel;
import com.PassageAI.backend.entity.LanguageTestType;
import com.PassageAI.backend.entity.Role;
import com.PassageAI.backend.entity.User;
import com.PassageAI.backend.exception.ApiException;
import com.PassageAI.backend.exception.ResourceNotFoundException;
import com.PassageAI.backend.repository.ApplicantProfileRepository;
import com.PassageAI.backend.repository.UserRepository;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;

@ExtendWith(MockitoExtension.class)
class ApplicantServiceValidationTest {

    private static final UUID USER_ID = UUID.randomUUID();

    @Mock
    private ApplicantProfileRepository profileRepository;

    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private ApplicantService applicantService;

    @Test
    void rejectsEducationThatEndsBeforeItStarts() {
        EducationRequest request = educationRequest(
                LocalDate.of(2023, 1, 1), LocalDate.of(2022, 12, 31), null, null);

        ApiException exception = assertThrows(ApiException.class,
                () -> applicantService.addEducation(USER_ID, request));

        assertThat(exception.getStatus()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(exception.getMessage()).contains("end date");
        verifyNoInteractions(profileRepository);
    }

    @Test
    void rejectsGpaWithoutGradingScale() {
        EducationRequest request = educationRequest(
                LocalDate.of(2020, 1, 1), null, new BigDecimal("3.50"), null);

        ApiException exception = assertThrows(ApiException.class,
                () -> applicantService.addEducation(USER_ID, request));

        assertThat(exception.getStatus()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(exception.getMessage()).contains("provided together");
        verifyNoInteractions(profileRepository);
    }

    @Test
    void rejectsGpaAboveGradingScale() {
        EducationRequest request = educationRequest(
                LocalDate.of(2020, 1, 1), null, new BigDecimal("4.50"), new BigDecimal("4.00"));

        ApiException exception = assertThrows(ApiException.class,
                () -> applicantService.addEducation(USER_ID, request));

        assertThat(exception.getStatus()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(exception.getMessage()).contains("GPA cannot exceed");
        verifyNoInteractions(profileRepository);
    }

    @Test
    void rejectsEndedJobWithoutEndDate() {
        WorkExperienceRequest request = new WorkExperienceRequest(
                "Acme Ltd", "Engineer", LocalDate.of(2024, 1, 1), null, false, null);

        ApiException exception = assertThrows(ApiException.class,
                () -> applicantService.addWorkExperience(USER_ID, request));

        assertThat(exception.getStatus()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(exception.getMessage()).contains("End date is required");
        verifyNoInteractions(profileRepository);
    }

    @Test
    void rejectsWorkExperienceEndingBeforeItStarts() {
        WorkExperienceRequest request = new WorkExperienceRequest(
                "Acme Ltd", "Engineer", LocalDate.of(2024, 1, 1),
                LocalDate.of(2023, 12, 31), false, null);

        ApiException exception = assertThrows(ApiException.class,
                () -> applicantService.addWorkExperience(USER_ID, request));

        assertThat(exception.getStatus()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(exception.getMessage()).contains("end date");
        verifyNoInteractions(profileRepository);
    }

    @Test
    void rejectsLanguageTestExpiringOnItsTestDate() {
        LanguageTestRequest request = new LanguageTestRequest(
                LanguageTestType.IELTS, new BigDecimal("7.50"),
                LocalDate.of(2025, 1, 15), LocalDate.of(2025, 1, 15));

        ApiException exception = assertThrows(ApiException.class,
                () -> applicantService.addLanguageTest(USER_ID, request));

        assertThat(exception.getStatus()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(exception.getMessage()).contains("Expiry date");
        verifyNoInteractions(profileRepository);
    }

    @Test
    void rejectsBudgetWithoutCurrency() {
        UpdateProfileRequest request = new UpdateProfileRequest(
                "Ayesha Rahman", null, null, null, null, null, null, null, null,
                new BigDecimal("1000.00"), null);

        ApiException exception = assertThrows(ApiException.class,
                () -> applicantService.saveProfile(USER_ID, request));

        assertThat(exception.getStatus()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(exception.getMessage()).contains("Budget currency");
        verifyNoInteractions(profileRepository);
    }

    @Test
    void cannotUpdateAnEducationOwnedByAnotherApplicant() {
        when(profileRepository.findByUserId(USER_ID)).thenReturn(Optional.of(profile()));
        EducationRequest request = educationRequest(
                LocalDate.of(2020, 1, 1), null, null, null);

        ResourceNotFoundException exception = assertThrows(ResourceNotFoundException.class,
                () -> applicantService.updateEducation(USER_ID, UUID.randomUUID(), request));

        assertThat(exception.getStatus()).isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(exception.getMessage()).isEqualTo("Education not found");
    }

    @Test
    void cannotDeleteAWorkExperienceOwnedByAnotherApplicant() {
        when(profileRepository.findByUserId(USER_ID)).thenReturn(Optional.of(profile()));

        ResourceNotFoundException exception = assertThrows(ResourceNotFoundException.class,
                () -> applicantService.deleteWorkExperience(USER_ID, UUID.randomUUID()));

        assertThat(exception.getStatus()).isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(exception.getMessage()).isEqualTo("Work experience not found");
    }

    @Test
    void addingEducationRecalculatesCompletion() {
        when(profileRepository.findByUserId(USER_ID)).thenReturn(Optional.of(profile()));
        EducationRequest request = educationRequest(
                LocalDate.of(2020, 1, 1), LocalDate.of(2024, 1, 1), null, null);

        ApplicantProfileResponse response = applicantService.addEducation(USER_ID, request);

        assertThat(response.educations()).hasSize(1);
        assertThat(response.completionPercent()).isEqualTo(26);
        assertThat(response.complete()).isFalse();
    }

    private static ApplicantProfile profile() {
        User user = new User("applicant@example.com", "hash", Role.APPLICANT);
        return new ApplicantProfile(user, "Ayesha Rahman");
    }

    private static EducationRequest educationRequest(LocalDate startDate, LocalDate endDate,
                                                     BigDecimal gpa, BigDecimal gradingScale) {
        return new EducationRequest(
                "BRAC University",
                DegreeLevel.BACHELOR,
                "Computer Science",
                "Bangladesh",
                startDate,
                endDate,
                gpa,
                gradingScale);
    }
}
