package com.PassageAI.backend.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.PassageAI.backend.dto.PageResponse;
import com.PassageAI.backend.dto.ReminderResponse;
import com.PassageAI.backend.entity.ApplicantProfile;
import com.PassageAI.backend.entity.Application;
import com.PassageAI.backend.entity.DegreeLevel;
import com.PassageAI.backend.entity.Priority;
import com.PassageAI.backend.entity.Program;
import com.PassageAI.backend.entity.Reminder;
import com.PassageAI.backend.entity.ReminderChannel;
import com.PassageAI.backend.entity.ReminderStatus;
import com.PassageAI.backend.entity.Role;
import com.PassageAI.backend.entity.Task;
import com.PassageAI.backend.entity.TaskCategory;
import com.PassageAI.backend.entity.University;
import com.PassageAI.backend.entity.User;
import com.PassageAI.backend.exception.ResourceNotFoundException;
import com.PassageAI.backend.repository.ReminderRepository;
import com.PassageAI.backend.repository.TaskRepository;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
class ReminderServiceTest {

    private static final Instant NOW = Instant.parse("2026-01-01T08:00:00Z");
    private static final Clock CLOCK = Clock.fixed(NOW, ZoneOffset.UTC);

    @Mock
    private ReminderRepository reminderRepository;

    @Mock
    private TaskRepository taskRepository;

    private ReminderService service() {
        return new ReminderService(reminderRepository, taskRepository, CLOCK, 7, 3);
    }

    @Test
    void createDueRemindersBuildsOneReminderPerUpcomingTask() {
        Fixture fixture = fixture();
        when(taskRepository.findUnfinishedDueBy(LocalDate.of(2026, 1, 8)))
                .thenReturn(List.of(fixture.task));
        when(reminderRepository.existsByTaskIdAndRemindAt(fixture.task.getId(),
                Instant.parse("2026-01-02T09:00:00Z"))).thenReturn(false);

        int created = service().createDueReminders();

        assertThat(created).isEqualTo(1);
        ArgumentCaptor<Reminder> captor = ArgumentCaptor.forClass(Reminder.class);
        verify(reminderRepository).save(captor.capture());
        Reminder saved = captor.getValue();
        assertThat(saved.getUser()).isEqualTo(fixture.user);
        assertThat(saved.getTask()).isEqualTo(fixture.task);
        assertThat(saved.getStatus()).isEqualTo(ReminderStatus.PENDING);
        assertThat(saved.getChannel()).isEqualTo(ReminderChannel.IN_APP);
        assertThat(saved.getRemindAt()).isEqualTo(Instant.parse("2026-01-02T09:00:00Z"));
        assertThat(saved.getMessage()).contains("Submit application");
        assertThat(saved.getMessage()).contains("5 Jan 2026");
    }

    @Test
    void createDueRemindersSkipsATaskThatAlreadyHasItsReminder() {
        Fixture fixture = fixture();
        when(taskRepository.findUnfinishedDueBy(LocalDate.of(2026, 1, 8)))
                .thenReturn(List.of(fixture.task));
        when(reminderRepository.existsByTaskIdAndRemindAt(eq(fixture.task.getId()), any()))
                .thenReturn(true);

        int created = service().createDueReminders();

        assertThat(created).isZero();
        verify(reminderRepository, never()).save(any());
    }

    @Test
    void createDueRemindersDoesNothingWhenThereAreNoUpcomingTasks() {
        when(taskRepository.findUnfinishedDueBy(LocalDate.of(2026, 1, 8)))
                .thenReturn(List.of());

        assertThat(service().createDueReminders()).isZero();
        verify(reminderRepository, never()).save(any());
    }

    @Test
    void dispatchMarksDuePendingRemindersSent() {
        Fixture fixture = fixture();
        Reminder due = new Reminder(fixture.user, fixture.task, "Due now",
                Instant.parse("2025-12-31T09:00:00Z"), ReminderChannel.IN_APP);
        Reminder future = new Reminder(fixture.user, fixture.task, "Later",
                Instant.parse("2026-02-01T09:00:00Z"), ReminderChannel.IN_APP);
        when(reminderRepository.findByStatusAndRemindAtLessThanEqual(ReminderStatus.PENDING,
                NOW)).thenReturn(List.of(due));

        int sent = service().dispatchDueReminders();

        assertThat(sent).isEqualTo(1);
        assertThat(due.getStatus()).isEqualTo(ReminderStatus.SENT);
        assertThat(due.getSentAt()).isNotNull();
        assertThat(future.getStatus()).isEqualTo(ReminderStatus.PENDING);
    }

    @Test
    void dispatchDoesNothingWhenNoReminderIsDue() {
        when(reminderRepository.findByStatusAndRemindAtLessThanEqual(ReminderStatus.PENDING,
                NOW)).thenReturn(List.of());

        assertThat(service().dispatchDueReminders()).isZero();
    }

