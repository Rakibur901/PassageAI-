package com.PassageAI.backend.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.PassageAI.backend.dto.AiInterviewFeedbackResponse;
import com.PassageAI.backend.dto.AiInterviewMessage;
import com.PassageAI.backend.dto.AiInterviewRequest;
import com.PassageAI.backend.dto.InterviewAnswerRequest;
import com.PassageAI.backend.dto.InterviewMessageResponse;
import com.PassageAI.backend.dto.InterviewSessionResponse;
import com.PassageAI.backend.dto.InterviewSessionSummaryResponse;
import com.PassageAI.backend.dto.PageResponse;
import com.PassageAI.backend.entity.ApplicantProfile;
import com.PassageAI.backend.entity.Application;
import com.PassageAI.backend.entity.DegreeLevel;
import com.PassageAI.backend.entity.InterviewSession;
import com.PassageAI.backend.entity.InterviewStatus;
import com.PassageAI.backend.entity.Program;
import com.PassageAI.backend.entity.RiskFactor;
import com.PassageAI.backend.entity.RiskLevel;
import com.PassageAI.backend.entity.Role;
import com.PassageAI.backend.entity.Speaker;
import com.PassageAI.backend.entity.University;
import com.PassageAI.backend.entity.User;
import com.PassageAI.backend.entity.VisaRiskAssessment;
import com.PassageAI.backend.exception.ApiException;
import com.PassageAI.backend.exception.ResourceNotFoundException;
import com.PassageAI.backend.repository.ApplicantProfileRepository;
import com.PassageAI.backend.repository.ApplicationRepository;
import com.PassageAI.backend.repository.InterviewSessionRepository;
import com.PassageAI.backend.repository.VisaRiskAssessmentRepository;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.transaction.support.TransactionOperations;

@ExtendWith(MockitoExtension.class)
class InterviewServiceTest {

    private static final Clock CLOCK =
            Clock.fixed(Instant.parse("2026-12-27T10:00:00Z"), ZoneOffset.UTC);
    private static final Instant NOW = Instant.parse("2026-12-27T10:00:00Z");

    @Mock
    private InterviewSessionRepository sessionRepository;

    @Mock
    private ApplicationRepository applicationRepository;

    @Mock
    private ApplicantProfileRepository profileRepository;

    @Mock
    private VisaRiskAssessmentRepository assessmentRepository;

    @Mock
    private AiClientService aiClientService;

    private InterviewService service() {
        return new InterviewService(sessionRepository, applicationRepository,
                profileRepository, assessmentRepository, aiClientService,
                TransactionOperations.withoutTransaction(), CLOCK);
    }

    // ---- start ------------------------------------------------------------

