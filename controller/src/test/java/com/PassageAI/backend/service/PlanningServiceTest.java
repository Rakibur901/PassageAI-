package com.PassageAI.backend.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.PassageAI.backend.dto.DocumentCheckResponse;
import com.PassageAI.backend.dto.DocumentCheckStatus;
import com.PassageAI.backend.dto.RequiredDocumentStatus;
import com.PassageAI.backend.dto.TravelPlanResponse;
import com.PassageAI.backend.entity.ApplicantProfile;
import com.PassageAI.backend.entity.Application;
import com.PassageAI.backend.entity.DegreeLevel;
import com.PassageAI.backend.entity.DocumentType;
import com.PassageAI.backend.entity.Priority;
import com.PassageAI.backend.entity.Program;
import com.PassageAI.backend.entity.Role;
import com.PassageAI.backend.entity.Task;
import com.PassageAI.backend.entity.TaskCategory;
import com.PassageAI.backend.entity.TaskStatus;
import com.PassageAI.backend.entity.University;
import com.PassageAI.backend.entity.User;
import com.PassageAI.backend.exception.ApiException;
import com.PassageAI.backend.exception.ResourceNotFoundException;
import com.PassageAI.backend.repository.ApplicantProfileRepository;
import com.PassageAI.backend.repository.ApplicationRepository;
import com.PassageAI.backend.repository.ReminderRepository;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
class PlanningServiceTest {

    private static final LocalDate TODAY = LocalDate.of(2026, 12, 28);
    private static final Clock CLOCK =
            Clock.fixed(Instant.parse("2026-12-28T08:00:00Z"), ZoneOffset.UTC);
    private static final UUID USER = UUID.randomUUID();

    @Mock
    private ApplicationRepository applicationRepository;
    @Mock
    private ApplicantProfileRepository profileRepository;
    @Mock
    private ReminderRepository reminderRepository;
    @Mock
    private DocumentValidationService documentValidationService;

    private PlanningService service;
    private Application application;

    @BeforeEach
    void setUp() {
        service = new PlanningService(applicationRepository, profileRepository,
                reminderRepository, documentValidationService, CLOCK);

        ApplicantProfile profile = new ApplicantProfile(
                new User("a@example.com", "hash", Role.APPLICANT), "Ayesha Rahman");
        ReflectionTestUtils.setField(profile, "id", UUID.randomUUID());
        University university = new University("King's College London", "United Kingdom",
                "London", null, null, null, true);
        Program program = new Program(university, "MSc Computer Science", DegreeLevel.MASTER,
                "Computer Science", 12, BigDecimal.TEN, "GBP", null, null, "Fall", null);
        application = new Application(profile, university, program, "Fall 2027");
        ReflectionTestUtils.setField(application, "id", UUID.randomUUID());

        lenient().when(profileRepository.findByUserId(USER)).thenReturn(Optional.of(profile));
        lenient().when(applicationRepository.findByIdAndProfileId(
                application.getId(), profile.getId())).thenReturn(Optional.of(application));
        lenient().when(applicationRepository.save(any())).thenAnswer(call -> {
            application.getTasks().stream().filter(task -> task.getId() == null)
                    .forEach(task -> ReflectionTestUtils.setField(
                            task, "id", UUID.randomUUID()));
            return application;
        });
        lenient().when(documentValidationService.check(USER, application.getId())).thenReturn(
                new DocumentCheckResponse(application.getId(), "", "", "", "",
                        DocumentCheckStatus.COMPLETE, "", 1, 1, 0, 0, 0,
                        List.of(new RequiredDocumentStatus(DocumentType.PASSPORT, true,
                                null, "passport.pdf", "Valid.")), List.of()));
    }

    @Test
    void theDeparturePlanIsEmptyBeforeItIsCreated() {
        TravelPlanResponse plan = service.departurePlan(USER, application.getId());

        assertThat(plan.departureDate()).isNull();
        assertThat(plan.tasks()).isEmpty();
        assertThat(plan.progressPercent()).isZero();
        assertThat(plan.documentsToCarry()).extracting(RequiredDocumentStatus::type)
                .containsExactly(DocumentType.PASSPORT);
    }

    @Test
    void departureTasksAreCountedBackFromTheDate() {
        LocalDate departure = TODAY.plusDays(100);

        TravelPlanResponse plan = saveDeparture(departure);

        assertThat(plan.departureDate()).isEqualTo(departure);
        assertThat(plan.tasks()).hasSize(11)
                .allMatch(task -> task.category() == TaskCategory.DEPARTURE)
                .isSortedAccordingTo((a, b) -> a.dueDate().compareTo(b.dueDate()));
        assertThat(due(TaskCategory.DEPARTURE, "Book your flight"))
                .isEqualTo(departure.minusDays(60));
        verify(reminderRepository, never()).deleteByTaskIdIn(any());
    }