    @Test
    void listHidesDismissedRemindersByDefault() {
        Fixture fixture = fixture();
        Reminder reminder = reminder(fixture, ReminderStatus.SENT);
        Pageable pageable = PageRequest.of(0, 20,
                org.springframework.data.domain.Sort.by(
                        org.springframework.data.domain.Sort.Order.desc("remindAt")));
        when(reminderRepository.findByUserIdAndStatusNot(fixture.user.getId(),
                ReminderStatus.DISMISSED, pageable))
                .thenReturn(new PageImpl<>(List.of(reminder), pageable, 1));

        PageResponse<ReminderResponse> page = service()
                .list(fixture.user.getId(), null, 0, 20);

        assertThat(page.totalItems()).isEqualTo(1);
        assertThat(page.content()).hasSize(1);
        ReminderResponse response = page.content().getFirst();
        assertThat(response.taskId()).isEqualTo(fixture.task.getId());
        assertThat(response.taskTitle()).isEqualTo("Submit application");
        assertThat(response.status()).isEqualTo(ReminderStatus.SENT);
        assertThat(response.channel()).isEqualTo(ReminderChannel.IN_APP);
    }

    @Test
    void listFiltersByStatusWhenOneIsGiven() {
        Fixture fixture = fixture();
        Reminder reminder = reminder(fixture, ReminderStatus.PENDING);
        Pageable pageable = PageRequest.of(1, 5,
                org.springframework.data.domain.Sort.by(
                        org.springframework.data.domain.Sort.Order.desc("remindAt")));
        when(reminderRepository.findByUserIdAndStatus(fixture.user.getId(),
                ReminderStatus.PENDING, pageable))
                .thenReturn(new PageImpl<>(List.of(reminder), pageable, 1));

        PageResponse<ReminderResponse> page = service()
                .list(fixture.user.getId(), ReminderStatus.PENDING, 1, 5);

        assertThat(page.content()).hasSize(1);
        assertThat(page.content().getFirst().status()).isEqualTo(ReminderStatus.PENDING);
    }

    @Test
    void dismissMarksTheCallersReminderDismissed() {
        Fixture fixture = fixture();
        Reminder reminder = reminder(fixture, ReminderStatus.SENT);
        when(reminderRepository.findByIdAndUserId(reminder.getId(), fixture.user.getId()))
                .thenReturn(Optional.of(reminder));

        service().dismiss(fixture.user.getId(), reminder.getId());

        assertThat(reminder.getStatus()).isEqualTo(ReminderStatus.DISMISSED);
    }

    @Test
    void dismissHidesAnotherApplicantsReminder() {
        Fixture fixture = fixture();
        UUID reminderId = UUID.randomUUID();
        when(reminderRepository.findByIdAndUserId(reminderId, fixture.user.getId()))
                .thenReturn(Optional.empty());

        ResourceNotFoundException exception = assertThrows(ResourceNotFoundException.class,
                () -> service().dismiss(fixture.user.getId(), reminderId));

        assertThat(exception.getMessage()).isEqualTo("Reminder not found");
    }

    private static Reminder reminder(Fixture fixture, ReminderStatus status) {
        Reminder reminder = new Reminder(fixture.user, fixture.task,
                "\"Submit application\" is due on 5 Jan 2026",
                Instant.parse("2026-01-02T09:00:00Z"), ReminderChannel.IN_APP);
        ReflectionTestUtils.setField(reminder, "id", UUID.randomUUID());
        if (status == ReminderStatus.SENT) {
            reminder.markSent();
        }
        return reminder;
    }

    private static Fixture fixture() {
        User user = new User("applicant@example.com", "hash", Role.APPLICANT);
        ReflectionTestUtils.setField(user, "id", UUID.randomUUID());
        ApplicantProfile profile = new ApplicantProfile(user, "Test Applicant");
        ReflectionTestUtils.setField(profile, "id", UUID.randomUUID());
        University university = new University("Test University", "United Kingdom", "London",
                null, 10, null, true);
        ReflectionTestUtils.setField(university, "id", UUID.randomUUID());
        Program program = new Program(university, "MSc Computer Science", DegreeLevel.MASTER,
                "Computer Science", 12, new BigDecimal("24000.00"), "GBP", null, null,
                "Fall 2027", LocalDate.of(2026, 6, 1));
        ReflectionTestUtils.setField(program, "id", UUID.randomUUID());
        Application application = new Application(profile, university, program, "Fall 2027");
        ReflectionTestUtils.setField(application, "id", UUID.randomUUID());
        Task task = new Task(application, TaskCategory.APPLICATION, "Submit application",
                "Send the form", LocalDate.of(2026, 1, 5), Priority.HIGH);
        ReflectionTestUtils.setField(task, "id", UUID.randomUUID());
        return new Fixture(user, application, task);
    }

    private record Fixture(User user, Application application, Task task) {
    }
}
