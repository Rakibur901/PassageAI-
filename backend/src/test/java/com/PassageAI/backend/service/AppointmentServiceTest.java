package com.PassageAI.backend.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.PassageAI.backend.dto.AppointmentResponse;
import com.PassageAI.backend.dto.CreateAppointmentRequest;
import com.PassageAI.backend.dto.PageResponse;
import com.PassageAI.backend.dto.UpdateAppointmentRequest;
import com.PassageAI.backend.entity.ApplicantProfile;
import com.PassageAI.backend.entity.Appointment;
import com.PassageAI.backend.entity.AppointmentStatus;
import com.PassageAI.backend.entity.AppointmentType;
import com.PassageAI.backend.entity.Application;
import com.PassageAI.backend.entity.DegreeLevel;
import com.PassageAI.backend.entity.Program;
import com.PassageAI.backend.entity.Role;
import com.PassageAI.backend.entity.University;
import com.PassageAI.backend.entity.Reminder;
import com.PassageAI.backend.entity.ReminderChannel;
import com.PassageAI.backend.entity.ReminderStatus;
import com.PassageAI.backend.entity.User;
import com.PassageAI.backend.exception.ApiException;
import com.PassageAI.backend.exception.ResourceNotFoundException;
import com.PassageAI.backend.repository.ApplicantProfileRepository;
import com.PassageAI.backend.repository.ApplicationRepository;
import com.PassageAI.backend.repository.AppointmentRepository;
import com.PassageAI.backend.repository.ReminderRepository;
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
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
class AppointmentServiceTest {

    private static final Instant NOW = Instant.parse("2026-12-13T08:00:00Z");
    private static final Clock CLOCK = Clock.fixed(NOW, ZoneOffset.UTC);
    /** 12 Jan 2027, 10:30 in Dhaka, which is 04:30 UTC. */
    private static final Instant FUTURE = Instant.parse("2027-01-12T04:30:00Z");
    private static final Instant PAST = Instant.parse("2026-12-01T09:00:00Z");

    @Mock
    private AppointmentRepository appointmentRepository;

    @Mock
    private ApplicationRepository applicationRepository;

    @Mock
    private ApplicantProfileRepository profileRepository;

    @Mock
    private ReminderRepository reminderRepository;

    private AppointmentService service() {
        return new AppointmentService(appointmentRepository, applicationRepository,
                profileRepository, reminderRepository, CLOCK, 24, "UTC");
    }

