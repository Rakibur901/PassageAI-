package com.PassageAI.backend.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.PassageAI.backend.dto.ApplicationDetailResponse;
import com.PassageAI.backend.dto.ApplicationProgressResponse;
import com.PassageAI.backend.dto.ApplicationSummaryResponse;
import com.PassageAI.backend.dto.CreateApplicationRequest;
import com.PassageAI.backend.dto.PageResponse;
import com.PassageAI.backend.dto.TimelineResponse;
import com.PassageAI.backend.entity.ApplicantProfile;
import com.PassageAI.backend.entity.Application;
import com.PassageAI.backend.entity.ApplicationStatus;
import com.PassageAI.backend.entity.DegreeLevel;
import com.PassageAI.backend.entity.Program;
import com.PassageAI.backend.entity.Role;
import com.PassageAI.backend.entity.Task;
import com.PassageAI.backend.entity.TaskStatus;
import com.PassageAI.backend.entity.University;
import com.PassageAI.backend.entity.User;
import com.PassageAI.backend.exception.ApiException;
import com.PassageAI.backend.exception.ResourceNotFoundException;
import com.PassageAI.backend.repository.ApplicantProfileRepository;
import com.PassageAI.backend.repository.ApplicationRepository;
import com.PassageAI.backend.repository.ProgramRepository;
import com.PassageAI.backend.repository.UniversityRepository;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
class ApplicationServiceTest {

    @Mock
    private ApplicationRepository applicationRepository;

    @Mock
    private ApplicantProfileRepository profileRepository;

    @Mock
    private UniversityRepository universityRepository;

    @Mock
    private ProgramRepository programRepository;

    @Spy
    private TimelineService timelineService = new TimelineService();

    @InjectMocks
    private ApplicationService applicationService;

    // ---- create ----------------------------------------------------------

