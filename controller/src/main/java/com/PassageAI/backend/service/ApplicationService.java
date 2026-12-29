package com.PassageAI.backend.service;

import com.PassageAI.backend.dto.ApplicationDetailResponse;
import com.PassageAI.backend.dto.ApplicationProgressResponse;
import com.PassageAI.backend.dto.ApplicationSummaryResponse;
import com.PassageAI.backend.dto.CreateApplicationRequest;
import com.PassageAI.backend.dto.PageResponse;
import com.PassageAI.backend.dto.TimelineResponse;
import com.PassageAI.backend.entity.ApplicantProfile;
import com.PassageAI.backend.entity.Application;
import com.PassageAI.backend.entity.ApplicationStatus;
import com.PassageAI.backend.entity.Program;
import com.PassageAI.backend.entity.University;
import com.PassageAI.backend.exception.ApiException;
import com.PassageAI.backend.exception.ResourceNotFoundException;
import com.PassageAI.backend.repository.ApplicantProfileRepository;
import com.PassageAI.backend.repository.ApplicationRepository;
import com.PassageAI.backend.repository.ProgramRepository;
import com.PassageAI.backend.repository.UniversityRepository;
import java.util.List;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Applicant applications and their generated timelines (F7). Ownership is
 * always resolved through the caller's profile, never an id from the request.
 */
@Service
public class ApplicationService {

    private final ApplicationRepository applicationRepository;
    private final ApplicantProfileRepository profileRepository;
    private final UniversityRepository universityRepository;
    private final ProgramRepository programRepository;
    private final TimelineService timelineService;

    public ApplicationService(ApplicationRepository applicationRepository,
                              ApplicantProfileRepository profileRepository,
                              UniversityRepository universityRepository,
                              ProgramRepository programRepository,
                              TimelineService timelineService) {
        this.applicationRepository = applicationRepository;
        this.profileRepository = profileRepository;
        this.universityRepository = universityRepository;
        this.programRepository = programRepository;
        this.timelineService = timelineService;
    }

    @Transactional
    public ApplicationDetailResponse create(UUID userId, CreateApplicationRequest request) {
        ApplicantProfile profile = profileRepository.findByUserId(userId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Create your profile before adding an application"));
        University university = universityRepository.findById(request.universityId())
                .orElseThrow(() -> new ResourceNotFoundException("University not found"));
        Program program = programRepository.findById(request.programId())
                .orElseThrow(() -> new ResourceNotFoundException("Program not found"));
        if (!program.getUniversity().getId().equals(university.getId())) {
            throw new ApiException(HttpStatus.BAD_REQUEST,
                    "The program does not belong to the chosen university");
        }

        Application application = new Application(profile, university, program,
                request.targetIntake());
        timelineService.generate(application);
        return ApplicationDetailResponse.from(applicationRepository.save(application));
    }

    @Transactional(readOnly = true)
    public PageResponse<ApplicationSummaryResponse> list(UUID userId, int page, int size) {
        ApplicantProfile profile = profileRepository.findByUserId(userId).orElse(null);
        if (profile == null) {
            return new PageResponse<>(List.of(), page, size, 0, 0, true, true);
        }
        Page<Application> applications = applicationRepository.findByProfileId(
                profile.getId(),
                PageRequest.of(page, size, Sort.by(Sort.Order.desc("createdAt"))));
        return PageResponse.from(applications.map(ApplicationSummaryResponse::from));
    }

    @Transactional(readOnly = true)
    public ApplicationDetailResponse detail(UUID userId, UUID applicationId) {
        return ApplicationDetailResponse.from(requireOwned(userId, applicationId));
    }

    @Transactional(readOnly = true)
    public ApplicationProgressResponse progress(UUID userId, UUID applicationId) {
        return ApplicationProgressResponse.from(requireOwned(userId, applicationId));
    }

    /**
     * Records the next step of the application (F18). The readiness review is
     * advice, not a gate: submitting happens on the university's own site.
     */
    @Transactional
    public ApplicationProgressResponse updateStatus(UUID userId, UUID applicationId,
                                                    ApplicationStatus status) {
        Application application = requireOwned(userId, applicationId);
        if (!application.getStatus().canMoveTo(status)) {
            throw new ApiException(HttpStatus.CONFLICT,
                    "An application cannot move from %s to %s"
                            .formatted(application.getStatus(), status));
        }
        application.changeStatus(status);
        return ApplicationProgressResponse.from(application);
    }

    @Transactional
    public TimelineResponse timeline(UUID userId, UUID applicationId) {
        Application application = requireOwned(userId, applicationId);
        if (application.getTimeline() == null) {
            timelineService.generate(application);
            applicationRepository.save(application);
        }
        return TimelineResponse.from(application);
    }

    @Transactional
    public TimelineResponse regenerateTimeline(UUID userId, UUID applicationId) {
        Application application = requireOwned(userId, applicationId);
        timelineService.generate(application);
        applicationRepository.save(application);
        return TimelineResponse.from(application);
    }

    private Application requireOwned(UUID userId, UUID applicationId) {
        ApplicantProfile profile = profileRepository.findByUserId(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Application not found"));
        return applicationRepository.findByIdAndProfileId(applicationId, profile.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Application not found"));
    }
}