    @Test
    void startCreatesAnInProgressSessionWithFirstQuestionAndRiskContext() {
        Fixture fixture = fixture();
        stubOwnedApplication(fixture);
        VisaRiskAssessment assessment = new VisaRiskAssessment(
                fixture.application(), 60, RiskLevel.HIGH,
                List.of(new RiskFactor("FUNDS", "Funding gap remains.", RiskLevel.HIGH)),
                "Show proof of funds.",
                Instant.parse("2026-12-26T08:00:00Z"));
        when(assessmentRepository.findFirstByApplicationIdOrderByAssessedAtDesc(
                fixture.application().getId())).thenReturn(Optional.of(assessment));
        when(aiClientService.nextQuestion(any(AiInterviewRequest.class)))
                .thenReturn("Why this university?");
        stubSave();

        InterviewSessionResponse response = service().start(
                fixture.user().getId(), fixture.application().getId());

        assertThat(response.status()).isEqualTo(InterviewStatus.IN_PROGRESS);
        assertThat(response.startedAt()).isEqualTo(NOW);
        assertThat(response.endedAt()).isNull();
        assertThat(response.overallScore()).isNull();
        assertThat(response.feedback()).isNull();
        assertThat(response.universityName()).isEqualTo("King's College London");
        assertThat(response.programName()).isEqualTo("MSc Computer Science");
        assertThat(response.targetIntake()).isEqualTo("Fall 2027");
        assertThat(response.messages()).singleElement().satisfies(message -> {
            assertThat(message.sequence()).isZero();
            assertThat(message.speaker()).isEqualTo(Speaker.INTERVIEWER);
            assertThat(message.content()).isEqualTo("Why this university?");
        });

        ArgumentCaptor<AiInterviewRequest> captor =
                ArgumentCaptor.forClass(AiInterviewRequest.class);
        verify(aiClientService).nextQuestion(captor.capture());
        AiInterviewRequest aiRequest = captor.getValue();
        assertThat(aiRequest.messages()).isEmpty();
        assertThat(aiRequest.visaContext())
                .containsEntry("destinationCountry", "United Kingdom")
                .containsEntry("universityName", "King's College London")
                .containsEntry("programName", "MSc Computer Science")
                .containsEntry("targetIntake", "Fall 2027")
                .containsEntry("riskLevel", "HIGH")
                .containsEntry("riskRecommendations", "Show proof of funds.");
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> factors =
                (List<Map<String, Object>>) aiRequest.visaContext().get("riskFactors");
        assertThat(factors).singleElement().satisfies(factor -> {
            assertThat(factor)
                    .containsEntry("category", "FUNDS")
                    .containsEntry("description", "Funding gap remains.")
                    .containsEntry("severity", "HIGH");
        });

        ArgumentCaptor<InterviewSession> savedCaptor =
                ArgumentCaptor.forClass(InterviewSession.class);
        verify(sessionRepository).save(savedCaptor.capture());
        InterviewSession saved = savedCaptor.getValue();
        assertThat(saved.getStatus()).isEqualTo(InterviewStatus.IN_PROGRESS);
        assertThat(saved.getStartedAt()).isEqualTo(NOW);
        assertThat(saved.getId()).isNotNull();
        assertThat(saved.getMessages()).singleElement().satisfies(message -> {
            assertThat(message.getSequence()).isZero();
            assertThat(message.getSpeaker()).isEqualTo(Speaker.INTERVIEWER);
            assertThat(message.getContent()).isEqualTo("Why this university?");
        });
    }

    @Test
    void startWithoutARiskAssessmentSendsNullRiskFields() {
        Fixture fixture = fixture();
        stubOwnedApplication(fixture);
        when(assessmentRepository.findFirstByApplicationIdOrderByAssessedAtDesc(
                fixture.application().getId())).thenReturn(Optional.empty());
        when(aiClientService.nextQuestion(any(AiInterviewRequest.class)))
                .thenReturn("Why this university?");
        stubSave();

        service().start(fixture.user().getId(), fixture.application().getId());

        ArgumentCaptor<AiInterviewRequest> captor =
                ArgumentCaptor.forClass(AiInterviewRequest.class);
        verify(aiClientService).nextQuestion(captor.capture());
        assertThat(captor.getValue().visaContext())
                .containsEntry("universityName", "King's College London")
                .containsEntry("riskLevel", null)
                .containsEntry("riskRecommendations", null)
                .containsEntry("riskFactors", null);
    }

    @Test
    void startForAnotherApplicantsApplicationIsNotFound() {
        Fixture fixture = fixture();
        UUID applicationId = UUID.randomUUID();
        when(profileRepository.findByUserId(fixture.user().getId()))
                .thenReturn(Optional.of(fixture.profile()));
        when(applicationRepository.findByIdAndProfileId(
                applicationId, fixture.profile().getId()))
                .thenReturn(Optional.empty());

        ResourceNotFoundException exception = assertThrows(
                ResourceNotFoundException.class,
                () -> service().start(fixture.user().getId(), applicationId));

        assertThat(exception.getMessage()).isEqualTo("Application not found");
        verifyNoInteractions(sessionRepository, assessmentRepository, aiClientService);
    }

    @Test
    void startWithoutAProfileIsNotFound() {
        UUID userId = UUID.randomUUID();
        when(profileRepository.findByUserId(userId)).thenReturn(Optional.empty());

        ResourceNotFoundException exception = assertThrows(
                ResourceNotFoundException.class,
                () -> service().start(userId, UUID.randomUUID()));

        assertThat(exception.getMessage()).isEqualTo("Application not found");
        verifyNoInteractions(applicationRepository, sessionRepository,
                assessmentRepository, aiClientService);
    }

