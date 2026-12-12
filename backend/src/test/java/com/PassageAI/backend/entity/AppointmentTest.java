package com.PassageAI.backend.entity;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import org.junit.jupiter.api.Test;

/** F17: an appointment is only editable while it is still scheduled. */
class AppointmentTest {

    private static final Instant SCHEDULED_AT = Instant.parse("2027-01-12T04:30:00Z");

    @Test
    void aNewAppointmentStartsScheduled() {
        Appointment appointment = appointment();

        assertThat(appointment.getStatus()).isEqualTo(AppointmentStatus.SCHEDULED);
        assertThat(appointment.isScheduled()).isTrue();
        assertThat(appointment.isTerminal()).isFalse();
    }

    @Test
    void reschedulingMovesTheTimeOnce() {
        Appointment appointment = appointment();
        Instant later = SCHEDULED_AT.plusSeconds(3600);

        assertThat(appointment.reschedule(later)).isTrue();
        assertThat(appointment.getScheduledAt()).isEqualTo(later);
        assertThat(appointment.reschedule(later)).isFalse();
    }

    @Test
    void aTerminalAppointmentCannotBeRescheduled() {
        Appointment appointment = appointment();
        appointment.cancel();

        assertThat(appointment.reschedule(SCHEDULED_AT.plusSeconds(60))).isFalse();
        assertThat(appointment.getScheduledAt()).isEqualTo(SCHEDULED_AT);
    }

    @Test
    void updateDetailsIgnoresNullOrBlankValuesAndClearsLocation() {
        Appointment appointment = appointment();

        appointment.updateDetails(null, "University interview", "  ", null);

        assertThat(appointment.getType()).isEqualTo(AppointmentType.EMBASSY);
        assertThat(appointment.getTitle()).isEqualTo("University interview");
        assertThat(appointment.getLocation()).isNull();
        assertThat(appointment.getNotes()).isEqualTo("Bring the passport");
    }

    @Test
    void completeAndCancelAreTerminal() {
        Appointment completed = appointment();
        completed.complete();
        Appointment cancelled = appointment();
        cancelled.cancel();

        assertThat(completed.getStatus()).isEqualTo(AppointmentStatus.COMPLETED);
        assertThat(completed.isTerminal()).isTrue();
        assertThat(cancelled.getStatus()).isEqualTo(AppointmentStatus.CANCELLED);
        assertThat(cancelled.isTerminal()).isTrue();
    }

    private static Appointment appointment() {
        return new Appointment(null, AppointmentType.EMBASSY, "Embassy interview", "Dhaka",
                SCHEDULED_AT, "Bring the passport");
    }
}
