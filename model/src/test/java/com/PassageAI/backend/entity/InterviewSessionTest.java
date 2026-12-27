package com.PassageAI.backend.entity;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;

/** F15: interview messages get sequential numbers and the session closes once. */
class InterviewSessionTest {

    private static final Instant STARTED = Instant.parse("2026-12-27T09:00:00Z");

    @Test
    void aNewSessionStartsInProgressAtTheGivenTime() {
        InterviewSession session = new InterviewSession(application(), STARTED);

        assertThat(session.getStatus()).isEqualTo(InterviewStatus.IN_PROGRESS);
        assertThat(session.getStartedAt()).isEqualTo(STARTED);
        assertThat(session.getEndedAt()).isNull();
        assertThat(session.getOverallScore()).isNull();
        assertThat(session.getFeedback()).isNull();
        assertThat(session.getMessages()).isEmpty();
        assertThat(session.isCompleted()).isFalse();
    }

    @Test
    void addMessageAssignsSequentialNumbersAndAttachesToTheSession() {
        InterviewSession session = new InterviewSession(application(), STARTED);

        InterviewMessage first = session.addMessage(Speaker.INTERVIEWER, "Why this course?");
        InterviewMessage second = session.addMessage(Speaker.APPLICANT, "Because of the labs.");
        InterviewMessage third = session.addMessage(Speaker.INTERVIEWER, "How will you fund it?");

        assertThat(session.getMessages()).containsExactly(first, second, third);
        assertThat(first.getSequence()).isZero();
        assertThat(second.getSequence()).isEqualTo(1);
        assertThat(third.getSequence()).isEqualTo(2);
        assertThat(first.getSession()).isSameAs(session);
        assertThat(second.getSpeaker()).isEqualTo(Speaker.APPLICANT);
        assertThat(second.getContent()).isEqualTo("Because of the labs.");
        assertThat(second.getFeedback()).isNull();
    }

    @Test
    void finishMarksTheSessionCompletedWithScoreFeedbackAndEndTime() {
        InterviewSession session = new InterviewSession(application(), STARTED);
        Instant endedAt = Instant.parse("2026-12-27T09:20:00Z");

        session.finish(78, "Clear answers.", endedAt);

        assertThat(session.getStatus()).isEqualTo(InterviewStatus.COMPLETED);
        assertThat(session.isCompleted()).isTrue();
        assertThat(session.getOverallScore()).isEqualTo(78);
        assertThat(session.getFeedback()).isEqualTo("Clear answers.");
        assertThat(session.getEndedAt()).isEqualTo(endedAt);
    }

    private static Application application() {
        User user = new User("applicant@example.com", "hash", Role.APPLICANT);
        ApplicantProfile profile = new ApplicantProfile(user, "Test Applicant");
        University university = new University("King's College London", "United Kingdom",
                "London", null, 10, null, true);
        Program program = new Program(university, "MSc Computer Science",
                DegreeLevel.MASTER, "Computer Science", 12,
                new BigDecimal("24000.00"), "GBP", null, null, "Fall 2027",
                LocalDate.of(2027, 3, 1));
        return new Application(profile, university, program, "Fall 2027");
    }
}