    @Test
    void startWhenAiFailsSavesNothing() {
        Fixture fixture = fixture();
        stubOwnedApplication(fixture);
        when(assessmentRepository.findFirstByApplicationIdOrderByAssessedAtDesc(
                fixture.application().getId())).thenReturn(Optional.empty());
        when(aiClientService.nextQuestion(any(AiInterviewRequest.class)))
                .thenThrow(new ApiException(HttpStatus.SERVICE_UNAVAILABLE,
                        "The AI service is unavailable right now. Please try again."));

        ApiException exception = assertThrows(ApiException.class,
                () -> service().start(fixture.user().getId(), fixture.application().getId()));

        assertThat(exception.getStatus()).isEqualTo(HttpStatus.SERVICE_UNAVAILABLE);
        verify(sessionRepository, never()).save(any(InterviewSession.class));
    }

    // ---- answer -----------------------------------------------------------

    @Test
    void answerAppendsApplicantThenInterviewerAndSendsFullConversation() {
        Fixture fixture = fixture();
        InterviewSession session = newSession(fixture);
        session.addMessage(Speaker.INTERVIEWER, "Why this university?");
        UUID sessionId = session.getId();
        when(sessionRepository.findByIdAndApplicationProfileUserId(
                sessionId, fixture.user().getId())).thenReturn(Optional.of(session));
        when(aiClientService.nextQuestion(any(AiInterviewRequest.class)))
                .thenReturn("How will you fund your studies?");
        stubSave();

        InterviewSessionResponse response = service().answer(
                fixture.user().getId(), sessionId,
                new InterviewAnswerRequest("  Because of the research labs.  "));

        assertThat(response.status()).isEqualTo(InterviewStatus.IN_PROGRESS);
        assertThat(response.messages())
                .extracting(InterviewMessageResponse::sequence)
                .containsExactly(0, 1, 2);
        assertThat(response.messages())
                .extracting(InterviewMessageResponse::speaker)
                .containsExactly(Speaker.INTERVIEWER, Speaker.APPLICANT, Speaker.INTERVIEWER);
        assertThat(response.messages().get(0).content())
                .isEqualTo("Why this university?");
        assertThat(response.messages().get(1).content())
                .isEqualTo("Because of the research labs.");
        assertThat(response.messages().get(2).content())
                .isEqualTo("How will you fund your studies?");

        ArgumentCaptor<AiInterviewRequest> captor =
                ArgumentCaptor.forClass(AiInterviewRequest.class);
        verify(aiClientService).nextQuestion(captor.capture());
        assertThat(captor.getValue().messages()).containsExactly(
                new AiInterviewMessage("INTERVIEWER", "Why this university?"),
                new AiInterviewMessage("APPLICANT", "Because of the research labs."));
        assertThat(captor.getValue().visaContext())
                .containsEntry("universityName", "King's College London")
                .containsEntry("programName", "MSc Computer Science");
        verify(sessionRepository).save(session);
    }