    @Test
    void scheduleSavesTheAppointmentAndOneReminderBeforeIt() {
        Fixture fixture = fixture();
        when(profileRepository.findByUserId(fixture.user.getId()))
                .thenReturn(Optional.of(fixture.profile));
        when(applicationRepository.findByIdAndProfileId(fixture.application.getId(),
                fixture.profile.getId())).thenReturn(Optional.of(fixture.application));
        when(appointmentRepository.save(any(Appointment.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        AppointmentResponse response = service().schedule(fixture.user.getId(),
                fixture.application.getId(), request(FUTURE, "Embassy slot"));

        assertThat(response.type()).isEqualTo(AppointmentType.EMBASSY);
        assertThat(response.title()).isEqualTo("Embassy slot");
        assertThat(response.status()).isEqualTo(AppointmentStatus.SCHEDULED);
        assertThat(response.scheduledAt()).isEqualTo(FUTURE);
        assertThat(response.reminderAt()).isEqualTo(FUTURE.minusSeconds(24 * 3600));
        assertThat(response.universityName()).isEqualTo("Test University");

        ArgumentCaptor<Reminder> captor = ArgumentCaptor.forClass(Reminder.class);
        verify(reminderRepository).save(captor.capture());
        Reminder reminder = captor.getValue();
        assertThat(reminder.getChannel()).isEqualTo(ReminderChannel.IN_APP);
        assertThat(reminder.getStatus()).isEqualTo(ReminderStatus.PENDING);
        assertThat(reminder.getUser()).isEqualTo(fixture.user);
        assertThat(reminder.getAppointment().getTitle()).isEqualTo("Embassy slot");
        assertThat(reminder.getTask()).isNull();
        assertThat(reminder.getRemindAt()).isEqualTo(FUTURE.minusSeconds(24 * 3600));
        assertThat(reminder.getMessage()).isEqualTo("Embassy slot on 12 Jan 2027, 04:30");
    }

    @Test
    void scheduleFallsBackToTheTypeTitleWhenTheTitleIsBlank() {
        Fixture fixture = fixture();
        when(profileRepository.findByUserId(fixture.user.getId()))
                .thenReturn(Optional.of(fixture.profile));
        when(applicationRepository.findByIdAndProfileId(fixture.application.getId(),
                fixture.profile.getId())).thenReturn(Optional.of(fixture.application));
        when(appointmentRepository.save(any(Appointment.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        AppointmentResponse response = service().schedule(fixture.user.getId(),
                fixture.application.getId(), request(FUTURE, "   "));

        assertThat(response.title()).isEqualTo("Embassy interview");
    }

    @Test
    void scheduleRejectsATimeInThePast() {
        Fixture fixture = fixture();
        when(profileRepository.findByUserId(fixture.user.getId()))
                .thenReturn(Optional.of(fixture.profile));
        when(applicationRepository.findByIdAndProfileId(fixture.application.getId(),
                fixture.profile.getId())).thenReturn(Optional.of(fixture.application));

        ApiException exception = assertThrows(ApiException.class,
                () -> service().schedule(fixture.user.getId(), fixture.application.getId(),
                        request(PAST, "Late")));

        assertThat(exception.getStatus()).isEqualTo(HttpStatus.BAD_REQUEST);
        verify(appointmentRepository, never()).save(any(Appointment.class));
        verifyNoInteractions(reminderRepository);
    }

    @Test
    void scheduleRejectsAnApplicationTheCallerDoesNotOwn() {
        Fixture fixture = fixture();
        UUID applicationId = UUID.randomUUID();
        when(profileRepository.findByUserId(fixture.user.getId()))
                .thenReturn(Optional.of(fixture.profile));
        when(applicationRepository.findByIdAndProfileId(applicationId,
                fixture.profile.getId())).thenReturn(Optional.empty());

        ResourceNotFoundException exception = assertThrows(ResourceNotFoundException.class,
                () -> service().schedule(fixture.user.getId(), applicationId,
                        request(FUTURE, "Embassy")));

        assertThat(exception.getMessage()).isEqualTo("Application not found");
        verifyNoInteractions(appointmentRepository);
    }

    @Test
    void listRejectsAnApplicationTheCallerDoesNotOwn() {
        Fixture fixture = fixture();
        UUID applicationId = UUID.randomUUID();
        when(profileRepository.findByUserId(fixture.user.getId()))
                .thenReturn(Optional.of(fixture.profile));
        when(applicationRepository.findByIdAndProfileId(applicationId,
                fixture.profile.getId())).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class,
                () -> service().list(fixture.user.getId(), applicationId, 0, 20));

        verifyNoInteractions(appointmentRepository);
    }

    @Test
    void listReturnsTheCallersAppointmentsOldestFirst() {
        Fixture fixture = fixture();
        Appointment appointment = appointment(fixture.application);
        when(profileRepository.findByUserId(fixture.user.getId()))
                .thenReturn(Optional.of(fixture.profile));
        when(applicationRepository.findByIdAndProfileId(fixture.application.getId(),
                fixture.profile.getId())).thenReturn(Optional.of(fixture.application));
        when(appointmentRepository.findByApplicationId(fixture.application.getId(),
                PageRequest.of(0, 20, Sort.by(Sort.Order.asc("scheduledAt")))))
                .thenReturn(new PageImpl<>(List.of(appointment)));

        PageResponse<AppointmentResponse> page = service().list(fixture.user.getId(),
                fixture.application.getId(), 0, 20);

        assertThat(page.content()).hasSize(1);
        assertThat(page.content().getFirst().id()).isEqualTo(appointment.getId());
    }

    @Test
    void detailRejectsAnAppointmentTheCallerDoesNotOwn() {
        UUID appointmentId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        when(appointmentRepository.findByIdAndApplicationProfileUserId(appointmentId, userId))
                .thenReturn(Optional.empty());

        ResourceNotFoundException exception = assertThrows(ResourceNotFoundException.class,
                () -> service().detail(userId, appointmentId));

        assertThat(exception.getMessage()).isEqualTo("Appointment not found");
    }

    @Test
    void updateChangesOnlyTheFieldsThatWereSent() {
        Fixture fixture = fixture();
        Appointment appointment = appointment(fixture.application);
        Reminder reminder = reminder(fixture.user, appointment);
        when(appointmentRepository.findByIdAndApplicationProfileUserId(appointment.getId(),
                fixture.user.getId())).thenReturn(Optional.of(appointment));
        when(reminderRepository.findFirstByAppointmentIdOrderByCreatedAtDesc(
                appointment.getId())).thenReturn(Optional.of(reminder));

        Instant moved = FUTURE.plusSeconds(3600);
        AppointmentResponse response = service().update(fixture.user.getId(),
                appointment.getId(),
                new UpdateAppointmentRequest(null, "Biometrics", "Gulshan", moved, null));

        assertThat(response.title()).isEqualTo("Biometrics");
        assertThat(response.location()).isEqualTo("Gulshan");
        assertThat(response.type()).isEqualTo(AppointmentType.EMBASSY);
        assertThat(response.scheduledAt()).isEqualTo(moved);
        assertThat(response.notes()).isEqualTo("Bring the passport");
        assertThat(reminder.getRemindAt()).isEqualTo(moved.minusSeconds(24 * 3600));
        assertThat(reminder.getStatus()).isEqualTo(ReminderStatus.PENDING);
        assertThat(reminder.getMessage()).isEqualTo("Biometrics on 12 Jan 2027, 05:30");
    }

    @Test
    void updateRejectsATimeInThePast() {
        Fixture fixture = fixture();
        Appointment appointment = appointment(fixture.application);
        when(appointmentRepository.findByIdAndApplicationProfileUserId(appointment.getId(),
                fixture.user.getId())).thenReturn(Optional.of(appointment));

        ApiException exception = assertThrows(ApiException.class,
                () -> service().update(fixture.user.getId(), appointment.getId(),
                        new UpdateAppointmentRequest(null, null, null, PAST, null)));

        assertThat(exception.getStatus()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(appointment.getScheduledAt()).isEqualTo(FUTURE);
        verifyNoInteractions(reminderRepository);
    }

    @Test
    void updateRejectsAnAppointmentThatIsNoLongerScheduled() {
        Fixture fixture = fixture();
        Appointment appointment = appointment(fixture.application);
        appointment.cancel();
        when(appointmentRepository.findByIdAndApplicationProfileUserId(appointment.getId(),
                fixture.user.getId())).thenReturn(Optional.of(appointment));

        ApiException exception = assertThrows(ApiException.class,
                () -> service().update(fixture.user.getId(), appointment.getId(),
                        new UpdateAppointmentRequest(null, "Again", null, null, null)));

        assertThat(exception.getStatus()).isEqualTo(HttpStatus.CONFLICT);
        assertThat(appointment.getTitle()).isEqualTo("Embassy interview");
    }

    @Test
    void cancellingDismissesTheReminder() {
        Fixture fixture = fixture();
        Appointment appointment = appointment(fixture.application);
        Reminder reminder = reminder(fixture.user, appointment);
        when(appointmentRepository.findByIdAndApplicationProfileUserId(appointment.getId(),
                fixture.user.getId())).thenReturn(Optional.of(appointment));
        when(reminderRepository.findFirstByAppointmentIdOrderByCreatedAtDesc(
                appointment.getId())).thenReturn(Optional.of(reminder));

        AppointmentResponse response = service().changeStatus(fixture.user.getId(),
                appointment.getId(), AppointmentStatus.CANCELLED);

        assertThat(response.status()).isEqualTo(AppointmentStatus.CANCELLED);
        assertThat(reminder.getStatus()).isEqualTo(ReminderStatus.DISMISSED);
    }

    @Test
    void completingDismissesTheReminder() {
        Fixture fixture = fixture();
        Appointment appointment = appointment(fixture.application);
        Reminder reminder = reminder(fixture.user, appointment);
        when(appointmentRepository.findByIdAndApplicationProfileUserId(appointment.getId(),
                fixture.user.getId())).thenReturn(Optional.of(appointment));
        when(reminderRepository.findFirstByAppointmentIdOrderByCreatedAtDesc(
                appointment.getId())).thenReturn(Optional.of(reminder));

        service().changeStatus(fixture.user.getId(), appointment.getId(),
                AppointmentStatus.COMPLETED);

        assertThat(appointment.getStatus()).isEqualTo(AppointmentStatus.COMPLETED);
        assertThat(reminder.getStatus()).isEqualTo(ReminderStatus.DISMISSED);
    }

    @Test
    void aTerminalAppointmentCannotChangeStatusAgain() {
        Fixture fixture = fixture();
        Appointment appointment = appointment(fixture.application);
        appointment.complete();
        when(appointmentRepository.findByIdAndApplicationProfileUserId(appointment.getId(),
                fixture.user.getId())).thenReturn(Optional.of(appointment));

        ApiException exception = assertThrows(ApiException.class,
                () -> service().changeStatus(fixture.user.getId(), appointment.getId(),
                        AppointmentStatus.CANCELLED));

        assertThat(exception.getStatus()).isEqualTo(HttpStatus.CONFLICT);
        assertThat(appointment.getStatus()).isEqualTo(AppointmentStatus.COMPLETED);
        verifyNoInteractions(reminderRepository);
    }

    @Test
    void changingStatusToScheduledOrNullIsRejected() {
        UUID userId = UUID.randomUUID();
        UUID appointmentId = UUID.randomUUID();

        ApiException scheduled = assertThrows(ApiException.class,
                () -> service().changeStatus(userId, appointmentId,
                        AppointmentStatus.SCHEDULED));
        ApiException missing = assertThrows(ApiException.class,
                () -> service().changeStatus(userId, appointmentId, null));

        assertThat(scheduled.getStatus()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(missing.getStatus()).isEqualTo(HttpStatus.BAD_REQUEST);
        verifyNoInteractions(appointmentRepository);
    }

    // ---- helpers ---------------------------------------------------------

    private static CreateAppointmentRequest request(Instant when, String title) {
        return new CreateAppointmentRequest(AppointmentType.EMBASSY, title, "Dhaka", when,
                "Bring the passport");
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
                "Fall 2027", LocalDate.of(2027, 3, 1));
        ReflectionTestUtils.setField(program, "id", UUID.randomUUID());

        Application application = new Application(profile, university, program, "Fall 2027");
        ReflectionTestUtils.setField(application, "id", UUID.randomUUID());

        return new Fixture(user, profile, application);
    }

    private static Appointment appointment(Application application) {
        Appointment appointment = new Appointment(application, AppointmentType.EMBASSY,
                "Embassy interview", "Dhaka", FUTURE, "Bring the passport");
        ReflectionTestUtils.setField(appointment, "id", UUID.randomUUID());
        return appointment;
    }

    private static Reminder reminder(User user, Appointment appointment) {
        Reminder reminder = new Reminder(user, appointment, "Embassy interview on 12 Jan 2027",
                FUTURE.minusSeconds(24 * 3600), ReminderChannel.IN_APP);
        ReflectionTestUtils.setField(reminder, "id", UUID.randomUUID());
        return reminder;
    }

    private record Fixture(User user, ApplicantProfile profile, Application application) {
    }
}