    @Test
    void datesThatAlreadyPassedAreClampedToToday() {
        saveDeparture(TODAY.plusDays(5));

        assertThat(due(TaskCategory.DEPARTURE, "Book your flight")).isEqualTo(TODAY);
        assertThat(due(TaskCategory.DEPARTURE, "Check in and confirm your flight"))
                .isEqualTo(TODAY.plusDays(4));
    }

    @Test
    void savingAgainMovesTasksKeepsStatusAndDropsOldReminders() {
        saveDeparture(TODAY.plusDays(100));
        Task flight = task(TaskCategory.DEPARTURE, "Book your flight");
        flight.changeStatus(TaskStatus.DONE);

        TravelPlanResponse plan = saveDeparture(TODAY.plusDays(120));

        assertThat(plan.tasks()).hasSize(11);
        assertThat(plan.completedTaskCount()).isEqualTo(1);
        assertThat(flight.getDueDate()).isEqualTo(TODAY.plusDays(60));
        verify(reminderRepository).deleteByTaskIdIn(any());
    }

    @Test
    void aDepartureDateInThePastIsRejected() {
        assertThrows(ApiException.class, () -> saveDeparture(TODAY.minusDays(1)));
        assertThat(application.getTasks()).isEmpty();
    }

    @Test
    void travelTasksDoNotChangeApplicationProgress() {
        application.addTask(new Task(application, TaskCategory.APPLICATION, "Submit", null,
                TODAY, Priority.HIGH));
        application.getTasks().getFirst().markDone();

        saveDeparture(TODAY.plusDays(100));

        assertThat(application.calculateProgress()).isEqualTo(100);
        assertThat(application.getTimelineTasks()).hasSize(1);
    }

    @Test
    void regeneratingTheTimelineKeepsTheDeparturePlan() {
        saveDeparture(TODAY.plusDays(100));

        new TimelineService().generate(application);
        new TimelineService().generate(application);

        assertThat(application.getTasksIn(TaskCategory.DEPARTURE)).hasSize(11);
        assertThat(application.getTimelineTasks())
                .hasSize(TimelineService.GENERATED_TASK_COUNT);
    }

    @Test
    void arrivalTasksAreCountedForwardAndLeaveTheDeparturePlanAlone() {
        saveDeparture(TODAY.plusDays(100));
        LocalDate arrival = TODAY.plusDays(101);

        TravelPlanResponse plan = saveArrival(arrival);

        assertThat(plan.arrivalDate()).isEqualTo(arrival);
        assertThat(plan.tasks()).hasSize(10)
                .allMatch(task -> task.category() == TaskCategory.ARRIVAL);
        assertThat(plan.documentsToCarry()).isEmpty();
        assertThat(due(TaskCategory.ARRIVAL, "Open a bank account"))
                .isEqualTo(arrival.plusDays(7));
        assertThat(application.getTasksIn(TaskCategory.DEPARTURE)).hasSize(11);
        verify(reminderRepository, never()).deleteByTaskIdIn(any());
    }

    @Test
    void anArrivalPlanCanBeCreatedAfterLanding() {
        saveArrival(TODAY.minusDays(3));

        assertThat(due(TaskCategory.ARRIVAL, "Check in to your accommodation")).isEqualTo(TODAY);
        assertThat(due(TaskCategory.ARRIVAL, "Open a bank account")).isEqualTo(TODAY.plusDays(4));
    }

    @Test
    void theTwoDatesMustStayInOrder() {
        saveDeparture(TODAY.plusDays(100));

        assertThrows(ApiException.class, () -> saveArrival(TODAY.plusDays(99)));
        saveArrival(TODAY.plusDays(100));
        assertThrows(ApiException.class, () -> saveDeparture(TODAY.plusDays(101)));
        assertThat(application.getDepartureDate()).isEqualTo(TODAY.plusDays(100));
        assertThat(application.getArrivalDate()).isEqualTo(TODAY.plusDays(100));
    }

    @Test
    void anotherApplicantsApplicationIsNotFound() {
        assertThrows(ResourceNotFoundException.class,
                () -> service.arrivalPlan(UUID.randomUUID(), application.getId()));
        assertThrows(ResourceNotFoundException.class,
                () -> service.departurePlan(UUID.randomUUID(), application.getId()));
    }

    private TravelPlanResponse saveDeparture(LocalDate date) {
        return service.saveDeparturePlan(USER, application.getId(), date);
    }

    private TravelPlanResponse saveArrival(LocalDate date) {
        return service.saveArrivalPlan(USER, application.getId(), date);
    }

    private LocalDate due(TaskCategory category, String title) {
        return task(category, title).getDueDate();
    }

    private Task task(TaskCategory category, String title) {
        return application.getTasksIn(category).stream()
                .filter(task -> task.getTitle().equals(title)).findFirst().orElseThrow();
    }
}
