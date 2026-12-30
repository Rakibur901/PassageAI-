package com.PassageAI.backend.service;

import com.PassageAI.backend.dto.AiInterviewFeedbackResponse;
import com.PassageAI.backend.dto.AiInterviewMessage;
import com.PassageAI.backend.dto.AiInterviewRequest;
import com.PassageAI.backend.dto.InterviewAnswerRequest;
import com.PassageAI.backend.dto.InterviewSessionResponse;
import com.PassageAI.backend.dto.InterviewSessionSummaryResponse;
import com.PassageAI.backend.dto.PageResponse;
import com.PassageAI.backend.entity.ApplicantProfile;
import com.PassageAI.backend.entity.Application;
import com.PassageAI.backend.entity.InterviewSession;
import com.PassageAI.backend.entity.InterviewStatus;
import com.PassageAI.backend.entity.RiskFactor;
import com.PassageAI.backend.entity.Speaker;
import com.PassageAI.backend.entity.VisaRiskAssessment;
import com.PassageAI.backend.exception.ApiException;
import com.PassageAI.backend.exception.ResourceNotFoundException;
import com.PassageAI.backend.repository.ApplicantProfileRepository;
import com.PassageAI.backend.repository.ApplicationRepository;
import com.PassageAI.backend.repository.InterviewSessionRepository;
import com.PassageAI.backend.repository.VisaRiskAssessmentRepository;
import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionOperations;

/**
 * Mock visa interviews backed by the Python AI service (F15). The service owns
 * ownership checks, session state, transcript ordering and the visa context
 * sent to the AI service; the AI service only returns the next question or the
 * final score and feedback.
 *
 * <p>Calls to the AI service can take many seconds, so they run between two short
 * transactions instead of holding a database connection while they wait.</p>
 */
@Service
public class InterviewService {

    private final InterviewSessionRepository interviewSessionRepository;
    private final ApplicationRepository applicationRepository;
    private final ApplicantProfileRepository profileRepository;
    private final VisaRiskAssessmentRepository assessmentRepository;
    private final AiClientService aiClientService;
    private final AiQuotaService aiQuotaService;
    private final TransactionOperations transactions;
    private final Clock clock;

    @org.springframework.beans.factory.annotation.Autowired
    public InterviewService(InterviewSessionRepository interviewSessionRepository,
                            ApplicationRepository applicationRepository,
                            ApplicantProfileRepository profileRepository,
                            VisaRiskAssessmentRepository assessmentRepository,
                            AiClientService aiClientService,
                            AiQuotaService aiQuotaService,
                            TransactionOperations transactions,
                            Clock clock) {
        this.interviewSessionRepository = interviewSessionRepository;
        this.applicationRepository = applicationRepository;
        this.profileRepository = profileRepository;
        this.assessmentRepository = assessmentRepository;
        this.aiClientService = aiClientService;
        this.aiQuotaService = aiQuotaService;
        this.transactions = transactions;
        this.clock = clock;
    }

    public InterviewService(InterviewSessionRepository interviewSessionRepository,
                            ApplicationRepository applicationRepository,
                            ApplicantProfileRepository profileRepository,
                            VisaRiskAssessmentRepository assessmentRepository,
                            AiClientService aiClientService,
                            TransactionOperations transactions,
                            Clock clock) {
        this(interviewSessionRepository, applicationRepository, profileRepository,
                assessmentRepository, aiClientService, AiQuotaService.unlimited(clock),
                transactions, clock);
    }

    /** Starts a session and stores the interviewer's first question. */
    public InterviewSessionResponse start(UUID userId, UUID applicationId) {
        AiInterviewRequest request = transactions.execute(status -> new AiInterviewRequest(
                buildContext(requireOwnedApplication(userId, applicationId)), List.of()));

        aiQuotaService.consume(userId, AiQuotaService.Feature.INTERVIEW_TURN);
        String question = aiClientService.nextQuestion(request);

        return transactions.execute(status -> {
            InterviewSession session = new InterviewSession(
                    requireOwnedApplication(userId, applicationId), Instant.now(clock));
            session.addMessage(Speaker.INTERVIEWER, question);
            return toResponse(interviewSessionRepository.save(session));
        });
    }

    /** Appends the applicant's answer and the interviewer's next question. */
    public InterviewSessionResponse answer(UUID userId, UUID interviewId,
                                           InterviewAnswerRequest request) {
        String content = request == null || request.content() == null
                ? ""
                : request.content().trim();

        AiInterviewRequest aiRequest = transactions.execute(status -> {
            InterviewSession session = requireOwnedSession(userId, interviewId);
            requireInProgress(session);
            if (content.isEmpty()) {
                throw new ApiException(HttpStatus.BAD_REQUEST, "Answer cannot be blank");
            }
            List<AiInterviewMessage> messages = new ArrayList<>(conversation(session));
            messages.add(new AiInterviewMessage(Speaker.APPLICANT.name(), content));
            return new AiInterviewRequest(buildContext(session.getApplication()), messages);
        });

        aiQuotaService.consume(userId, AiQuotaService.Feature.INTERVIEW_TURN);
        String question = aiClientService.nextQuestion(aiRequest);

        return transactions.execute(status -> {
            InterviewSession session = requireOwnedSession(userId, interviewId);
            requireUnchanged(session, aiRequest.messages().size() - 1);
            session.addMessage(Speaker.APPLICANT, content);
            session.addMessage(Speaker.INTERVIEWER, question);
            return toResponse(interviewSessionRepository.save(session));
        });
    }