    @Test
    void createBuildsTheApplicationAndItsTimeline() {
        User user = user();
        ApplicantProfile profile = profile(user);
        University university = university("King's College London");
        Program program = program(university, LocalDate.now().plusDays(200));
        when(profileRepository.findByUserId(user.getId())).thenReturn(Optional.of(profile));
        when(universityRepository.findById(university.getId())).thenReturn(Optional.of(university));
        when(programRepository.findById(program.getId())).thenReturn(Optional.of(program));
        when(applicationRepository.save(any(Application.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        ApplicationDetailResponse response = applicationService.create(user.getId(),
                request(university.getId(), program.getId()));

        assertThat(response.universityName()).isEqualTo("King's College London");
        assertThat(response.targetIntake()).isEqualTo("Fall 2027");
        assertThat(response.status()).isEqualTo(com.PassageAI.backend.entity.ApplicationStatus.DRAFT);
        assertThat(response.taskCount()).isEqualTo(TimelineService.GENERATED_TASK_COUNT);
        assertThat(response.timeline()).isNotNull();
        assertThat(response.timeline().tasks()).hasSize(TimelineService.GENERATED_TASK_COUNT);
        assertThat(response.timeline().tasks()).isSortedAccordingTo(
                java.util.Comparator.comparing(com.PassageAI.backend.dto.TaskResponse::dueDate));
        verify(applicationRepository).save(any(Application.class));
    }

    @Test
    void createRequiresAProfile() {
        User user = user();
        when(profileRepository.findByUserId(user.getId())).thenReturn(Optional.empty());

        ResourceNotFoundException exception = assertThrows(ResourceNotFoundException.class,
                () -> applicationService.create(user.getId(), request(UUID.randomUUID(), UUID.randomUUID())));

        assertThat(exception.getMessage()).contains("profile");
        verifyNoInteractions(universityRepository, programRepository, applicationRepository);
    }

    @Test
    void createRejectsAnUnknownUniversity() {
        User user = user();
        when(profileRepository.findByUserId(user.getId())).thenReturn(Optional.of(profile(user)));
        UUID universityId = UUID.randomUUID();
        when(universityRepository.findById(universityId)).thenReturn(Optional.empty());

        ResourceNotFoundException exception = assertThrows(ResourceNotFoundException.class,
                () -> applicationService.create(user.getId(), request(universityId, UUID.randomUUID())));

        assertThat(exception.getMessage()).isEqualTo("University not found");
        verifyNoInteractions(programRepository, applicationRepository);
    }

    @Test
    void createRejectsAnUnknownProgram() {
        User user = user();
        University university = university("Test University");
        when(profileRepository.findByUserId(user.getId())).thenReturn(Optional.of(profile(user)));
        when(universityRepository.findById(university.getId())).thenReturn(Optional.of(university));
        UUID programId = UUID.randomUUID();
        when(programRepository.findById(programId)).thenReturn(Optional.empty());

        ResourceNotFoundException exception = assertThrows(ResourceNotFoundException.class,
                () -> applicationService.create(user.getId(), request(university.getId(), programId)));

        assertThat(exception.getMessage()).isEqualTo("Program not found");
        verifyNoInteractions(applicationRepository);
    }

    @Test
    void createRejectsAProgramThatBelongsToAnotherUniversity() {
        User user = user();
        University chosen = university("Chosen University");
        University other = university("Other University");
        Program program = program(other, LocalDate.now().plusDays(200));
        when(profileRepository.findByUserId(user.getId())).thenReturn(Optional.of(profile(user)));
        when(universityRepository.findById(chosen.getId())).thenReturn(Optional.of(chosen));
        when(programRepository.findById(program.getId())).thenReturn(Optional.of(program));

        ApiException exception = assertThrows(ApiException.class,
                () -> applicationService.create(user.getId(),
                        request(chosen.getId(), program.getId())));

        assertThat(exception.getStatus()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(exception.getMessage()).contains("does not belong");
        verify(applicationRepository, never()).save(any(Application.class));
    }

    // ---- list ------------------------------------------------------------

    @Test
    void listReturnsAnEmptyPageWhenThereIsNoProfile() {
        User user = user();
        when(profileRepository.findByUserId(user.getId())).thenReturn(Optional.empty());

        PageResponse<ApplicationSummaryResponse> response = applicationService.list(user.getId(), 0, 10);

        assertThat(response.content()).isEmpty();
        assertThat(response.totalItems()).isZero();
        assertThat(response.first()).isTrue();
        assertThat(response.last()).isTrue();
        verifyNoInteractions(applicationRepository);
    }

    @Test
    void listReturnsOnlyTheCallersApplicationsNewestFirst() {
        User user = user();
        ApplicantProfile profile = profile(user);
        Application older = application(profile, university("Older University"),
                LocalDate.now().plusDays(150));
        Application newer = application(profile, university("Newer University"),
                LocalDate.now().plusDays(250));
        when(profileRepository.findByUserId(user.getId())).thenReturn(Optional.of(profile));
        when(applicationRepository.findByProfileId(eq(profile.getId()), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(newer, older)));

        PageResponse<ApplicationSummaryResponse> response = applicationService.list(user.getId(), 0, 10);

        assertThat(response.content()).hasSize(2);
        assertThat(response.content()).extracting(ApplicationSummaryResponse::universityName)
                .containsExactly("Newer University", "Older University");

        ArgumentCaptor<Pageable> pageable = ArgumentCaptor.forClass(Pageable.class);
        verify(applicationRepository).findByProfileId(eq(profile.getId()), pageable.capture());
        assertThat(pageable.getValue().getSort())
                .isEqualTo(Sort.by(Sort.Order.desc("createdAt")));
        assertThat(pageable.getValue().getPageNumber()).isZero();
        assertThat(pageable.getValue().getPageSize()).isEqualTo(10);
    }

    // ---- detail and timeline --------------------------------------------

    @Test
    void detailReturnsOnlyAnApplicationOwnedByTheCaller() {
        User user = user();
        ApplicantProfile profile = profile(user);
        when(profileRepository.findByUserId(user.getId())).thenReturn(Optional.of(profile));
        UUID applicationId = UUID.randomUUID();
        when(applicationRepository.findByIdAndProfileId(applicationId, profile.getId()))
                .thenReturn(Optional.empty());

        ResourceNotFoundException exception = assertThrows(ResourceNotFoundException.class,
                () -> applicationService.detail(user.getId(), applicationId));

        assertThat(exception.getMessage()).isEqualTo("Application not found");
    }

    @Test
    void detailMapsTheOwnedApplication() {
        User user = user();
        ApplicantProfile profile = profile(user);
        Application application = application(profile, university("Owned University"),
                LocalDate.now().plusDays(200));
        when(profileRepository.findByUserId(user.getId())).thenReturn(Optional.of(profile));
        when(applicationRepository.findByIdAndProfileId(application.getId(), profile.getId()))
                .thenReturn(Optional.of(application));

        ApplicationDetailResponse response = applicationService.detail(user.getId(), application.getId());

        assertThat(response.id()).isEqualTo(application.getId());
        assertThat(response.universityName()).isEqualTo("Owned University");
        assertThat(response.timeline().tasks()).hasSize(TimelineService.GENERATED_TASK_COUNT);
    }

    @Test
    void timelineGeneratesOneWhenTheApplicationHasNoneYet() {
        User user = user();
        ApplicantProfile profile = profile(user);
        University university = university("No Timeline University");
        Program program = program(university, LocalDate.now().plusDays(200));
        Application application = new Application(profile, university, program, "Fall 2027");
        ReflectionTestUtils.setField(application, "id", UUID.randomUUID());
        when(profileRepository.findByUserId(user.getId())).thenReturn(Optional.of(profile));
        when(applicationRepository.findByIdAndProfileId(application.getId(), profile.getId()))
                .thenReturn(Optional.of(application));
        when(applicationRepository.save(any(Application.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        TimelineResponse response = applicationService.timeline(user.getId(), application.getId());

        assertThat(response.tasks()).hasSize(TimelineService.GENERATED_TASK_COUNT);
        verify(applicationRepository).save(application);
    }

    @Test
    void regenerateReplacesTasksOnTheSameTimeline() {
        User user = user();
        ApplicantProfile profile = profile(user);
        Application application = application(profile, university("Regenerate University"),
                LocalDate.now().plusDays(200));
        Object timeline = application.getTimeline();
        application.getTasks().get(0).markDone();
        when(profileRepository.findByUserId(user.getId())).thenReturn(Optional.of(profile));
        when(applicationRepository.findByIdAndProfileId(application.getId(), profile.getId()))
                .thenReturn(Optional.of(application));
        when(applicationRepository.save(any(Application.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        TimelineResponse response = applicationService.regenerateTimeline(user.getId(), application.getId());

        assertThat(application.getTimeline()).isSameAs(timeline);
        assertThat(response.tasks()).hasSize(TimelineService.GENERATED_TASK_COUNT);
        assertThat(response.tasks()).allSatisfy(task ->
                assertThat(task.status()).isEqualTo(TaskStatus.TODO));
        verify(applicationRepository).save(application);
    }

    // ---- progress (F18) --------------------------------------------------

    @Test
    void progressReportsCountsPercentAndNextTask() {
        User user = user();
        ApplicantProfile profile = profile(user);
        Application application = application(profile, university("Progress University"),
                LocalDate.now().plusDays(200));
        application.getTasks().get(0).markDone();
        application.getTasks().get(1).changeStatus(TaskStatus.IN_PROGRESS);
        when(profileRepository.findByUserId(user.getId())).thenReturn(Optional.of(profile));
        when(applicationRepository.findByIdAndProfileId(application.getId(), profile.getId()))
                .thenReturn(Optional.of(application));

        ApplicationProgressResponse response = applicationService.progress(user.getId(),
                application.getId());

        assertThat(response.applicationId()).isEqualTo(application.getId());
        assertThat(response.status()).isEqualTo(com.PassageAI.backend.entity.ApplicationStatus.DRAFT);
        assertThat(response.taskCount()).isEqualTo(TimelineService.GENERATED_TASK_COUNT);
        assertThat(response.completedTaskCount()).isEqualTo(1);
        assertThat(response.inProgressTaskCount()).isEqualTo(1);
        assertThat(response.overdueTaskCount()).isZero();
        assertThat(response.progressPercent())
                .isEqualTo(100 / TimelineService.GENERATED_TASK_COUNT);
        assertThat(response.nextTask()).isNotNull();
        assertThat(response.nextTask().status()).isNotEqualTo(TaskStatus.DONE);
        assertThat(response.tasks()).hasSize(TimelineService.GENERATED_TASK_COUNT);
        assertThat(response.tasks()).isSortedAccordingTo(
                java.util.Comparator.comparing(com.PassageAI.backend.dto.TaskResponse::dueDate));
    }

    @Test
    void progressHandlesAnApplicationWithoutTasks() {
        User user = user();
        ApplicantProfile profile = profile(user);
        Application application = new Application(profile, university("Empty University"),
                program(university("Empty University"), LocalDate.now().plusDays(200)),
                "Fall 2027");
        ReflectionTestUtils.setField(application, "id", UUID.randomUUID());
        when(profileRepository.findByUserId(user.getId())).thenReturn(Optional.of(profile));
        when(applicationRepository.findByIdAndProfileId(application.getId(), profile.getId()))
                .thenReturn(Optional.of(application));

        ApplicationProgressResponse response = applicationService.progress(user.getId(),
                application.getId());

        assertThat(response.taskCount()).isZero();
        assertThat(response.progressPercent()).isZero();
        assertThat(response.nextTask()).isNull();
        assertThat(response.tasks()).isEmpty();
    }

    @Test
    void progressReturnsOnlyAnApplicationOwnedByTheCaller() {
        User user = user();
        ApplicantProfile profile = profile(user);
        UUID applicationId = UUID.randomUUID();
        when(profileRepository.findByUserId(user.getId())).thenReturn(Optional.of(profile));
        when(applicationRepository.findByIdAndProfileId(applicationId, profile.getId()))
                .thenReturn(Optional.empty());

        ResourceNotFoundException exception = assertThrows(ResourceNotFoundException.class,
                () -> applicationService.progress(user.getId(), applicationId));

        assertThat(exception.getMessage()).isEqualTo("Application not found");
    }

    // ---- status (F18) ----------------------------------------------------

    @Test
    void statusMovesForwardAndKeepsTheFirstSubmissionTime() {
        User user = user();
        Application application = ownedApplication(user);

        ApplicationProgressResponse submitted = applicationService.updateStatus(
                user.getId(), application.getId(), ApplicationStatus.SUBMITTED);

        assertThat(submitted.status()).isEqualTo(ApplicationStatus.SUBMITTED);
        assertThat(submitted.submittedAt()).isNotNull();
        assertThat(submitted.nextStatuses()).containsExactly(
                ApplicationStatus.OFFER_RECEIVED, ApplicationStatus.REJECTED);

        for (ApplicationStatus next : List.of(ApplicationStatus.OFFER_RECEIVED,
                ApplicationStatus.VISA_APPLIED, ApplicationStatus.VISA_APPROVED,
                ApplicationStatus.COMPLETED)) {
            ApplicationProgressResponse response = applicationService.updateStatus(
                    user.getId(), application.getId(), next);
            assertThat(response.status()).isEqualTo(next);
            assertThat(response.submittedAt()).isEqualTo(submitted.submittedAt());
        }
        assertThat(application.getStatus().nextStatuses()).isEmpty();
    }

    @Test
    void statusRejectsSkippedRepeatedAndBackwardMoves() {
        User user = user();
        Application application = ownedApplication(user);

        assertStatusConflict(user, application, ApplicationStatus.OFFER_RECEIVED);
        assertThat(application.getStatus()).isEqualTo(ApplicationStatus.DRAFT);

        application.changeStatus(ApplicationStatus.SUBMITTED);
        assertStatusConflict(user, application, ApplicationStatus.SUBMITTED);
        assertStatusConflict(user, application, ApplicationStatus.IN_PROGRESS);

        application.changeStatus(ApplicationStatus.REJECTED);
        assertStatusConflict(user, application, ApplicationStatus.OFFER_RECEIVED);
    }

    @Test
    void statusChangesOnlyAnApplicationOwnedByTheCaller() {
        User user = user();
        ApplicantProfile profile = profile(user);
        UUID applicationId = UUID.randomUUID();
        when(profileRepository.findByUserId(user.getId())).thenReturn(Optional.of(profile));
        when(applicationRepository.findByIdAndProfileId(applicationId, profile.getId()))
                .thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> applicationService.updateStatus(
                user.getId(), applicationId, ApplicationStatus.SUBMITTED));
    }

    private void assertStatusConflict(User user, Application application,
                                      ApplicationStatus status) {
        ApiException exception = assertThrows(ApiException.class,
                () -> applicationService.updateStatus(user.getId(), application.getId(), status));
        assertThat(exception.getStatus()).isEqualTo(HttpStatus.CONFLICT);
    }

    // ---- helpers ---------------------------------------------------------

    private static CreateApplicationRequest request(UUID universityId, UUID programId) {
        return new CreateApplicationRequest(universityId, programId, "Fall 2027");
    }

    private static User user() {
        User user = new User("applicant@example.com", "hash", Role.APPLICANT);
        ReflectionTestUtils.setField(user, "id", UUID.randomUUID());
        return user;
    }

    private static ApplicantProfile profile(User user) {
        ApplicantProfile profile = new ApplicantProfile(user, "Test Applicant");
        ReflectionTestUtils.setField(profile, "id", UUID.randomUUID());
        return profile;
    }

    private static University university(String name) {
        University university = new University(name, "United Kingdom", "London", null, 10,
                null, true);
        ReflectionTestUtils.setField(university, "id", UUID.randomUUID());
        return university;
    }

    private Application ownedApplication(User user) {
        ApplicantProfile profile = profile(user);
        Application application = application(profile, university("Status University"),
                LocalDate.now().plusDays(200));
        when(profileRepository.findByUserId(user.getId())).thenReturn(Optional.of(profile));
        when(applicationRepository.findByIdAndProfileId(application.getId(), profile.getId()))
                .thenReturn(Optional.of(application));
        return application;
    }

    private static Program program(University university, LocalDate deadline) {
        Program program = new Program(university, "MSc Computer Science", DegreeLevel.MASTER,
                "Computer Science", 12, new BigDecimal("24000.00"), "GBP", null, null,
                "Fall 2027", deadline);
        ReflectionTestUtils.setField(program, "id", UUID.randomUUID());
        return program;
    }

    private Application application(ApplicantProfile profile, University university,
                                    LocalDate deadline) {
        Program program = program(university, deadline);
        Application application = new Application(profile, university, program, "Fall 2027");
        ReflectionTestUtils.setField(application, "id", UUID.randomUUID());
        timelineService.generate(application);
        return application;
    }
}
