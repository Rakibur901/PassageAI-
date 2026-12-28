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

/**
 * Mock visa interviews backed by the Python AI service (F15). The service owns
 * ownership checks, session state, transcript ordering and the visa context
 * sent to the AI service; the AI service only returns the next question or the
 * final score and feedback.
 */
@Service
public class InterviewService {

    private final InterviewSessionRepository interviewSessionRepository;
    private final ApplicationRepository applicationRepository;
    private final ApplicantProfileRepository profileRepository;
    private final VisaRiskAssessmentRepository assessmentRepository;
    private final AiClientService aiClientService;
    private final Clock clock;

    public InterviewService(InterviewSessionRepository interviewSessionRepository,
                            ApplicationRepository applicationRepository,
                            ApplicantProfileRepository profileRepository,
                            VisaRiskAssessmentRepository assessmentRepository,
                            AiClientService aiClientService,
                            Clock clock) {
        this.interviewSessionRepository = interviewSessionRepository;
        this.applicationRepository = applicationRepository;
        this.profileRepository = profileRepository;
        this.assessmentRepository = assessmentRepository;
        this.aiClientService = aiClientService;
        this.clock = clock;
    }

    /** Starts a session and stores the interviewer's first question. */
    @Transactional
    public InterviewSessionResponse start(UUID userId, UUID applicationId) {
        Application application = requireOwnedApplication(userId, applicationId);
        Map<String, Object> context = buildContext(application);
        String question = aiClientService.nextQuestion(
                new AiInterviewRequest(context, List.of()));

        InterviewSession session = new InterviewSession(application, Instant.now(clock));
        session.addMessage(Speaker.INTERVIEWER, question);
        return toResponse(interviewSessionRepository.save(session));
    }

    /** Appends the applicant's answer and the interviewer's next question. */
    @Transactional
    public InterviewSessionResponse answer(UUID userId, UUID interviewId,
                                           InterviewAnswerRequest request) {
        InterviewSession session = requireOwnedSession(userId, interviewId);
        requireInProgress(session);

        String content = request == null || request.content() == null
                ? ""
                : request.content().trim();
        if (content.isEmpty()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Answer cannot be blank");
        }

        session.addMessage(Speaker.APPLICANT, content);
        Map<String, Object> context = buildContext(session.getApplication());
        String question = aiClientService.nextQuestion(
                new AiInterviewRequest(context, conversation(session)));
        session.addMessage(Speaker.INTERVIEWER, question);
        return toResponse(interviewSessionRepository.save(session));
    }

    /** Ends the session with the AI service's score and written feedback. */
    @Transactional
    public InterviewSessionResponse finish(UUID userId, UUID interviewId) {
        InterviewSession session = requireOwnedSession(userId, interviewId);
        requireInProgress(session);

        boolean hasApplicantAnswer = session.getMessages().stream()
                .anyMatch(message -> message.getSpeaker() == Speaker.APPLICANT);
        if (!hasApplicantAnswer) {
            throw new ApiException(HttpStatus.BAD_REQUEST,
                    "Answer at least one question before finishing the interview");
        }

        Map<String, Object> context = buildContext(session.getApplication());
        AiInterviewFeedbackResponse feedback = aiClientService.interviewFeedback(
                new AiInterviewRequest(context, conversation(session)));
        session.finish(feedback.score(), feedback.feedback(), Instant.now(clock));
        return toResponse(interviewSessionRepository.save(session));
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

    private static InterviewSessionResponse toResponse(InterviewSession session) {
        return InterviewSessionResponse.from(session);
    }
}
