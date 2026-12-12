package com.PassageAI.backend.service;

import com.PassageAI.backend.dto.AppointmentResponse;
import com.PassageAI.backend.dto.CreateAppointmentRequest;
import com.PassageAI.backend.dto.PageResponse;
import com.PassageAI.backend.dto.UpdateAppointmentRequest;
import com.PassageAI.backend.entity.ApplicantProfile;
import com.PassageAI.backend.entity.Appointment;
import com.PassageAI.backend.entity.AppointmentStatus;
import com.PassageAI.backend.entity.AppointmentType;
import com.PassageAI.backend.entity.Application;
import com.PassageAI.backend.entity.Reminder;
import com.PassageAI.backend.entity.ReminderChannel;
import com.PassageAI.backend.entity.ReminderStatus;
import com.PassageAI.backend.exception.ApiException;
import com.PassageAI.backend.exception.ResourceNotFoundException;
import com.PassageAI.backend.repository.ApplicantProfileRepository;
import com.PassageAI.backend.repository.ApplicationRepository;
import com.PassageAI.backend.repository.AppointmentRepository;
import com.PassageAI.backend.repository.ReminderRepository;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Appointments for the caller's applications (F17). Ownership is always resolved
 * through the caller's profile, never an id from the request. Each scheduled
 * appointment owns one in-app reminder, created, moved and dismissed here so the
 * reminder rules live in a single place.
 */
@Service
public class AppointmentService {

    private static final DateTimeFormatter MESSAGE_TIME =
            DateTimeFormatter.ofPattern("d MMM yyyy, HH:mm", Locale.ENGLISH);

    private final AppointmentRepository appointmentRepository;
    private final ApplicationRepository applicationRepository;
    private final ApplicantProfileRepository profileRepository;
    private final ReminderRepository reminderRepository;
    private final Clock clock;
    private final Duration reminderLead;
    private final ZoneId zone;

    public AppointmentService(AppointmentRepository appointmentRepository,
                              ApplicationRepository applicationRepository,
                              ApplicantProfileRepository profileRepository,
                              ReminderRepository reminderRepository,
                              Clock clock,
                              @Value("${app.appointments.reminder-lead-hours:24}")
                              long reminderLeadHours,
                              @Value("${app.appointments.zone:Asia/Dhaka}") String zone) {
        this.appointmentRepository = appointmentRepository;
        this.applicationRepository = applicationRepository;
        this.profileRepository = profileRepository;
        this.reminderRepository = reminderRepository;
        this.clock = clock;
        this.reminderLead = Duration.ofHours(reminderLeadHours);
        this.zone = ZoneId.of(zone);
    }

    @Transactional
    public AppointmentResponse schedule(UUID userId, UUID applicationId,
                                        CreateAppointmentRequest request) {
        Application application = requireOwnedApplication(userId, applicationId);
        requireFuture(request.scheduledAt());

        Appointment appointment = new Appointment(
                application,
                request.type(),
                titleOrDefault(request.title(), request.type()),
                blankToNull(request.location()),
                request.scheduledAt(),
                blankToNull(request.notes()));
        Appointment saved = appointmentRepository.save(appointment);
        createReminder(saved);
        return respond(saved);
    }

    @Transactional(readOnly = true)
    public PageResponse<AppointmentResponse> list(UUID userId, UUID applicationId,
                                                  int page, int size) {
        requireOwnedApplication(userId, applicationId);
        Pageable pageable = PageRequest.of(page, size,
                Sort.by(Sort.Order.asc("scheduledAt")));
        Page<Appointment> appointments = appointmentRepository
                .findByApplicationId(applicationId, pageable);
        return PageResponse.from(appointments.map(this::respond));
    }

    @Transactional(readOnly = true)
    public AppointmentResponse detail(UUID userId, UUID appointmentId) {
        return respond(requireOwnedAppointment(userId, appointmentId));
    }

