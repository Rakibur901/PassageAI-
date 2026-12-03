package com.PassageAI.backend.service;

import com.PassageAI.backend.dto.ApplicantProfileResponse;
import com.PassageAI.backend.dto.EducationRequest;
import com.PassageAI.backend.dto.LanguageTestRequest;
import com.PassageAI.backend.dto.UpdateProfileRequest;
import com.PassageAI.backend.dto.WorkExperienceRequest;
import com.PassageAI.backend.entity.ApplicantProfile;
import com.PassageAI.backend.entity.Education;
import com.PassageAI.backend.entity.LanguageTest;
import com.PassageAI.backend.entity.Role;
import com.PassageAI.backend.entity.User;
import com.PassageAI.backend.entity.WorkExperience;
import com.PassageAI.backend.exception.ApiException;
import com.PassageAI.backend.exception.ResourceNotFoundException;
import com.PassageAI.backend.repository.ApplicantProfileRepository;
import com.PassageAI.backend.repository.UserRepository;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ApplicantService {

    private final ApplicantProfileRepository profileRepository;
    private final UserRepository userRepository;

    public ApplicantService(ApplicantProfileRepository profileRepository,
                            UserRepository userRepository) {
        this.profileRepository = profileRepository;
        this.userRepository = userRepository;
    }

    @Transactional(readOnly = true)
    public ApplicantProfileResponse getProfile(UUID userId) {
        return ApplicantProfileResponse.from(findProfile(userId));
    }

    /**
     * Idempotent upsert: the first save creates the profile, later saves update it.
     */
    @Transactional
    public ApplicantProfileResponse saveProfile(UUID userId, UpdateProfileRequest request) {
        if (request.yearlyBudget() != null && request.budgetCurrency() == null) {
            throw new ApiException(HttpStatus.BAD_REQUEST,
                    "Budget currency is required when a yearly budget is set");
        }

        ApplicantProfile profile = profileRepository.findByUserId(userId)
                .orElseGet(() -> new ApplicantProfile(loadApplicant(userId), request.fullName()));

        profile.updateDetails(
                request.fullName(),
                request.dateOfBirth(),
                request.nationality(),
                request.countryOfResidence(),
                request.phone(),
                request.targetCountry(),
                request.targetDegreeLevel(),
                request.targetField(),
                request.intendedIntake(),
                request.yearlyBudget(),
                request.budgetCurrency());

        return ApplicantProfileResponse.from(profileRepository.save(profile));
    }

    @Transactional
    public ApplicantProfileResponse addEducation(UUID userId, EducationRequest request) {
        validateEducation(request);
        ApplicantProfile profile = findProfile(userId);
        profile.addEducation(new Education(
                request.institution(),
                request.degreeLevel(),
                request.fieldOfStudy(),
                request.country(),
                request.startDate(),
                request.endDate(),
                request.gpa(),
                request.gradingScale()));
        profileRepository.flush();
        return ApplicantProfileResponse.from(profile);
    }

    @Transactional
    public ApplicantProfileResponse updateEducation(UUID userId, UUID educationId,
                                                    EducationRequest request) {
        validateEducation(request);
        ApplicantProfile profile = findProfile(userId);
        Education education = findEducation(profile, educationId);
        education.update(
                request.institution(),
                request.degreeLevel(),
                request.fieldOfStudy(),
                request.country(),
                request.startDate(),
                request.endDate(),
                request.gpa(),
                request.gradingScale());
        return ApplicantProfileResponse.from(profile);
    }

    @Transactional
    public void deleteEducation(UUID userId, UUID educationId) {
        ApplicantProfile profile = findProfile(userId);
        profile.removeEducation(findEducation(profile, educationId));
    }

    @Transactional
    public ApplicantProfileResponse addWorkExperience(UUID userId, WorkExperienceRequest request) {
        validateWorkExperience(request);
        ApplicantProfile profile = findProfile(userId);
        profile.addWorkExperience(new WorkExperience(
                request.employer(),
                request.jobTitle(),
                request.startDate(),
                request.endDate(),
                request.current(),
                request.description()));
        profileRepository.flush();
        return ApplicantProfileResponse.from(profile);
    }

    @Transactional
    public ApplicantProfileResponse updateWorkExperience(UUID userId, UUID workExperienceId,
                                                         WorkExperienceRequest request) {
        validateWorkExperience(request);
        ApplicantProfile profile = findProfile(userId);
        WorkExperience workExperience = findWorkExperience(profile, workExperienceId);
        workExperience.update(
                request.employer(),
                request.jobTitle(),
                request.startDate(),
                request.endDate(),
                request.current(),
                request.description());
        return ApplicantProfileResponse.from(profile);
    }

    @Transactional
    public void deleteWorkExperience(UUID userId, UUID workExperienceId) {
        ApplicantProfile profile = findProfile(userId);
        profile.removeWorkExperience(findWorkExperience(profile, workExperienceId));
    }

    @Transactional
    public ApplicantProfileResponse addLanguageTest(UUID userId, LanguageTestRequest request) {
        validateLanguageTest(request);
        ApplicantProfile profile = findProfile(userId);
        profile.addLanguageTest(new LanguageTest(
                request.testType(),
                request.overallScore(),
                request.testDate(),
                request.expiryDate()));
        profileRepository.flush();
        return ApplicantProfileResponse.from(profile);
    }

    @Transactional
    public ApplicantProfileResponse updateLanguageTest(UUID userId, UUID languageTestId,
                                                       LanguageTestRequest request) {
        validateLanguageTest(request);
        ApplicantProfile profile = findProfile(userId);
        LanguageTest languageTest = findLanguageTest(profile, languageTestId);
        languageTest.update(
                request.testType(),
                request.overallScore(),
                request.testDate(),
                request.expiryDate());
        return ApplicantProfileResponse.from(profile);
    }

    @Transactional
    public void deleteLanguageTest(UUID userId, UUID languageTestId) {
        ApplicantProfile profile = findProfile(userId);
        profile.removeLanguageTest(findLanguageTest(profile, languageTestId));
    }

    private ApplicantProfile findProfile(UUID userId) {
        return profileRepository.findByUserId(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Profile not found"));
    }

    private User loadApplicant(UUID userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        if (user.getRole() != Role.APPLICANT) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Only applicants have a profile");
        }
        return user;
    }

    private Education findEducation(ApplicantProfile profile, UUID educationId) {
        return profile.getEducations().stream()
                .filter(education -> education.getId().equals(educationId))
                .findFirst()
                .orElseThrow(() -> new ResourceNotFoundException("Education not found"));
    }

    private WorkExperience findWorkExperience(ApplicantProfile profile, UUID workExperienceId) {
        return profile.getWorkExperiences().stream()
                .filter(workExperience -> workExperience.getId().equals(workExperienceId))
                .findFirst()
                .orElseThrow(() -> new ResourceNotFoundException("Work experience not found"));
    }

    private LanguageTest findLanguageTest(ApplicantProfile profile, UUID languageTestId) {
        return profile.getLanguageTests().stream()
                .filter(languageTest -> languageTest.getId().equals(languageTestId))
                .findFirst()
                .orElseThrow(() -> new ResourceNotFoundException("Language test not found"));
    }

    private void validateEducation(EducationRequest request) {
        if (request.endDate() != null && request.endDate().isBefore(request.startDate())) {
            throw new ApiException(HttpStatus.BAD_REQUEST,
                    "Education end date cannot be before its start date");
        }
        if ((request.gpa() == null) != (request.gradingScale() == null)) {
            throw new ApiException(HttpStatus.BAD_REQUEST,
                    "GPA and grading scale must be provided together");
        }
        if (request.gpa() != null && request.gpa().compareTo(request.gradingScale()) > 0) {
            throw new ApiException(HttpStatus.BAD_REQUEST,
                    "GPA cannot exceed the grading scale");
        }
    }

    private void validateWorkExperience(WorkExperienceRequest request) {
        if (!request.current() && request.endDate() == null) {
            throw new ApiException(HttpStatus.BAD_REQUEST,
                    "End date is required unless this is your current job");
        }
        if (!request.current() && request.endDate() != null
                && request.endDate().isBefore(request.startDate())) {
            throw new ApiException(HttpStatus.BAD_REQUEST,
                    "Work experience end date cannot be before its start date");
        }
    }

    private void validateLanguageTest(LanguageTestRequest request) {
        if (request.expiryDate() != null && !request.expiryDate().isAfter(request.testDate())) {
            throw new ApiException(HttpStatus.BAD_REQUEST,
                    "Expiry date must be after the test date");
        }
    }
}
