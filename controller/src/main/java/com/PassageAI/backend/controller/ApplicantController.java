package com.PassageAI.backend.controller;

import com.PassageAI.backend.dto.ApplicantProfileResponse;
import com.PassageAI.backend.dto.EducationRequest;
import com.PassageAI.backend.dto.LanguageTestRequest;
import com.PassageAI.backend.dto.ReadinessReport;
import com.PassageAI.backend.dto.StandardizedTestRequest;
import com.PassageAI.backend.dto.UpdateProfileRequest;
import com.PassageAI.backend.dto.WorkExperienceRequest;
import com.PassageAI.backend.security.UserPrincipal;
import com.PassageAI.backend.service.ApplicantService;
import com.PassageAI.backend.service.ReadinessService;
import jakarta.validation.Valid;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/applicants")
@PreAuthorize("hasRole('APPLICANT')")
public class ApplicantController {

    private final ApplicantService applicantService;
    private final ReadinessService readinessService;

    public ApplicantController(ApplicantService applicantService,
                               ReadinessService readinessService) {
        this.applicantService = applicantService;
        this.readinessService = readinessService;
    }

    @GetMapping("/me")
    public ApplicantProfileResponse me(@AuthenticationPrincipal UserPrincipal principal) {
        return applicantService.getProfile(principal.id());
    }

    @GetMapping("/me/readiness")
    public ReadinessReport readiness(@AuthenticationPrincipal UserPrincipal principal) {
        return readinessService.calculateReadiness(principal.id());
    }

    @PutMapping("/me")
    public ApplicantProfileResponse save(
            @AuthenticationPrincipal UserPrincipal principal,
            @Valid @RequestBody UpdateProfileRequest request) {
        return applicantService.saveProfile(principal.id(), request);
    }

    @PostMapping("/me/educations")
    @ResponseStatus(HttpStatus.CREATED)
    public ApplicantProfileResponse addEducation(
            @AuthenticationPrincipal UserPrincipal principal,
            @Valid @RequestBody EducationRequest request) {
        return applicantService.addEducation(principal.id(), request);
    }

    @PutMapping("/me/educations/{educationId}")
    public ApplicantProfileResponse updateEducation(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable UUID educationId,
            @Valid @RequestBody EducationRequest request) {
        return applicantService.updateEducation(principal.id(), educationId, request);
    }

    @DeleteMapping("/me/educations/{educationId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteEducation(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable UUID educationId) {
        applicantService.deleteEducation(principal.id(), educationId);
    }

    @PostMapping("/me/work-experiences")
    @ResponseStatus(HttpStatus.CREATED)
    public ApplicantProfileResponse addWorkExperience(
            @AuthenticationPrincipal UserPrincipal principal,
            @Valid @RequestBody WorkExperienceRequest request) {
        return applicantService.addWorkExperience(principal.id(), request);
    }

    @PutMapping("/me/work-experiences/{workExperienceId}")
    public ApplicantProfileResponse updateWorkExperience(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable UUID workExperienceId,
            @Valid @RequestBody WorkExperienceRequest request) {
        return applicantService.updateWorkExperience(principal.id(), workExperienceId, request);
    }

    @DeleteMapping("/me/work-experiences/{workExperienceId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteWorkExperience(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable UUID workExperienceId) {
        applicantService.deleteWorkExperience(principal.id(), workExperienceId);
    }

    @PostMapping("/me/language-tests")
    @ResponseStatus(HttpStatus.CREATED)
    public ApplicantProfileResponse addLanguageTest(
            @AuthenticationPrincipal UserPrincipal principal,
            @Valid @RequestBody LanguageTestRequest request) {
        return applicantService.addLanguageTest(principal.id(), request);
    }

    @PutMapping("/me/language-tests/{languageTestId}")
    public ApplicantProfileResponse updateLanguageTest(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable UUID languageTestId,
            @Valid @RequestBody LanguageTestRequest request) {
        return applicantService.updateLanguageTest(principal.id(), languageTestId, request);
    }

    @DeleteMapping("/me/language-tests/{languageTestId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteLanguageTest(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable UUID languageTestId) {
        applicantService.deleteLanguageTest(principal.id(), languageTestId);
    }

    @PostMapping("/me/standardized-tests")
    @ResponseStatus(HttpStatus.CREATED)
    public ApplicantProfileResponse addStandardizedTest(
            @AuthenticationPrincipal UserPrincipal principal,
            @Valid @RequestBody StandardizedTestRequest request) {
        return applicantService.addStandardizedTest(principal.id(), request);
    }

    @PutMapping("/me/standardized-tests/{standardizedTestId}")
    public ApplicantProfileResponse updateStandardizedTest(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable UUID standardizedTestId,
            @Valid @RequestBody StandardizedTestRequest request) {
        return applicantService.updateStandardizedTest(principal.id(), standardizedTestId, request);
    }

    @DeleteMapping("/me/standardized-tests/{standardizedTestId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteStandardizedTest(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable UUID standardizedTestId) {
        applicantService.deleteStandardizedTest(principal.id(), standardizedTestId);
    }
}