    @Test
    void answerRejectsBlankContentWithBadRequest() {
        Fixture fixture = fixture();
        InterviewSession session = newSession(fixture);
        session.addMessage(Speaker.INTERVIEWER, "Why this university?");
        when(sessionRepository.findByIdAndApplicationProfileUserId(
                session.getId(), fixture.user().getId())).thenReturn(Optional.of(session));

        ApiException exception = assertThrows(ApiException.class,
                () -> service().answer(fixture.user().getId(), session.getId(),
                        new InterviewAnswerRequest("   ")));

        assertThat(exception.getStatus()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(exception.getMessage()).isEqualTo("Answer cannot be blank");
        verifyNoInteractions(aiClientService);
        verify(sessionRepository, never()).save(any(InterviewSession.class));
    }

    @Test
    void answerForAnotherApplicantsSessionIsNotFound() {
        UUID userId = UUID.randomUUID();
        UUID sessionId = UUID.randomUUID();
        when(sessionRepository.findByIdAndApplicationProfileUserId(sessionId, userId))
                .thenReturn(Optional.empty());

        ResourceNotFoundException exception = assertThrows(
                ResourceNotFoundException.class,
                () -> service().answer(userId, sessionId,
                        new InterviewAnswerRequest("My answer")));

        assertThat(exception.getMessage()).isEqualTo("Interview session not found");
        verifyNoInteractions(aiClientService);
    }

    @Test
    void answerOnACompletedSessionConflicts() {
        Fixture fixture = fixture();
        InterviewSession session = newSession(fixture);
        session.addMessage(Speaker.INTERVIEWER, "Why this university?");
        session.addMessage(Speaker.APPLICANT, "Because of the programme.");
        session.finish(80, "Good answers.", Instant.parse("2026-12-27T09:30:00Z"));
        when(sessionRepository.findByIdAndApplicationProfileUserId(
                session.getId(), fixture.user().getId())).thenReturn(Optional.of(session));

        ApiException exception = assertThrows(ApiException.class,
                () -> service().answer(fixture.user().getId(), session.getId(),
                        new InterviewAnswerRequest("Another answer")));

        assertThat(exception.getStatus()).isEqualTo(HttpStatus.CONFLICT);
        assertThat(exception.getMessage()).contains("already completed");
        verifyNoInteractions(aiClientService);
        verify(sessionRepository, never()).save(any(InterviewSession.class));
    }

    @Test
    void answerConflictsWhenAnotherRequestMovedTheConversationOn() {
        Fixture fixture = fixture();
        InterviewSession session = newSession(fixture);
        session.addMessage(Speaker.INTERVIEWER, "Why this university?");
        when(sessionRepository.findByIdAndApplicationProfileUserId(
                session.getId(), fixture.user().getId())).thenReturn(Optional.of(session));
        when(aiClientService.nextQuestion(any(AiInterviewRequest.class)))
                .thenAnswer(invocation -> {
                    session.addMessage(Speaker.APPLICANT, "Sent from another tab.");
                    return "How will you fund your studies?";
                });

        ApiException exception = assertThrows(ApiException.class,
                () -> service().answer(fixture.user().getId(), session.getId(),
                        new InterviewAnswerRequest("My answer")));

        assertThat(exception.getStatus()).isEqualTo(HttpStatus.CONFLICT);
        verify(sessionRepository, never()).save(any(InterviewSession.class));
    }

    // ---- finish -----------------------------------------------------------

    @Test
    void finishCallsFeedbackAndMarksTheSessionCompleted() {
        Fixture fixture = fixture();
        InterviewSession session = newSession(fixture);
        session.addMessage(Speaker.INTERVIEWER, "Why this university?");
        session.addMessage(Speaker.APPLICANT, "Strong programme and labs.");
        when(sessionRepository.findByIdAndApplicationProfileUserId(
                session.getId(), fixture.user().getId())).thenReturn(Optional.of(session));
        when(aiClientService.interviewFeedback(any(AiInterviewRequest.class)))
                .thenReturn(new AiInterviewFeedbackResponse(82, "Clear answers."));
        stubSave();

        InterviewSessionResponse response = service().finish(
                fixture.user().getId(), session.getId());

        assertThat(response.status()).isEqualTo(InterviewStatus.COMPLETED);
        assertThat(response.endedAt()).isEqualTo(NOW);
        assertThat(response.overallScore()).isEqualTo(82);
        assertThat(response.feedback()).isEqualTo("Clear answers.");
        assertThat(response.messages()).hasSize(2);

        ArgumentCaptor<AiInterviewRequest> captor =
                ArgumentCaptor.forClass(AiInterviewRequest.class);
        verify(aiClientService).interviewFeedback(captor.capture());
        assertThat(captor.getValue().messages()).containsExactly(
                new AiInterviewMessage("INTERVIEWER", "Why this university?"),
                new AiInterviewMessage("APPLICANT", "Strong programme and labs."));
        assertThat(captor.getValue().visaContext())
                .containsEntry("programName", "MSc Computer Science")
                .containsEntry("destinationCountry", "United Kingdom");
        verify(sessionRepository).save(session);
    }

    @Test
    void finishingACompletedSessionConflicts() {
        Fixture fixture = fixture();
        InterviewSession session = newSession(fixture);
        session.addMessage(Speaker.INTERVIEWER, "Why this university?");
        session.addMessage(Speaker.APPLICANT, "Because of the programme.");
        session.finish(80, "Good answers.", Instant.parse("2026-12-27T09:30:00Z"));
        when(sessionRepository.findByIdAndApplicationProfileUserId(
                session.getId(), fixture.user().getId())).thenReturn(Optional.of(session));

        ApiException exception = assertThrows(ApiException.class,
                () -> service().finish(fixture.user().getId(), session.getId()));

        assertThat(exception.getStatus()).isEqualTo(HttpStatus.CONFLICT);
        assertThat(exception.getMessage()).contains("already completed");
        verifyNoInteractions(aiClientService);
        verify(sessionRepository, never()).save(any(InterviewSession.class));
    }

    @Test
    void finishingWithoutAnyApplicantAnswerIsBadRequest() {
        Fixture fixture = fixture();
        InterviewSession session = newSession(fixture);
        session.addMessage(Speaker.INTERVIEWER, "Why this university?");
        when(sessionRepository.findByIdAndApplicationProfileUserId(
                session.getId(), fixture.user().getId())).thenReturn(Optional.of(session));

        ApiException exception = assertThrows(ApiException.class,
                () -> service().finish(fixture.user().getId(), session.getId()));

        assertThat(exception.getStatus()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(exception.getMessage()).contains("Answer at least one question");
        verifyNoInteractions(aiClientService);
        verify(sessionRepository, never()).save(any(InterviewSession.class));
    }

    // ---- get and list -----------------------------------------------------

    @Test
    void getReturnsTheOwnedSessionWithOrderedMessages() {
        Fixture fixture = fixture();
        InterviewSession session = newSession(fixture);
        session.addMessage(Speaker.INTERVIEWER, "Why this university?");
        session.addMessage(Speaker.APPLICANT, "Because of the programme.");
        when(sessionRepository.findByIdAndApplicationProfileUserId(
                session.getId(), fixture.user().getId())).thenReturn(Optional.of(session));

        InterviewSessionResponse response = service().get(
                fixture.user().getId(), session.getId());

        assertThat(response.id()).isEqualTo(session.getId());
        assertThat(response.status()).isEqualTo(InterviewStatus.IN_PROGRESS);
        assertThat(response.messages())
                .extracting(InterviewMessageResponse::sequence)
                .containsExactly(0, 1);
        assertThat(response.messages())
                .extracting(InterviewMessageResponse::content)
                .containsExactly("Why this university?", "Because of the programme.");
    }

    @Test
    void getForAnotherApplicantsSessionIsNotFound() {
        UUID userId = UUID.randomUUID();
        UUID sessionId = UUID.randomUUID();
        when(sessionRepository.findByIdAndApplicationProfileUserId(sessionId, userId))
                .thenReturn(Optional.empty());

        ResourceNotFoundException exception = assertThrows(
                ResourceNotFoundException.class,
                () -> service().get(userId, sessionId));

        assertThat(exception.getMessage()).isEqualTo("Interview session not found");
    }

    @Test
    void listReturnsOnlyTheOwnedApplicationsSessionsNewestFirst() {
        Fixture fixture = fixture();
        stubOwnedApplication(fixture);
        InterviewSession newer = newSession(fixture);
        ReflectionTestUtils.setField(newer, "startedAt",
                Instant.parse("2026-12-27T09:30:00Z"));
        InterviewSession older = newSession(fixture);
        ReflectionTestUtils.setField(older, "startedAt",
                Instant.parse("2026-12-20T09:30:00Z"));
        newSession(fixture); // not part of the repository page
        Page<InterviewSession> page = new PageImpl<>(
                List.of(newer, older), PageRequest.of(0, 10), 2);
        when(sessionRepository
                .findByApplicationIdAndApplicationProfileUserIdOrderByStartedAtDesc(
                        fixture.application().getId(), fixture.user().getId(),
                        PageRequest.of(0, 10)))
                .thenReturn(page);

        PageResponse<InterviewSessionSummaryResponse> response = service().list(
                fixture.user().getId(), fixture.application().getId(), 0, 10);

        assertThat(response.content())
                .extracting(InterviewSessionSummaryResponse::id)
                .containsExactly(newer.getId(), older.getId());
        assertThat(response.content().get(0).applicationId())
                .isEqualTo(fixture.application().getId());
        assertThat(response.content().get(0).status())
                .isEqualTo(InterviewStatus.IN_PROGRESS);
        assertThat(response.content().get(0).startedAt())
                .isEqualTo(Instant.parse("2026-12-27T09:30:00Z"));
        assertThat(response.totalItems()).isEqualTo(2);
        assertThat(response.page()).isZero();
        assertThat(response.size()).isEqualTo(10);
        assertThat(response.first()).isTrue();
        assertThat(response.last()).isTrue();
    }

    @Test
    void listForAnotherApplicantsApplicationIsNotFound() {
        Fixture fixture = fixture();
        UUID applicationId = UUID.randomUUID();
        when(profileRepository.findByUserId(fixture.user().getId()))
                .thenReturn(Optional.of(fixture.profile()));
        when(applicationRepository.findByIdAndProfileId(
                applicationId, fixture.profile().getId()))
                .thenReturn(Optional.empty());

        ResourceNotFoundException exception = assertThrows(
                ResourceNotFoundException.class,
                () -> service().list(fixture.user().getId(), applicationId, 0, 10));

        assertThat(exception.getMessage()).isEqualTo("Application not found");
        verifyNoInteractions(sessionRepository, assessmentRepository, aiClientService);
    }

    // ---- helpers ----------------------------------------------------------

    private record Fixture(User user, ApplicantProfile profile, University university,
                           Program program, Application application) {
    }

    private static Fixture fixture() {
        User user = new User("applicant@example.com", "hash", Role.APPLICANT);
        ReflectionTestUtils.setField(user, "id", UUID.randomUUID());
        ApplicantProfile profile = new ApplicantProfile(user, "Test Applicant");
        ReflectionTestUtils.setField(profile, "id", UUID.randomUUID());
        University university = new University("King's College London",
                "United Kingdom", "London", null, 10, null, true);
        ReflectionTestUtils.setField(university, "id", UUID.randomUUID());
        Program program = new Program(university, "MSc Computer Science",
                DegreeLevel.MASTER, "Computer Science", 12,
                new BigDecimal("24000.00"), "GBP", null, null, "Fall 2027",
                LocalDate.of(2027, 3, 1));
        ReflectionTestUtils.setField(program, "id", UUID.randomUUID());
        Application application = new Application(profile, university, program,
                "Fall 2027");
        ReflectionTestUtils.setField(application, "id", UUID.randomUUID());
        return new Fixture(user, profile, university, program, application);
    }

    private void stubOwnedApplication(Fixture fixture) {
        when(profileRepository.findByUserId(fixture.user().getId()))
                .thenReturn(Optional.of(fixture.profile()));
        when(applicationRepository.findByIdAndProfileId(
                fixture.application().getId(), fixture.profile().getId()))
                .thenReturn(Optional.of(fixture.application()));
    }

    private static InterviewSession newSession(Fixture fixture) {
        InterviewSession session = new InterviewSession(fixture.application(),
                Instant.parse("2026-12-27T09:00:00Z"));
        ReflectionTestUtils.setField(session, "id", UUID.randomUUID());
        return session;
    }

    private void stubSave() {
        when(sessionRepository.save(any(InterviewSession.class)))
                .thenAnswer(invocation -> {
                    InterviewSession saved = invocation.getArgument(0);
                    if (saved.getId() == null) {
                        ReflectionTestUtils.setField(saved, "id", UUID.randomUUID());
                    }
                    return saved;
                });
    }
}