    /** Ends the session with the AI service's score and written feedback. */
    public InterviewSessionResponse finish(UUID userId, UUID interviewId) {
        AiInterviewRequest aiRequest = transactions.execute(status -> {
            InterviewSession session = requireOwnedSession(userId, interviewId);
            requireInProgress(session);
            boolean hasApplicantAnswer = session.getMessages().stream()
                    .anyMatch(message -> message.getSpeaker() == Speaker.APPLICANT);
            if (!hasApplicantAnswer) {
                throw new ApiException(HttpStatus.BAD_REQUEST,
                        "Answer at least one question before finishing the interview");
            }
            return new AiInterviewRequest(
                    buildContext(session.getApplication()), conversation(session));
        });

        AiInterviewFeedbackResponse feedback = aiClientService.interviewFeedback(aiRequest);

        return transactions.execute(status -> {
            InterviewSession session = requireOwnedSession(userId, interviewId);
            requireUnchanged(session, aiRequest.messages().size());
            session.finish(feedback.score(), feedback.feedback(), Instant.now(clock));
            return toResponse(interviewSessionRepository.save(session));
        });
    }

    /** Returns one owned session with its ordered transcript. */
    @Transactional(readOnly = true)
    public InterviewSessionResponse get(UUID userId, UUID interviewId) {
        return toResponse(requireOwnedSession(userId, interviewId));
    }

    /** Lists the owned application's sessions, newest first. */
    @Transactional(readOnly = true)
    public PageResponse<InterviewSessionSummaryResponse> list(
            UUID userId, UUID applicationId, int page, int size) {
        requireOwnedApplication(userId, applicationId);
        Page<InterviewSession> sessions = interviewSessionRepository
                .findByApplicationIdAndApplicationProfileUserIdOrderByStartedAtDesc(
                        applicationId, userId, PageRequest.of(page, size));
        return PageResponse.from(sessions.map(InterviewSessionSummaryResponse::from));
    }

    // ---- context, conversation and ownership -----------------------------

    private Map<String, Object> buildContext(Application application) {
        Map<String, Object> context = new LinkedHashMap<>();
        context.put("destinationCountry", application.getUniversity().getCountry());
        context.put("universityName", application.getUniversity().getName());
        context.put("programName", application.getProgram().getName());
        context.put("targetIntake", application.getTargetIntake());

        Optional<VisaRiskAssessment> latest = assessmentRepository
                .findFirstByApplicationIdOrderByAssessedAtDesc(application.getId());
        if (latest.isPresent()) {
            VisaRiskAssessment assessment = latest.get();
            context.put("riskLevel", assessment.getRiskLevel().name());
            context.put("riskRecommendations", assessment.getRecommendations());
            context.put("riskFactors", assessment.getRiskFactors().stream()
                    .map(InterviewService::toRiskFactorMap)
                    .toList());
        } else {
            context.put("riskLevel", null);
            context.put("riskRecommendations", null);
            context.put("riskFactors", null);
        }
        return context;
    }

    private static Map<String, Object> toRiskFactorMap(RiskFactor factor) {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("category", factor.getCategory());
        map.put("description", factor.getDescription());
        map.put("severity", factor.getSeverity().name());
        return map;
    }

    private static List<AiInterviewMessage> conversation(InterviewSession session) {
        return session.getMessages().stream()
                .sorted((left, right) -> Integer.compare(
                        left.getSequence(), right.getSequence()))
                .map(message -> new AiInterviewMessage(
                        message.getSpeaker().name(),
                        message.getContent()))
                .toList();
    }

    private Application requireOwnedApplication(UUID userId, UUID applicationId) {
        ApplicantProfile profile = profileRepository.findByUserId(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Application not found"));
        return applicationRepository.findByIdAndProfileId(applicationId, profile.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Application not found"));
    }

    private InterviewSession requireOwnedSession(UUID userId, UUID interviewId) {
        return interviewSessionRepository
                .findByIdAndApplicationProfileUserId(interviewId, userId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Interview session not found"));
    }

    private static void requireInProgress(InterviewSession session) {
        if (session.getStatus() != InterviewStatus.IN_PROGRESS) {
            throw new ApiException(HttpStatus.CONFLICT,
                    "This interview session is already completed");
        }
    }

    /** Rejects a reply that belongs to a conversation another request has moved on. */
    private static void requireUnchanged(InterviewSession session, int messageCount) {
        requireInProgress(session);
        if (session.getMessages().size() != messageCount) {
            throw new ApiException(HttpStatus.CONFLICT,
                    "This interview changed while you were answering. Reload it and try again.");
        }
    }

    private static InterviewSessionResponse toResponse(InterviewSession session) {
        return InterviewSessionResponse.from(session);
    }
}