    @Transactional
    public AppointmentResponse update(UUID userId, UUID appointmentId,
                                      UpdateAppointmentRequest request) {
        Appointment appointment = requireOwnedAppointment(userId, appointmentId);
        if (appointment.isTerminal()) {
            throw new ApiException(HttpStatus.CONFLICT,
                    "Only a scheduled appointment can be changed");
        }
        if (request.scheduledAt() != null) {
            requireFuture(request.scheduledAt());
        }

        appointment.updateDetails(request.type(), request.title(),
                request.location(), request.notes());
        if (request.scheduledAt() != null
                && appointment.reschedule(request.scheduledAt())) {
            refreshReminder(appointment);
        }
        return respond(appointment);
    }

    @Transactional
    public AppointmentResponse changeStatus(UUID userId, UUID appointmentId,
                                            AppointmentStatus status) {
        if (status == null || status == AppointmentStatus.SCHEDULED) {
            throw new ApiException(HttpStatus.BAD_REQUEST,
                    "Status must be COMPLETED or CANCELLED");
        }
        Appointment appointment = requireOwnedAppointment(userId, appointmentId);
        if (appointment.isTerminal()) {
            throw new ApiException(HttpStatus.CONFLICT,
                    "This appointment is already " + appointment.getStatus().name()
                            .toLowerCase(Locale.ENGLISH));
        }

        if (status == AppointmentStatus.COMPLETED) {
            appointment.complete();
        } else {
            appointment.cancel();
        }
        dismissReminder(appointment);
        return respond(appointment);
    }

    private Application requireOwnedApplication(UUID userId, UUID applicationId) {
        ApplicantProfile profile = profileRepository.findByUserId(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Application not found"));
        return applicationRepository.findByIdAndProfileId(applicationId, profile.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Application not found"));
    }

    private Appointment requireOwnedAppointment(UUID userId, UUID appointmentId) {
        return appointmentRepository
                .findByIdAndApplicationProfileUserId(appointmentId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Appointment not found"));
    }

    private void requireFuture(Instant scheduledAt) {
        if (!scheduledAt.isAfter(Instant.now(clock))) {
            throw new ApiException(HttpStatus.BAD_REQUEST,
                    "Appointment time must be in the future");
        }
    }

    private AppointmentResponse respond(Appointment appointment) {
        return AppointmentResponse.from(appointment,
                reminderInstant(appointment.getScheduledAt()));
    }

    private void createReminder(Appointment appointment) {
        Reminder reminder = new Reminder(
                appointment.getApplication().getProfile().getUser(),
                appointment,
                messageFor(appointment),
                reminderInstant(appointment.getScheduledAt()),
                ReminderChannel.IN_APP);
        reminderRepository.save(reminder);
    }

    /** Moves the existing reminder instead of adding a second one. */
    private void refreshReminder(Appointment appointment) {
        String message = messageFor(appointment);
        Instant remindAt = reminderInstant(appointment.getScheduledAt());
        reminderRepository.findFirstByAppointmentIdOrderByCreatedAtDesc(appointment.getId())
                .ifPresentOrElse(
                        reminder -> reminder.reschedule(message, remindAt),
                        () -> createReminder(appointment));
    }

    private void dismissReminder(Appointment appointment) {
        reminderRepository.findFirstByAppointmentIdOrderByCreatedAtDesc(appointment.getId())
                .filter(reminder -> reminder.getStatus() != ReminderStatus.DISMISSED)
                .ifPresent(Reminder::dismiss);
    }

    private Instant reminderInstant(Instant scheduledAt) {
        return scheduledAt.minus(reminderLead);
    }

    private String messageFor(Appointment appointment) {
        return "%s on %s".formatted(appointment.getTitle(),
                MESSAGE_TIME.format(appointment.getScheduledAt().atZone(zone)));
    }

    private static String titleOrDefault(String title, AppointmentType type) {
        return title == null || title.isBlank() ? type.defaultTitle() : title;
    }

    private static String blankToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
